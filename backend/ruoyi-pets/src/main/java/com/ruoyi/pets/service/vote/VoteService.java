package com.ruoyi.pets.service.vote;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteOptionCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.ParticipateVoteCommand;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteBallot;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.Reason;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.VoteBallotMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.service.audit.AuditService;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.pet.PetService;
import com.ruoyi.pets.service.post.CommunityService;
import com.ruoyi.pets.service.profile.ProfileService;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoteService
{
    private static final Set<Integer> DURATIONS = Set.of(24, 48, 72);
    private static final Set<String> SPECIES = Set.of("cat", "dog", "other");

    private final VoteMapper voteMapper;
    private final VoteOptionMapper voteOptionMapper;
    private final VoteBallotMapper voteBallotMapper;
    private final PostMapper postMapper;
    private final CommunityMutationMapper mutationMapper;
    private final CommunityService communityService;
    private final ProfileService profileService;
    private final PetService petService;
    private final MediaStorageService mediaStorageService;
    private final AuditService auditService;
    private final MessageService messageService;

    public VoteService(
            VoteMapper voteMapper,
            VoteOptionMapper voteOptionMapper,
            VoteBallotMapper voteBallotMapper,
            PostMapper postMapper,
            CommunityMutationMapper mutationMapper,
            CommunityService communityService,
            ProfileService profileService,
            PetService petService,
            MediaStorageService mediaStorageService,
            AuditService auditService,
            MessageService messageService)
    {
        this.voteMapper = voteMapper;
        this.voteOptionMapper = voteOptionMapper;
        this.voteBallotMapper = voteBallotMapper;
        this.postMapper = postMapper;
        this.mutationMapper = mutationMapper;
        this.communityService = communityService;
        this.profileService = profileService;
        this.petService = petService;
        this.mediaStorageService = mediaStorageService;
        this.auditService = auditService;
        this.messageService = messageService;
    }

    @Transactional
    public PostView createVote(long userId, CreateVoteCommand command)
    {
        profileService.ensureProfile(userId);
        if (!DURATIONS.contains(command.durationHours()))
        {
            throw invalid("投票时长仅支持 24、48、72 小时");
        }
        if (command.options() == null || command.options().size() < 2 || command.options().size() > 4)
        {
            throw invalid("投票选项必须为 2 至 4 个");
        }
        Set<String> texts = new HashSet<>();
        for (CreateVoteOptionCommand option : command.options())
        {
            String text = option.text() == null ? "" : option.text().trim();
            if (text.isEmpty() || text.length() > 30 || !texts.add(text))
            {
                throw invalid("投票选项不能为空、重复或超过 30 字");
            }
        }

        Pet pet = resolvePet(userId, command.petId());
        String species = pet != null ? pet.getSpecies()
                : SPECIES.contains(command.petSpecies()) ? command.petSpecies() : "other";
        List<MediaFile> optionImages = command.options().stream()
                .map(CreateVoteOptionCommand::imageFileId)
                .map(id -> id == null || id.isBlank() ? null
                        : mediaStorageService.requireOwnedFile(userId, parseId(id)))
                .toList();

        LocalDateTime now = LocalDateTime.now();
        Post post = new Post();
        post.setUserId(userId);
        post.setCardType("vote");
        post.setContent("");
        post.setSpecies(species);
        post.setPetId(pet == null ? null : pet.getId());
        post.setReviewStatus("pending");
        post.setLikeCount(0);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);

        Vote vote = new Vote();
        vote.setPostId(post.getId());
        vote.setQuestion(command.question().trim());
        vote.setStatus("open");
        vote.setDeadlineAt(now.plusHours(command.durationHours()));
        vote.setTotalVotes(0);
        vote.setCreatedAt(now);
        vote.setUpdatedAt(now);
        voteMapper.insert(vote);

        for (int index = 0; index < command.options().size(); index++)
        {
            CreateVoteOptionCommand commandOption = command.options().get(index);
            MediaFile image = optionImages.get(index);
            VoteOption option = new VoteOption();
            option.setVoteId(vote.getId());
            option.setText(commandOption.text().trim());
            option.setImageFileId(image == null ? null : image.getId());
            option.setImageUrl(image == null ? null : image.getUrl());
            option.setVoteCount(0);
            option.setSortOrder(index);
            voteOptionMapper.insert(option);
            if (image != null)
            {
                mutationMapper.publishMedia(image.getId());
            }
        }
        auditService.createPostTask(post.getId());
        auditService.autoApprove(post.getId());
        return communityService.getVotePost(vote.getId(), userId);
    }

    @Transactional
    public PostView participate(long userId, long voteId, ParticipateVoteCommand command)
    {
        profileService.ensureProfile(userId);
        Vote vote = voteMapper.selectForUpdate(voteId);
        if (vote == null)
        {
            throw voteNotFound();
        }
        if (!"open".equals(vote.getStatus())
                || !vote.getDeadlineAt().isAfter(LocalDateTime.now()))
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_CLOSED, "投票已截止或已关闭");
        }
        long optionId = parseId(command.optionId());
        VoteOption option = voteOptionMapper.selectOne(
                new LambdaQueryWrapper<VoteOption>()
                        .eq(VoteOption::getId, optionId)
                        .eq(VoteOption::getVoteId, voteId)
                        .last("LIMIT 1"));
        if (option == null)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_VOTE_OPTION, "投票选项无效");
        }
        String reason = command.reason() == null ? "" : command.reason().trim();
        if (reason.isEmpty() || reason.length() > 200)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_VOTE_REASON, "请填写不超过 200 字的投票理由");
        }

        VoteBallot ballot = new VoteBallot();
        ballot.setVoteId(voteId);
        ballot.setUserId(userId);
        ballot.setOptionId(optionId);
        ballot.setReason(reason);
        ballot.setCreatedAt(LocalDateTime.now());
        try
        {
            voteBallotMapper.insert(ballot);
        }
        catch (DuplicateKeyException e)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.VOTE_ALREADY_SUBMITTED, "已经参与过这个投票");
        }
        if (voteOptionMapper.incrementVoteCount(voteId, optionId) != 1)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_VOTE_OPTION, "投票选项无效");
        }
        if (mutationMapper.incrementVoteTotal(voteId) != 1)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_CLOSED, "投票已截止或已关闭");
        }

        Post post = postMapper.selectById(vote.getPostId());
        if (post != null)
        {
            messageService.createInteraction(
                    post.getUserId(),
                    "你的投票收到了新参与",
                    "有人参与了投票：“" + vote.getQuestion() + "”",
                    "{\"type\":\"vote\",\"voteId\":\"" + voteId + "\"}");
        }
        return communityService.getVotePost(voteId, userId);
    }

    public PostView detail(long voteId, Long viewerId)
    {
        return communityService.getVotePost(voteId, viewerId);
    }

    public CursorPage<Reason> reasons(
            long voteId, Long viewerId, String cursor, Integer limit)
    {
        return communityService.reasons(voteId, viewerId, cursor, limit);
    }

    public CursorPage<PostView> mine(long userId, String cursor, Integer limit)
    {
        return communityService.myVotes(userId, cursor, limit);
    }

    public int closeExpired(int limit)
    {
        int closed = 0;
        for (Vote vote : voteMapper.selectExpired(LocalDateTime.now(), limit))
        {
            if (voteMapper.closeOpenVote(vote.getId()) != 1)
            {
                continue;
            }
            closed++;
            Post post = postMapper.selectById(vote.getPostId());
            if (post != null)
            {
                messageService.createService(
                        post.getUserId(),
                        "投票已截止",
                        "“" + vote.getQuestion() + "”已截止，可以查看结果了。",
                        "{\"type\":\"vote_closed\",\"voteId\":\"" + vote.getId() + "\"}",
                        "vote-closed:" + vote.getId());
            }
        }
        return closed;
    }

    private Pet resolvePet(long userId, String petId)
    {
        if (petId == null || petId.isBlank())
        {
            return null;
        }
        return petService.requireOwnedPet(parseId(petId), userId);
    }

    private long parseId(String id)
    {
        try
        {
            long value = Long.parseLong(id);
            if (value <= 0)
            {
                throw new NumberFormatException();
            }
            return value;
        }
        catch (NumberFormatException e)
        {
            throw invalid("ID格式无效");
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }

    private PetsBusinessException voteNotFound()
    {
        return new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在或不可见");
    }
}
