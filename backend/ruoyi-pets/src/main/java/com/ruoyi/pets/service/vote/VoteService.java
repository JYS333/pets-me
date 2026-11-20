package com.ruoyi.pets.service.vote;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteOptionCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.ParticipateVoteCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PostImageCommand;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.PostPet;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteBallot;
import com.ruoyi.pets.domain.entity.VoteImage;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.query.PostRow;
import com.ruoyi.pets.domain.query.ReasonRow;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.VotePostView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteReasonView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteView;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.PostPetMapper;
import com.ruoyi.pets.mapper.VoteBallotMapper;
import com.ruoyi.pets.mapper.VoteImageMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.service.audit.AuditService;
import com.ruoyi.pets.service.audit.ContentSecurityPort.ImageAsset;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.support.ViewAssembler;
import com.ruoyi.pets.support.RegionSupport;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 投票：发布、详情、参与与取消、理由列表、不感兴趣与删除。
 *
 * <p>关键约束（共享开发方案 §5.3）：</p>
 * <ul>
 *   <li>投票与 posts 记录同一事务写入，帖子承载 Feed 卡片；</li>
 *   <li>理由为非必填，NULL 与空串等价，reasonCount 只统计非空理由；</li>
 *   <li>参与投票与计数递增同事务，唯一约束兜底重复投票。</li>
 * </ul>
 */
@Service
public class VoteService
{
    private static final int MAX_OPTIONS = 4;
    private static final int MIN_OPTIONS = 2;
    private static final int MAX_REASON = 200;
    private static final int MAX_VOTE_IMAGES = 3;

    private final VoteMapper voteMapper;
    private final VoteOptionMapper optionMapper;
    private final VoteImageMapper imageMapper;
    private final VoteBallotMapper ballotMapper;
    private final PostMapper postMapper;
    private final PostPetMapper postPetMapper;
    private final PetMapper petMapper;
    private final PetCareMemberMapper memberMapper;
    private final MediaFileMapper mediaFileMapper;
    private final CommunityQueryMapper queryMapper;
    private final CommunityMutationMapper mutationMapper;
    private final AuditService auditService;
    private final MessageService messageService;
    private final MediaStorageService mediaStorageService;
    private final ViewAssembler assembler;

    public VoteService(
            VoteMapper voteMapper,
            VoteOptionMapper optionMapper,
            VoteImageMapper imageMapper,
            VoteBallotMapper ballotMapper,
            PostMapper postMapper,
            PostPetMapper postPetMapper,
            PetMapper petMapper,
            PetCareMemberMapper memberMapper,
            MediaFileMapper mediaFileMapper,
            CommunityQueryMapper queryMapper,
            CommunityMutationMapper mutationMapper,
            AuditService auditService,
            MessageService messageService,
            MediaStorageService mediaStorageService,
            ViewAssembler assembler)
    {
        this.voteMapper = voteMapper;
        this.optionMapper = optionMapper;
        this.imageMapper = imageMapper;
        this.ballotMapper = ballotMapper;
        this.postMapper = postMapper;
        this.postPetMapper = postPetMapper;
        this.petMapper = petMapper;
        this.memberMapper = memberMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.queryMapper = queryMapper;
        this.mutationMapper = mutationMapper;
        this.auditService = auditService;
        this.messageService = messageService;
        this.mediaStorageService = mediaStorageService;
        this.assembler = assembler;
    }

    // ------------------------------------------------------------------ 发布

    @Transactional
    public VotePostView create(long userId, CreateVoteCommand command, RegionRef region)
    {
        validateOptions(command.options());
        Pet linkedPet = resolveLinkedPet(userId, command.petId());
        List<MediaFile> images = requireMedia(userId, command.images());
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.plusHours(command.durationHours());

        Post post = new Post();
        post.setUserId(userId);
        post.setCardType("vote");
        post.setContent(command.question().trim());
        post.setCoverUrl(images.isEmpty() ? "" : images.get(0).getUrl());
        if (!images.isEmpty())
        {
            post.setImageWidth(images.get(0).getWidth());
            post.setImageHeight(images.get(0).getHeight());
        }
        post.setCategoryL1Id(linkedPet == null
                ? normalizeCategory(command.categoryL1Id())
                : linkedPet.getCategoryL1Id());
        post.setTags("[]");
        post.setPetId(linkedPet == null ? null : linkedPet.getId());
        RegionSupport.apply(post, region);
        post.setReviewStatus("pending");
        post.setLikeCount(0);
        post.setCreatedBy(userId);
        post.setUpdatedBy(userId);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);
        if (linkedPet != null)
        {
            // 与发帖共用 post_pets 关联口径，后续按分类筛选投票也能命中
            PostPet postPet = new PostPet();
            postPet.setPostId(post.getId());
            postPet.setPetId(linkedPet.getId());
            postPet.setCategoryL1Id(linkedPet.getCategoryL1Id() == null ? "" : linkedPet.getCategoryL1Id());
            postPet.setSortOrder(0);
            postPet.setCreatedBy(userId);
            postPet.setUpdatedBy(userId);
            postPet.setCreatedAt(now);
            postPet.setUpdatedAt(now);
            postPetMapper.insert(postPet);
        }

        Vote vote = new Vote();
        vote.setPostId(post.getId());
        vote.setQuestion(command.question().trim());
        vote.setStatus("open");
        vote.setDeadlineAt(deadline);
        vote.setTotalVotes(0);
        vote.setCreatedBy(userId);
        vote.setUpdatedBy(userId);
        vote.setCreatedAt(now);
        vote.setUpdatedAt(now);
        voteMapper.insert(vote);

        List<ImageAsset> auditImages = new ArrayList<>();
        Set<Long> auditImageIds = new HashSet<>();
        int sort = 0;
        List<String> auditTexts = new ArrayList<>();
        auditTexts.add(command.question().trim());
        for (CreateVoteOptionCommand optionCommand : command.options())
        {
            VoteOption option = new VoteOption();
            option.setVoteId(vote.getId());
            option.setText(optionCommand.text().trim());
            auditTexts.add(optionCommand.text().trim());
            if (optionCommand.imageFileId() != null && !optionCommand.imageFileId().isBlank()) {
                MediaFile file = requireOwnedMedia(userId, optionCommand.imageFileId());
                option.setImageFileId(file.getId());
                option.setImageUrl(file.getUrl());
                option.setImageWidth(file.getWidth());
                option.setImageHeight(file.getHeight());
                mutationMapper.publishMedia(file.getId());
                if (auditImageIds.add(file.getId()))
                {
                    auditImages.add(new ImageAsset(file.getId(), file.getUrl()));
                }
            }
            option.setVoteCount(0);
            option.setSortOrder(sort++);
            option.setCreatedBy(userId);
            option.setUpdatedBy(userId);
            optionMapper.insert(option);
        }
        sort = 0;
        for (MediaFile file : images)
        {
            VoteImage image = new VoteImage();
            image.setVoteId(vote.getId());
            image.setMediaFileId(file.getId());
            image.setUrl(file.getUrl());
            image.setWidth(file.getWidth());
            image.setHeight(file.getHeight());
            image.setSortOrder(sort++);
            image.setCreatedBy(userId);
            image.setUpdatedBy(userId);
            imageMapper.insert(image);
            mutationMapper.publishMedia(file.getId());
            if (auditImageIds.add(file.getId()))
            {
                auditImages.add(new ImageAsset(file.getId(), file.getUrl()));
            }
        }

        auditService.submit(
                "vote",
                vote.getId(),
                userId,
                "publish",
                String.join("\n", auditTexts),
                auditImages);
        return detail(vote.getId(), userId);
    }

    /**
     * 已驳回投票原位重提：保留内容 ID，替换问题、选项、图片和关联宠物，并重置截止时间。
     */
    @Transactional
    public VotePostView resubmit(long userId, long voteId, CreateVoteCommand command, RegionRef region)
    {
        validateOptions(command.options());
        Vote vote = voteMapper.selectForUpdate(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        Post post = postMapper.selectById(vote.getPostId());
        if (post == null || !post.getUserId().equals(userId))
        {
            throw new PetsBusinessException(PetsErrorCode.FORBIDDEN, "只能重提自己发起的投票");
        }
        if (!"rejected".equals(post.getReviewStatus()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.CONTENT_REVIEW_STATE_INVALID,
                    "只有已驳回投票可以重新提交");
        }

        Pet linkedPet = resolveLinkedPet(userId, command.petId());
        List<MediaFile> images = requireMedia(userId, command.images());
        List<VoteImage> oldImages = imageMapper.selectList(
                new LambdaQueryWrapper<VoteImage>().eq(VoteImage::getVoteId, voteId));
        List<VoteOption> oldOptions = optionMapper.selectList(
                new LambdaQueryWrapper<VoteOption>().eq(VoteOption::getVoteId, voteId));
        Set<Long> retainedFileIds = new HashSet<>();
        images.forEach(image -> retainedFileIds.add(image.getId()));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.plusHours(command.durationHours());
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, post.getId())
                .set(Post::getContent, command.question().trim())
                .set(Post::getCoverUrl, images.isEmpty() ? "" : images.get(0).getUrl())
                .set(Post::getImageWidth, images.isEmpty() ? null : images.get(0).getWidth())
                .set(Post::getImageHeight, images.isEmpty() ? null : images.get(0).getHeight())
                .set(Post::getCategoryL1Id, linkedPet == null
                        ? normalizeCategory(command.categoryL1Id())
                        : linkedPet.getCategoryL1Id())
                .set(Post::getPetId, linkedPet == null ? null : linkedPet.getId())
                .set(Post::getProvinceId, region == null ? null : region.id())
                .set(Post::getProvinceName, region == null ? null : region.name())
                .set(Post::getUpdatedBy, userId)
                .set(Post::getUpdatedAt, now));

        ballotMapper.delete(new LambdaQueryWrapper<VoteBallot>().eq(VoteBallot::getVoteId, voteId));
        optionMapper.delete(new LambdaQueryWrapper<VoteOption>().eq(VoteOption::getVoteId, voteId));
        imageMapper.delete(new LambdaQueryWrapper<VoteImage>().eq(VoteImage::getVoteId, voteId));
        postPetMapper.delete(new LambdaQueryWrapper<PostPet>().eq(PostPet::getPostId, post.getId()));
        voteMapper.update(null, new LambdaUpdateWrapper<Vote>()
                .eq(Vote::getId, voteId)
                .set(Vote::getQuestion, command.question().trim())
                .set(Vote::getStatus, "open")
                .set(Vote::getDeadlineAt, deadline)
                .set(Vote::getClosedAt, null)
                .set(Vote::getTotalVotes, 0)
                .set(Vote::getUpdatedBy, userId)
                .set(Vote::getUpdatedAt, now));

        if (linkedPet != null)
        {
            PostPet postPet = new PostPet();
            postPet.setPostId(post.getId());
            postPet.setPetId(linkedPet.getId());
            postPet.setCategoryL1Id(linkedPet.getCategoryL1Id() == null ? "" : linkedPet.getCategoryL1Id());
            postPet.setSortOrder(0);
            postPet.setCreatedBy(userId);
            postPet.setUpdatedBy(userId);
            postPet.setCreatedAt(now);
            postPet.setUpdatedAt(now);
            postPetMapper.insert(postPet);
        }

        List<ImageAsset> auditImages = new ArrayList<>();
        Set<Long> auditImageIds = new HashSet<>();
        int sort = 0;
        List<String> auditTexts = new ArrayList<>();
        auditTexts.add(command.question().trim());
        for (CreateVoteOptionCommand optionCommand : command.options())
        {
            VoteOption option = new VoteOption();
            option.setVoteId(voteId);
            option.setText(optionCommand.text().trim());
            auditTexts.add(optionCommand.text().trim());
            if (optionCommand.imageFileId() != null && !optionCommand.imageFileId().isBlank())
            {
                MediaFile file = requireOwnedMedia(userId, optionCommand.imageFileId());
                option.setImageFileId(file.getId());
                option.setImageUrl(file.getUrl());
                option.setImageWidth(file.getWidth());
                option.setImageHeight(file.getHeight());
                mutationMapper.publishMedia(file.getId());
                retainedFileIds.add(file.getId());
                if (auditImageIds.add(file.getId()))
                {
                    auditImages.add(new ImageAsset(file.getId(), file.getUrl()));
                }
            }
            option.setVoteCount(0);
            option.setSortOrder(sort++);
            option.setCreatedBy(userId);
            option.setUpdatedBy(userId);
            optionMapper.insert(option);
        }
        sort = 0;
        for (MediaFile file : images)
        {
            VoteImage image = new VoteImage();
            image.setVoteId(voteId);
            image.setMediaFileId(file.getId());
            image.setUrl(file.getUrl());
            image.setWidth(file.getWidth());
            image.setHeight(file.getHeight());
            image.setSortOrder(sort++);
            image.setCreatedBy(userId);
            image.setUpdatedBy(userId);
            imageMapper.insert(image);
            mutationMapper.publishMedia(file.getId());
            if (auditImageIds.add(file.getId()))
            {
                auditImages.add(new ImageAsset(file.getId(), file.getUrl()));
            }
        }
        oldOptions.stream()
                .map(VoteOption::getImageFileId)
                .filter(java.util.Objects::nonNull)
                .filter(fileId -> !retainedFileIds.contains(fileId))
                .distinct()
                .forEach(mediaStorageService::releaseIfUnreferenced);
        oldImages.stream()
                .map(VoteImage::getMediaFileId)
                .filter(java.util.Objects::nonNull)
                .filter(fileId -> !retainedFileIds.contains(fileId))
                .distinct()
                .forEach(mediaStorageService::releaseIfUnreferenced);

        auditService.submit(
                "vote",
                voteId,
                userId,
                "publish",
                String.join("\n", auditTexts),
                auditImages);
        return detail(voteId, userId);
    }

    // ------------------------------------------------------------------ 查询

    public VotePostView detail(long voteId, Long viewerId)
    {
        Vote vote = requireVote(voteId);
        Post post = postMapper.selectById(vote.getPostId());
        if (post == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        if (!"published".equals(post.getReviewStatus())
                && (viewerId == null || !post.getUserId().equals(viewerId)))
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        PostRow row = queryMapper.selectPostRow(post.getId(), viewerId);
        return assembler.toVotePostView(row, viewerId);
    }

    public PageResult<VoteReasonView> reasons(long voteId, int page, int pageSize)
    {
        requireVote(voteId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        List<ReasonRow> rows = queryMapper.selectReasons(voteId, (safePage - 1) * safeSize, safeSize);
        long total = queryMapper.countReasonEntries(voteId);
        List<VoteReasonView> items = new ArrayList<>(rows.size());
        for (ReasonRow row : rows)
        {
            items.add(new VoteReasonView(
                    Long.toString(row.getId()),
                    Long.toString(row.getVoteId()),
                    Long.toString(row.getOptionId()),
                    row.getOptionText(),
                    row.getReason(),
                    new UserSummary(
                            Long.toString(row.getUserId()),
                            row.getPublicUserNo(),
                            row.getNickname(),
                            row.getAvatarUrl() == null ? "" : row.getAvatarUrl()),
                    TimeSupport.toOffsetDateTime(row.getCreatedAt())));
        }
        return PageResult.of(items, safePage, safeSize, total);
    }

    // ------------------------------------------------------------------ 参与

    @Transactional
    public VoteView participate(long userId, long voteId, ParticipateVoteCommand command)
    {
        Vote vote = voteMapper.selectForUpdate(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        if (!"open".equals(vote.getStatus()) || vote.getDeadlineAt() == null
                || !vote.getDeadlineAt().isAfter(LocalDateTime.now()))
        {
            closeIfExpired(vote);
            throw new PetsBusinessException(PetsErrorCode.VOTE_CLOSED, "投票已结束");
        }
        if (ballotMapper.selectCount(new LambdaQueryWrapper<VoteBallot>()
                .eq(VoteBallot::getVoteId, voteId)
                .eq(VoteBallot::getUserId, userId)) > 0)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_ALREADY_SUBMITTED, "已经投过票了");
        }
        long optionId = parseId(command.optionId(), "选项 ID 格式非法");
        VoteOption option = optionMapper.selectById(optionId);
        if (option == null || !option.getVoteId().equals(voteId))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_VOTE_OPTION, "选项不存在");
        }
        String reason = normalizeReason(command.reason());

        VoteBallot ballot = new VoteBallot();
        ballot.setVoteId(voteId);
        ballot.setUserId(userId);
        ballot.setOptionId(optionId);
        ballot.setReason(reason);
        ballot.setCreatedBy(userId);
        ballot.setUpdatedBy(userId);
        try
        {
            ballotMapper.insert(ballot);
        }
        catch (DuplicateKeyException e)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_ALREADY_SUBMITTED, "已经投过票了");
        }

        optionMapper.incrementVoteCount(voteId, optionId);
        mutationMapper.incrementVoteTotal(voteId);
        if (!vote.getCreatedBy().equals(userId))
        {
            messageService.notify(
                    vote.getCreatedBy(),
                    "interaction",
                    "你的投票有新参与",
                    "有人参与了「" + vote.getQuestion() + "」",
                    "vote",
                    voteId,
                    null,
                    "vote-ballot:" + voteId + ":" + userId);
        }
        return detail(voteId, userId).vote();
    }

    @Transactional
    public VoteView cancel(long userId, long voteId)
    {
        Vote vote = voteMapper.selectForUpdate(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        if (!"open".equals(vote.getStatus())) {
            throw new PetsBusinessException(PetsErrorCode.VOTE_CLOSED, "投票已结束，不能取消");
        }
        VoteBallot ballot = ballotMapper.selectOne(new LambdaQueryWrapper<VoteBallot>()
                .eq(VoteBallot::getVoteId, voteId)
                .eq(VoteBallot::getUserId, userId)
                .last("LIMIT 1"));
        if (ballot == null)
        {
            return detail(voteId, userId).vote();
        }
        ballotMapper.deleteById(ballot.getId());
        optionMapper.decrementVoteCount(voteId, ballot.getOptionId());
        mutationMapper.decrementVoteTotal(voteId);
        return detail(voteId, userId).vote();
    }

    @Transactional
    public Success dismiss(long userId, long voteId)
    {
        Vote vote = requireVote(voteId);
        mutationMapper.insertDismissal(userId, vote.getPostId());
        return new Success(true);
    }

    @Transactional
    public DeleteResult delete(long userId, long voteId)
    {
        Vote vote = voteMapper.selectForUpdate(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        Post post = postMapper.selectById(vote.getPostId());
        if (post == null || !post.getUserId().equals(userId))
        {
            throw new PetsBusinessException(PetsErrorCode.FORBIDDEN, "只能删除自己发起的投票");
        }
        List<VoteImage> voteImages = imageMapper.selectList(
                new LambdaQueryWrapper<VoteImage>().eq(VoteImage::getVoteId, voteId));
        List<VoteOption> voteOptions = optionMapper.selectList(
                new LambdaQueryWrapper<VoteOption>().eq(VoteOption::getVoteId, voteId));
        ballotMapper.delete(new LambdaQueryWrapper<VoteBallot>().eq(VoteBallot::getVoteId, voteId));
        optionMapper.delete(new LambdaQueryWrapper<VoteOption>().eq(VoteOption::getVoteId, voteId));
        imageMapper.delete(new LambdaQueryWrapper<VoteImage>().eq(VoteImage::getVoteId, voteId));
        voteImages.forEach(image -> mediaStorageService.releaseIfUnreferenced(image.getMediaFileId()));
        voteOptions.forEach(option -> mediaStorageService.releaseIfUnreferenced(option.getImageFileId()));
        voteMapper.deleteById(voteId);
        postMapper.deleteById(post.getId());
        if ("published".equals(post.getReviewStatus()))
        {
            mutationMapper.adjustProfileCounters(userId, -1, -1);
        }
        return new DeleteResult(Long.toString(voteId));
    }

    /** 定时任务调用：关闭已到期投票。 */
    @Transactional
    public int closeExpired(LocalDateTime now)
    {
        List<Vote> expired = voteMapper.selectExpired(now, 200);
        int closed = 0;
        for (Vote vote : expired)
        {
            if (closeIfExpired(vote))
            {
                closed++;
                if (vote.getCreatedBy() != null)
                {
                    messageService.notify(
                            vote.getCreatedBy(),
                            "service",
                            "投票已结束",
                            "「" + vote.getQuestion() + "」已到截止时间",
                            "vote",
                            vote.getId(),
                            null,
                            "vote-closed:" + vote.getId(),
                            "vote-closed");
                }
            }
        }
        return closed;
    }

    // ------------------------------------------------------------------ 内部

    private boolean closeIfExpired(Vote vote)
    {
        if (!"open".equals(vote.getStatus()))
        {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        if (vote.getDeadlineAt() != null && vote.getDeadlineAt().isAfter(now))
        {
            return false;
        }
        vote.setStatus("closed");
        vote.setClosedAt(now);
        vote.setUpdatedAt(now);
        voteMapper.updateById(vote);
        return true;
    }

    private Vote requireVote(long voteId)
    {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        return vote;
    }

    private void validateOptions(List<CreateVoteOptionCommand> options)
    {
        if (options == null || options.size() < MIN_OPTIONS || options.size() > MAX_OPTIONS)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_VOTE_OPTION, "选项数量需为 2-4 个");
        }
        Set<String> texts = new HashSet<>();
        for (CreateVoteOptionCommand option : options)
        {
            String text = option.text() == null ? "" : option.text().trim();
            if (text.isEmpty() || text.length() > 30)
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_VOTE_OPTION, "选项文字需为 1-30 字");
            }
            if (!texts.add(text))
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_VOTE_OPTION, "选项文字不能重复");
            }
        }
    }

    private List<MediaFile> requireMedia(long userId, List<PostImageCommand> images)
    {
        if (images == null || images.isEmpty())
        {
            return List.of();
        }
        if (images.size() > MAX_VOTE_IMAGES)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "补充图片最多 3 张");
        }
        List<MediaFile> files = new ArrayList<>(images.size());
        for (PostImageCommand image : images)
        {
            files.add(requireOwnedMedia(userId, image.fileId()));
        }
        return files;
    }

    private MediaFile requireOwnedMedia(long userId, String fileId)
    {
        Long id = parseId(fileId, "图片 ID 格式非法");
        MediaFile file = mediaFileMapper.selectById(id);
        if (file == null || file.getOwnerUserId() == null || file.getOwnerUserId() != userId)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片不存在或不属于当前用户");
        }
        return file;
    }

    private Pet resolveLinkedPet(long userId, String petIdValue)
    {
        if (petIdValue == null || petIdValue.isBlank())
        {
            return null;
        }
        long petId = parseId(petIdValue, "宠物 ID 格式非法");
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        boolean isMember = memberMapper.selectCount(
                new LambdaQueryWrapper<com.ruoyi.pets.domain.entity.PetCareMember>()
                        .eq(com.ruoyi.pets.domain.entity.PetCareMember::getPetId, petId)
                        .eq(com.ruoyi.pets.domain.entity.PetCareMember::getUserId, userId)) > 0;
        if (pet.getAdminUserId() != userId && !isMember)
        {
            throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只能关联自己参与养护的宠物");
        }
        return pet;
    }

    private String normalizeCategory(String categoryL1Id)
    {
        if (categoryL1Id == null)
        {
            return "";
        }
        String trimmed = categoryL1Id.trim();
        return "all".equals(trimmed) ? "" : trimmed;
    }

    private String normalizeReason(String reason)
    {
        if (reason == null || reason.isBlank())
        {
            return null;
        }
        String trimmed = reason.trim();
        if (trimmed.length() > MAX_REASON)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_VOTE_REASON, "理由最多 200 字");
        }
        return trimmed;
    }

    private long parseId(String value, String message)
    {
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (RuntimeException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
        }
    }
}
