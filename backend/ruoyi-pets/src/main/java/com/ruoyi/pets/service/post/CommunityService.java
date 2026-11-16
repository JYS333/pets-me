package com.ruoyi.pets.service.post;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePostCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateReportCommand;
import com.ruoyi.pets.domain.entity.FeedDismissal;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.PostLike;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteBallot;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.query.FeedQuery;
import com.ruoyi.pets.domain.query.FeedRow;
import com.ruoyi.pets.domain.query.ReasonRow;
import com.ruoyi.pets.domain.result.CommunityResponses.Author;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PetCard;
import com.ruoyi.pets.domain.result.CommunityResponses.PostImageView;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.Reason;
import com.ruoyi.pets.domain.result.CommunityResponses.ReportResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteOptionView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.FeedDismissalMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetTimelineItemMapper;
import com.ruoyi.pets.mapper.PostImageMapper;
import com.ruoyi.pets.mapper.PostLikeMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.mapper.VoteBallotMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.service.audit.AuditService;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.profile.ProfileService;
import com.ruoyi.pets.support.CursorCodec;
import com.ruoyi.pets.support.PageSupport;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommunityService
{
    private static final Set<String> CATEGORIES = Set.of("all", "cat", "dog", "other");
    private static final Set<String> SORTS = Set.of("recommend", "new", "hot");
    private static final Set<String> SPECIES = Set.of("cat", "dog", "other");

    private final CommunityQueryMapper queryMapper;
    private final CommunityMutationMapper mutationMapper;
    private final PostMapper postMapper;
    private final PostImageMapper postImageMapper;
    private final PostLikeMapper postLikeMapper;
    private final FeedDismissalMapper dismissalMapper;
    private final VoteMapper voteMapper;
    private final VoteOptionMapper voteOptionMapper;
    private final VoteBallotMapper voteBallotMapper;
    private final ReportMapper reportMapper;
    private final AuditTaskMapper auditTaskMapper;
    private final PetMapper petMapper;
    private final PetTimelineItemMapper timelineMapper;
    private final PmUserProfileMapper profileMapper;
    private final MediaFileMapper mediaFileMapper;
    private final MediaStorageService mediaStorageService;
    private final ProfileService profileService;
    private final AuditService auditService;
    private final MessageService messageService;

    public CommunityService(
            CommunityQueryMapper queryMapper,
            CommunityMutationMapper mutationMapper,
            PostMapper postMapper,
            PostImageMapper postImageMapper,
            PostLikeMapper postLikeMapper,
            FeedDismissalMapper dismissalMapper,
            VoteMapper voteMapper,
            VoteOptionMapper voteOptionMapper,
            VoteBallotMapper voteBallotMapper,
            ReportMapper reportMapper,
            AuditTaskMapper auditTaskMapper,
            PetMapper petMapper,
            PetTimelineItemMapper timelineMapper,
            PmUserProfileMapper profileMapper,
            MediaFileMapper mediaFileMapper,
            MediaStorageService mediaStorageService,
            ProfileService profileService,
            AuditService auditService,
            MessageService messageService)
    {
        this.queryMapper = queryMapper;
        this.mutationMapper = mutationMapper;
        this.postMapper = postMapper;
        this.postImageMapper = postImageMapper;
        this.postLikeMapper = postLikeMapper;
        this.dismissalMapper = dismissalMapper;
        this.voteMapper = voteMapper;
        this.voteOptionMapper = voteOptionMapper;
        this.voteBallotMapper = voteBallotMapper;
        this.reportMapper = reportMapper;
        this.auditTaskMapper = auditTaskMapper;
        this.petMapper = petMapper;
        this.timelineMapper = timelineMapper;
        this.profileMapper = profileMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.mediaStorageService = mediaStorageService;
        this.profileService = profileService;
        this.auditService = auditService;
        this.messageService = messageService;
    }

    public CursorPage<PostView> feed(
            Long viewerId,
            String cursor,
            Integer limit,
            String category,
            String sort,
            String search)
    {
        String normalizedCategory = category == null || category.isBlank() ? "all" : category;
        String normalizedSort = sort == null || sort.isBlank() ? "recommend" : sort;
        if ("recommended".equals(normalizedSort))
        {
            normalizedSort = "recommend";
        }
        if ("latest".equals(normalizedSort))
        {
            normalizedSort = "new";
        }
        if (!CATEGORIES.contains(normalizedCategory))
        {
            throw invalid("分类无效");
        }
        if (!SORTS.contains(normalizedSort))
        {
            throw invalid("排序方式无效");
        }
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        FeedQuery query = new FeedQuery();
        query.setViewerId(viewerId);
        query.setCategory(normalizedCategory);
        query.setSort(normalizedSort);
        query.setSearch(search == null ? "" : search.trim());
        query.setCursorScore(decoded == null ? null : decoded.score());
        query.setCursorId(decoded == null ? null : decoded.id());
        query.setLimit(pageSize + 1);
        List<FeedRow> rows = queryMapper.selectFeed(query);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<PostView> posts = buildPosts(rows, viewerId, false);
        String nextCursor = rows.isEmpty() ? ""
                : CursorCodec.encode(
                        rows.get(rows.size() - 1).getFeedScore(),
                        rows.get(rows.size() - 1).getPostId());
        return new CursorPage<>(posts, hasMore ? nextCursor : "", hasMore);
    }

    public PostView getPost(long postId, Long viewerId)
    {
        FeedRow row = queryMapper.selectPostRow(postId, viewerId);
        if (row == null)
        {
            throw postNotFound();
        }
        Post post = postMapper.selectById(postId);
        boolean author = viewerId != null && viewerId.equals(post.getUserId());
        if (!"online".equals(post.getReviewStatus()) && !author)
        {
            throw postNotFound();
        }
        return buildPosts(List.of(row), viewerId, true).get(0);
    }

    public CursorPage<PostView> myPosts(long userId, String cursor, Integer limit)
    {
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<FeedRow> rows = queryMapper.selectMyPosts(
                userId,
                userId,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<PostView> posts = buildPosts(rows, userId, false);
        String nextCursor = rows.isEmpty() ? ""
                : CursorCodec.encode(rows.get(rows.size() - 1).getFeedScore(),
                        rows.get(rows.size() - 1).getPostId());
        return new CursorPage<>(posts, hasMore ? nextCursor : "", hasMore);
    }

    @Transactional
    public PostView createPost(long userId, CreatePostCommand command)
    {
        profileService.ensureProfile(userId);
        String content = command.content() == null ? "" : command.content().trim();
        if (content.length() > 1000)
        {
            throw invalid("正文不能超过 1000 字");
        }
        if (command.images() == null || command.images().isEmpty() || command.images().size() > 9)
        {
            throw invalid("请上传 1 至 9 张图片");
        }

        List<MediaFile> mediaFiles = command.images().stream()
                .map(image -> mediaStorageService.requireOwnedFile(
                        userId, parseId(image.fileId(), "图片ID无效")))
                .toList();
        Pet pet = resolvePostPet(userId, command.petId());
        String species = resolveSpecies(pet, command.petSpecies());
        MediaFile cover = mediaFiles.get(0);

        LocalDateTime now = LocalDateTime.now();
        Post post = new Post();
        post.setUserId(userId);
        post.setCardType("image");
        post.setContent(content);
        post.setCoverUrl(cover.getUrl());
        post.setImageWidth(cover.getWidth());
        post.setImageHeight(cover.getHeight());
        post.setSpecies(species);
        post.setPetId(pet == null ? null : pet.getId());
        post.setReviewStatus("pending");
        post.setLikeCount(0);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);

        for (int index = 0; index < mediaFiles.size(); index++)
        {
            MediaFile media = mediaFiles.get(index);
            PostImage image = new PostImage();
            image.setPostId(post.getId());
            image.setMediaFileId(media.getId());
            image.setImageUrl(media.getUrl());
            image.setWidth(media.getWidth());
            image.setHeight(media.getHeight());
            image.setSortOrder(index);
            image.setCreatedAt(now);
            postImageMapper.insert(image);
            mutationMapper.publishMedia(media.getId());
        }
        auditService.createPostTask(post.getId());
        addPostTimeline(post, content);
        auditService.autoApprove(post.getId());
        return getPost(post.getId(), userId);
    }

    @Transactional
    public LikeState like(long userId, long postId)
    {
        Post post = requirePost(postId);
        if (!"online".equals(post.getReviewStatus()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.CONTENT_UNAVAILABLE, "内容尚未公开");
        }
        if (Long.valueOf(userId).equals(post.getUserId()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.CONTENT_UNAVAILABLE, "不能点赞自己的内容");
        }
        int inserted = mutationMapper.insertLike(postId, userId);
        if (inserted == 1)
        {
            if (mutationMapper.incrementLikeCount(postId) == 0)
            {
                mutationMapper.deleteLike(postId, userId);
                throw new PetsBusinessException(
                        PetsErrorCode.CONTENT_STATE_CONFLICT, "内容状态已变化");
            }
            messageService.createInteraction(
                    post.getUserId(),
                    "有人赞了你的动态",
                    "你的动态收获了一个新的赞。",
                    "{\"type\":\"like\",\"postId\":\"" + postId + "\"}");
        }
        return currentLikeState(userId, postId);
    }

    @Transactional
    public LikeState unlike(long userId, long postId)
    {
        requirePost(postId);
        int deleted = mutationMapper.deleteLike(postId, userId);
        if (deleted == 1)
        {
            mutationMapper.decrementLikeCount(postId);
        }
        return currentLikeState(userId, postId);
    }

    @Transactional
    public Success dismissVote(long userId, long voteId)
    {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        mutationMapper.insertDismissal(userId, vote.getPostId());
        return new Success(true);
    }

    @Transactional
    public ReportResult report(long userId, CreateReportCommand command)
    {
        if (!Set.of("post", "vote").contains(command.targetType()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报目标类型无效");
        }
        long targetId = parseId(command.targetId(), "举报目标无效");
        Long postId;
        if ("vote".equals(command.targetType()))
        {
            Vote vote = voteMapper.selectById(targetId);
            if (vote == null)
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报目标不存在");
            }
            postId = vote.getPostId();
        }
        else
        {
            postId = targetId;
        }
        Post post = postMapper.selectById(postId);
        if (post == null || !"online".equals(post.getReviewStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报目标不存在");
        }

        Report existing = findReport(userId, command.targetType(), targetId);
        if (existing != null)
        {
            return toReportResult(existing);
        }
        LocalDateTime now = LocalDateTime.now();
        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(command.targetType());
        report.setTargetId(targetId);
        report.setReason(command.reason().trim());
        report.setDetail(trimToNull(command.detail()));
        report.setStatus("pending");
        report.setCreatedAt(now);
        report.setUpdatedAt(now);
        try
        {
            reportMapper.insert(report);
        }
        catch (DuplicateKeyException e)
        {
            return toReportResult(findReport(userId, command.targetType(), targetId));
        }
        return toReportResult(report);
    }

    @Transactional
    public DeleteResult deletePost(long userId, long postId)
    {
        Post post = requirePost(postId);
        if (!Long.valueOf(userId).equals(post.getUserId()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.FORBIDDEN, "仅作者可删除内容");
        }
        List<PostImage> images = queryMapper.selectPostImages(postId);
        List<String> objectKeys = new ArrayList<>();
        for (PostImage image : images)
        {
            MediaFile media = mediaFileMapper.selectById(image.getMediaFileId());
            if (media != null && media.getObjectKey() != null)
            {
                objectKeys.add(media.getObjectKey());
            }
        }
        List<Vote> votes = voteMapper.selectList(new LambdaQueryWrapper<Vote>()
                .eq(Vote::getPostId, postId));
        List<Long> voteIds = votes.stream().map(Vote::getId).toList();
        if (!voteIds.isEmpty())
        {
            voteBallotMapper.delete(new LambdaQueryWrapper<VoteBallot>()
                    .in(VoteBallot::getVoteId, voteIds));
            voteOptionMapper.delete(new LambdaQueryWrapper<VoteOption>()
                    .in(VoteOption::getVoteId, voteIds));
            reportMapper.delete(new LambdaQueryWrapper<Report>()
                    .eq(Report::getTargetType, "vote")
                    .in(Report::getTargetId, voteIds));
            voteMapper.delete(new LambdaQueryWrapper<Vote>()
                    .in(Vote::getId, voteIds));
        }
        postLikeMapper.delete(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, postId));
        dismissalMapper.delete(new LambdaQueryWrapper<FeedDismissal>()
                .eq(FeedDismissal::getPostId, postId));
        reportMapper.delete(new LambdaQueryWrapper<Report>()
                .eq(Report::getTargetType, "post")
                .eq(Report::getTargetId, postId));
        auditTaskMapper.delete(new LambdaQueryWrapper<com.ruoyi.pets.domain.entity.AuditTask>()
                .eq(com.ruoyi.pets.domain.entity.AuditTask::getTargetType, "post")
                .eq(com.ruoyi.pets.domain.entity.AuditTask::getTargetId, postId));
        postImageMapper.delete(new LambdaQueryWrapper<PostImage>()
                .eq(PostImage::getPostId, postId));
        postMapper.deleteById(postId);
        if ("online".equals(post.getReviewStatus()))
        {
            mutationMapper.adjustProfileCounters(
                    userId, -1, "vote".equals(post.getCardType()) ? -1 : 0);
        }
        boolean cleanupPending = mediaStorageService.queueCleanup(objectKeys);
        return new DeleteResult(true, cleanupPending);
    }

    public PostView getVotePost(long voteId, Long viewerId)
    {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null)
        {
            throw voteNotFound();
        }
        FeedRow row = queryMapper.selectPostRow(vote.getPostId(), viewerId);
        if (row == null || row.getVoteId() == null)
        {
            throw voteNotFound();
        }
        Post post = postMapper.selectById(vote.getPostId());
        boolean participant = hasVoted(viewerId, voteId);
        boolean author = viewerId != null && Long.valueOf(viewerId).equals(post.getUserId());
        boolean ended = !vote.getDeadlineAt().isAfter(LocalDateTime.now())
                || !"open".equals(vote.getStatus());
        if ((!participant && !ended && !author) && !"online".equals(post.getReviewStatus()))
        {
            throw voteNotFound();
        }
        return buildPosts(List.of(row), viewerId, true).get(0);
    }

    public CursorPage<Reason> reasons(
            long voteId, Long viewerId, String cursor, Integer limit)
    {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null)
        {
            throw voteNotFound();
        }
        if (!hasVoted(viewerId, voteId) && vote.getDeadlineAt().isAfter(LocalDateTime.now()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.FORBIDDEN, "参与投票或投票截止后可查看理由");
        }
        Post post = postMapper.selectById(vote.getPostId());
        if (post == null || (!"online".equals(post.getReviewStatus())
                && !hasVoted(viewerId, voteId)))
        {
            throw voteNotFound();
        }
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<ReasonRow> rows = queryMapper.selectReasons(
                voteId,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<Reason> reasons = rows.stream().map(this::toReason).toList();
        String nextCursor = rows.isEmpty() ? ""
                : CursorCodec.encode(rows.get(rows.size() - 1).getCursorScore(),
                        rows.get(rows.size() - 1).getBallotId());
        return new CursorPage<>(reasons, hasMore ? nextCursor : "", hasMore);
    }

    public CursorPage<PostView> myVotes(long userId, String cursor, Integer limit)
    {
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<FeedRow> rows = queryMapper.selectMyVotes(
                userId,
                userId,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<PostView> posts = buildPosts(rows, userId, false);
        String nextCursor = rows.isEmpty() ? ""
                : CursorCodec.encode(rows.get(rows.size() - 1).getFeedScore(),
                        rows.get(rows.size() - 1).getPostId());
        return new CursorPage<>(posts, hasMore ? nextCursor : "", hasMore);
    }

    public Post requirePost(long postId)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            throw postNotFound();
        }
        return post;
    }

    private List<PostView> buildPosts(
            List<FeedRow> rows, Long viewerId, boolean detail)
    {
        if (rows.isEmpty())
        {
            return List.of();
        }
        List<Long> voteIds = rows.stream()
                .map(FeedRow::getVoteId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, List<VoteOption>> optionsByVote = new HashMap<>();
        if (!voteIds.isEmpty())
        {
            for (VoteOption option : queryMapper.selectVoteOptions(voteIds))
            {
                optionsByVote.computeIfAbsent(option.getVoteId(), ignored -> new ArrayList<>())
                        .add(option);
            }
        }
        List<PostView> responses = new ArrayList<>(rows.size());
        for (FeedRow row : rows)
        {
            responses.add(toPost(row, optionsByVote.get(row.getVoteId()), viewerId, detail));
        }
        return responses;
    }

    private PostView toPost(
            FeedRow row,
            List<VoteOption> options,
            Long viewerId,
            boolean detail)
    {
        Author author = new Author(
                Long.toString(row.getAuthorId()), row.getNickname(), row.getAvatarUrl());
        List<PostImageView> images = detail && "image".equals(row.getCardType())
                ? queryMapper.selectPostImages(row.getPostId()).stream()
                        .map(image -> new PostImageView(
                                Long.toString(image.getMediaFileId()),
                                image.getImageUrl(),
                                image.getWidth(),
                                image.getHeight(),
                                image.getSortOrder()))
                        .toList()
                : null;
        PetCard petCard = null;
        if (detail && row.getPetId() != null)
        {
            Pet pet = queryMapper.selectPublicPetCard(row.getPetId());
            if (pet != null)
            {
                petCard = new PetCard(
                        Long.toString(pet.getId()),
                        pet.getName(),
                        pet.getSpecies(),
                        pet.getBreed(),
                        pet.getAvatarUrl());
            }
        }

        VoteView vote = null;
        List<Reason> reasonSummary = null;
        if (row.getVoteId() != null)
        {
            boolean voted = integerAsBoolean(row.getHasVoted());
            boolean ended = row.getDeadlineAt() == null
                    || !row.getDeadlineAt().isAfter(LocalDateTime.now())
                    || !"open".equals(row.getVoteStatus());
            boolean showCounts = voted || ended;
            List<VoteOptionView> optionResponses = options == null ? List.of()
                    : options.stream()
                            .map(option -> new VoteOptionView(
                                    Long.toString(option.getId()),
                                    option.getText(),
                                    option.getImageUrl() == null ? "" : option.getImageUrl(),
                                    showCounts ? option.getVoteCount() : 0))
                            .toList();
            vote = new VoteView(
                    Long.toString(row.getVoteId()),
                    row.getQuestion(),
                    optionResponses,
                    showCounts ? value(row.getReasonCount()) : 0,
                    author,
                    row.getSpecies(),
                    TimeSupport.toOffsetDateTime(row.getCreatedAt()),
                    TimeSupport.toOffsetDateTime(row.getDeadlineAt()),
                    voted,
                    row.getSelectedOptionId() == null
                            ? null : Long.toString(row.getSelectedOptionId()),
                    showCounts ? value(row.getTotalVotes()) : 0);
            if (detail && showCounts)
            {
                reasonSummary = queryMapper.selectReasons(
                                row.getVoteId(), null, null, 3)
                        .stream()
                        .map(this::toReason)
                        .toList();
            }
        }

        return new PostView(
                Long.toString(row.getVoteId() == null ? row.getPostId() : row.getVoteId()),
                row.getCardType(),
                "vote".equals(row.getCardType()) ? 2 : 1,
                row.getContent(),
                row.getCoverUrl(),
                row.getImageWidth(),
                row.getImageHeight(),
                row.getSpecies(),
                row.getPetId() == null ? null : Long.toString(row.getPetId()),
                author,
                value(row.getLikeCount()),
                integerAsBoolean(row.getLiked()),
                TimeSupport.toOffsetDateTime(row.getCreatedAt()),
                row.getReviewStatus(),
                images,
                petCard,
                vote,
                reasonSummary);
    }

    private Reason toReason(ReasonRow row)
    {
        return new Reason(
                Long.toString(row.getBallotId()),
                Long.toString(row.getVoteId()),
                Long.toString(row.getOptionId()),
                row.getOptionText(),
                row.getReason(),
                new Author(
                        Long.toString(row.getUserId()), row.getNickname(), row.getAvatarUrl()),
                TimeSupport.toOffsetDateTime(row.getCreatedAt()));
    }

    private boolean hasVoted(Long userId, long voteId)
    {
        return userId != null && voteBallotMapper.selectCount(
                new LambdaQueryWrapper<VoteBallot>()
                        .eq(VoteBallot::getVoteId, voteId)
                        .eq(VoteBallot::getUserId, userId)) > 0;
    }

    private Pet resolvePostPet(long userId, String petId)
    {
        if (petId == null || petId.isBlank())
        {
            return null;
        }
        Pet pet = petMapper.selectById(parseId(petId, "宠物ID无效"));
        if (pet == null || !Long.valueOf(userId).equals(pet.getUserId())
                || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        return pet;
    }

    private String resolveSpecies(Pet pet, String fallback)
    {
        if (pet != null)
        {
            return pet.getSpecies();
        }
        return fallback != null && SPECIES.contains(fallback) ? fallback : "other";
    }

    private void addPostTimeline(Post post, String content)
    {
        if (post.getPetId() == null || content.isBlank())
        {
            return;
        }
        com.ruoyi.pets.domain.entity.PetTimelineItem item =
                new com.ruoyi.pets.domain.entity.PetTimelineItem();
        item.setPetId(post.getPetId());
        item.setHappenedAt(post.getCreatedAt());
        item.setContent(content.substring(0, Math.min(200, content.length())));
        item.setImageUrl(post.getCoverUrl());
        item.setRefPostId(post.getId());
        item.setSourceType("post");
        item.setSourceId(post.getId());
        item.setCreatedAt(LocalDateTime.now());
        try
        {
            // post 帖子同步也通过来源键防重。
            timelineMapper.insert(item);
        }
        catch (DuplicateKeyException ignored)
        {
            // 已同步。
        }
    }

    private LikeState currentLikeState(long userId, long postId)
    {
        Post post = requirePost(postId);
        boolean liked = postLikeMapper.selectCount(
                new LambdaQueryWrapper<PostLike>()
                        .eq(PostLike::getPostId, postId)
                        .eq(PostLike::getUserId, userId)) > 0;
        return new LikeState(liked, value(post.getLikeCount()));
    }

    private Report findReport(long userId, String targetType, long targetId)
    {
        return reportMapper.selectOne(new LambdaQueryWrapper<Report>()
                .eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, targetType)
                .eq(Report::getTargetId, targetId)
                .last("LIMIT 1"));
    }

    private ReportResult toReportResult(Report report)
    {
        return new ReportResult(
                Long.toString(report.getId()),
                report.getStatus(),
                TimeSupport.toOffsetDateTime(report.getCreatedAt()));
    }

    private long parseId(String id, String message)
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
            throw invalid(message);
        }
    }

    private boolean integerAsBoolean(Integer value)
    {
        return value != null && value == 1;
    }

    private int value(Integer value)
    {
        return value == null ? 0 : value;
    }

    private String trimToNull(String value)
    {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }

    private PetsBusinessException postNotFound()
    {
        return new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在或不可见");
    }

    private PetsBusinessException voteNotFound()
    {
        return new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在或不可见");
    }
}
