package com.ruoyi.pets.service.post;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePostCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateReportCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PostImageCommand;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.PostPet;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.domain.query.PostRow;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.ReportResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.domain.result.CommunityResponses.VotePostView;
import com.ruoyi.pets.domain.result.CommunityResponses.LinkedPet;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PostImageMapper;
import com.ruoyi.pets.mapper.PostPetMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.mapper.VoteBallotMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.service.audit.AuditService;
import com.ruoyi.pets.service.audit.ContentSecurityPort.ImageAsset;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.support.ViewAssembler;
import com.ruoyi.pets.support.RegionSupport;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 社区帖子：Feed、详情、发布、删除、点赞、举报与不感兴趣。
 *
 * <p>发布时间、点赞数与审核状态都在同一事务内维护；Feed 过滤本人已 dismiss 的内容。</p>
 */
@Service
public class CommunityService
{
    private static final Set<String> CONTENT_TYPES = Set.of("all", "post", "vote");
    private static final Set<String> SORTS = Set.of("recommended", "latest", "hot");
    private static final Set<String> REPORT_TARGETS = Set.of("post", "vote");
    private static final int MAX_IMAGES = 9;
    private static final int MAX_LINKED_PETS = 3;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final CommunityQueryMapper queryMapper;
    private final CommunityMutationMapper mutationMapper;
    private final PostMapper postMapper;
    private final PostImageMapper postImageMapper;
    private final PostPetMapper postPetMapper;
    private final MediaFileMapper mediaFileMapper;
    private final PetMapper petMapper;
    private final PetCareMemberMapper memberMapper;
    private final VoteMapper voteMapper;
    private final VoteBallotMapper ballotMapper;
    private final ReportMapper reportMapper;
    private final AuditService auditService;
    private final MessageService messageService;
    private final MediaStorageService mediaStorageService;
    private final ViewAssembler assembler;
    private final ObjectMapper objectMapper;

    public CommunityService(
            CommunityQueryMapper queryMapper,
            CommunityMutationMapper mutationMapper,
            PostMapper postMapper,
            PostImageMapper postImageMapper,
            PostPetMapper postPetMapper,
            MediaFileMapper mediaFileMapper,
            PetMapper petMapper,
            PetCareMemberMapper memberMapper,
            VoteMapper voteMapper,
            VoteBallotMapper ballotMapper,
            ReportMapper reportMapper,
            AuditService auditService,
            MessageService messageService,
            MediaStorageService mediaStorageService,
            ViewAssembler assembler,
            ObjectMapper objectMapper)
    {
        this.queryMapper = queryMapper;
        this.mutationMapper = mutationMapper;
        this.postMapper = postMapper;
        this.postImageMapper = postImageMapper;
        this.postPetMapper = postPetMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.petMapper = petMapper;
        this.memberMapper = memberMapper;
        this.voteMapper = voteMapper;
        this.ballotMapper = ballotMapper;
        this.reportMapper = reportMapper;
        this.auditService = auditService;
        this.messageService = messageService;
        this.mediaStorageService = mediaStorageService;
        this.assembler = assembler;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ Feed

    public PageResult<Object> feed(
            Long viewerId,
            String contentType,
            String categoryL1Id,
            String sort,
            String keyword,
            int page,
            int pageSize)
    {
        String safeType = contentType != null && CONTENT_TYPES.contains(contentType)
                ? contentType
                : "all";
        String safeSort = sort != null && SORTS.contains(sort) ? sort : "recommended";
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        List<PostRow> rows = queryMapper.selectFeed(
                viewerId,
                "all".equals(safeType) ? null : safeType,
                categoryL1Id,
                safeSort,
                normalizedKeyword,
                viewerCategories(viewerId),
                (safePage - 1) * safeSize,
                safeSize);
        long total = queryMapper.countFeed(viewerId, safeType, categoryL1Id, normalizedKeyword);

        Map<Long, List<LinkedPet>> linkedPets = assembler.linkedPetsByPost(
                rows.stream().map(PostRow::getId).toList(), viewerId);
        List<Object> items = new ArrayList<>(rows.size());
        for (PostRow row : rows)
        {
            items.add(row.getVoteId() == null
                    ? assembler.toPostView(row, linkedPets.getOrDefault(row.getId(), List.of()), viewerId)
                    : assembler.toVotePostView(row, viewerId));
        }
        return PageResult.of(items, safePage, safeSize, total);
    }

    /**
     * 当前用户参与养护的宠物一级分类，用于推荐排序加权（PRD §5.2）。
     */
    private List<String> viewerCategories(Long viewerId)
    {
        if (viewerId == null)
        {
            return List.of();
        }
        java.util.LinkedHashSet<String> categories = new java.util.LinkedHashSet<>();
        petMapper.selectOwnedPets(viewerId)
                .forEach(pet -> categories.add(pet.getCategoryL1Id()));
        petMapper.selectCarePets(viewerId)
                .forEach(pet -> categories.add(pet.getCategoryL1Id()));
        categories.remove(null);
        categories.remove("");
        return List.copyOf(categories);
    }

    public Object detail(long postId, Long viewerId)
    {
        PostRow row = queryMapper.selectPostRow(postId, viewerId);
        if (row == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在");
        }
        return row.getVoteId() == null
                ? assembler.toPostView(row, viewerId)
                : assembler.toVotePostView(row, viewerId);
    }

    public PageResult<PostView> myPosts(long userId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        List<PostView> items = assembler.toPostViews(
                queryMapper.selectMyPosts(userId, userId, (safePage - 1) * safeSize, safeSize),
                userId);
        return PageResult.of(items, safePage, safeSize, queryMapper.countMyPosts(userId));
    }

    public PageResult<VotePostView> myVotes(long userId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        List<VotePostView> items = queryMapper
                .selectMyVotes(userId, userId, (safePage - 1) * safeSize, safeSize)
                .stream()
                .map(row -> assembler.toVotePostView(row, userId))
                .toList();
        return PageResult.of(items, safePage, safeSize, queryMapper.countMyVotes(userId));
    }

    /**
     * 我参与的投票（契约 §5.17.1）：按本人选票时间倒序，只含已发布投票。
     *
     * <p>与「我的投票」区分：只要提交过选票就算参与，不要求是发起人；已截止的投票仍保留在历史里。</p>
     */
    public PageResult<VotePostView> participatedVotes(long userId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        List<VotePostView> items = queryMapper
                .selectParticipatedVotes(userId, userId, (safePage - 1) * safeSize, safeSize)
                .stream()
                .map(row -> assembler.toVotePostView(row, userId))
                .toList();
        return PageResult.of(items, safePage, safeSize, queryMapper.countParticipatedVotes(userId));
    }

    // ------------------------------------------------------------------ 发布与删除

    @Transactional
    public PostView create(long userId, CreatePostCommand command, RegionRef region)
    {
        List<MediaFile> files = requireMedia(userId, command.images());
        List<Pet> linkedPets = resolveLinkedPets(userId, command);
        Pet linkedPet = linkedPets.isEmpty() ? null : linkedPets.get(0);
        LocalDateTime now = LocalDateTime.now();

        Post post = new Post();
        post.setUserId(userId);
        post.setCardType("image");
        post.setContent(command.content() == null ? "" : command.content().trim());
        post.setCoverUrl(files.get(0).getUrl());
        post.setImageWidth(files.get(0).getWidth());
        post.setImageHeight(files.get(0).getHeight());
        post.setCategoryL1Id(linkedPet == null
                ? normalizeCategory(command.categoryL1Id())
                : linkedPet.getCategoryL1Id());
        post.setTags(writeTags(command.tags()));
        post.setPetId(linkedPet == null ? null : linkedPet.getId());
        RegionSupport.apply(post, region);
        post.setReviewStatus("pending");
        post.setLikeCount(0);
        post.setCreatedBy(userId);
        post.setUpdatedBy(userId);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        postMapper.insert(post);
        saveLinkedPets(userId, post.getId(), linkedPets);

        int sort = 0;
        for (MediaFile file : files)
        {
            PostImage image = new PostImage();
            image.setPostId(post.getId());
            image.setMediaFileId(file.getId());
            image.setImageUrl(file.getUrl());
            image.setWidth(file.getWidth());
            image.setHeight(file.getHeight());
            image.setSortOrder(sort++);
            image.setCreatedBy(userId);
            image.setUpdatedBy(userId);
            postImageMapper.insert(image);
            mutationMapper.publishMedia(file.getId());
        }

        auditService.submit(
                "post",
                post.getId(),
                userId,
                "publish",
                postAuditText(post.getContent(), command.tags()),
                files.stream().map(file -> new ImageAsset(file.getId(), file.getUrl())).toList());

        PostRow row = queryMapper.selectPostRow(post.getId(), userId);
        return assembler.toPostView(row, userId);
    }

    /**
     * 已驳回帖子原位重提：保留帖子 ID，替换内容、图片和关联宠物后创建新审核任务。
     */
    @Transactional
    public PostView resubmit(long userId, long postId, CreatePostCommand command, RegionRef region)
    {
        Post post = requirePost(postId);
        if (!post.getUserId().equals(userId))
        {
            throw new PetsBusinessException(PetsErrorCode.FORBIDDEN, "只能重提自己发布的帖子");
        }
        if (!"rejected".equals(post.getReviewStatus()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.CONTENT_REVIEW_STATE_INVALID,
                    "只有已驳回内容可以重新提交");
        }
        if ("vote".equals(post.getCardType()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.CONTENT_REVIEW_STATE_INVALID,
                    "投票请使用投票重提接口");
        }

        List<MediaFile> files = requireMedia(userId, command.images());
        List<Pet> linkedPets = resolveLinkedPets(userId, command);
        Pet linkedPet = linkedPets.isEmpty() ? null : linkedPets.get(0);
        LocalDateTime now = LocalDateTime.now();
        List<PostImage> oldImages = postImageMapper.selectList(
                new LambdaQueryWrapper<PostImage>().eq(PostImage::getPostId, postId));

        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, postId)
                .set(Post::getContent, command.content() == null ? "" : command.content().trim())
                .set(Post::getCoverUrl, files.get(0).getUrl())
                .set(Post::getImageWidth, files.get(0).getWidth())
                .set(Post::getImageHeight, files.get(0).getHeight())
                .set(Post::getCategoryL1Id, linkedPet == null
                        ? normalizeCategory(command.categoryL1Id())
                        : linkedPet.getCategoryL1Id())
                .set(Post::getTags, writeTags(command.tags()))
                .set(Post::getPetId, linkedPet == null ? null : linkedPet.getId())
                .set(Post::getProvinceId, region == null ? null : region.id())
                .set(Post::getProvinceName, region == null ? null : region.name())
                .set(Post::getUpdatedBy, userId)
                .set(Post::getUpdatedAt, now));

        postImageMapper.delete(new LambdaQueryWrapper<PostImage>().eq(PostImage::getPostId, postId));
        postPetMapper.delete(new LambdaQueryWrapper<PostPet>().eq(PostPet::getPostId, postId));
        saveLinkedPets(userId, postId, linkedPets);

        int sort = 0;
        Set<Long> retainedFileIds = new LinkedHashSet<>();
        for (MediaFile file : files)
        {
            PostImage image = new PostImage();
            image.setPostId(postId);
            image.setMediaFileId(file.getId());
            image.setImageUrl(file.getUrl());
            image.setWidth(file.getWidth());
            image.setHeight(file.getHeight());
            image.setSortOrder(sort++);
            image.setCreatedBy(userId);
            image.setUpdatedBy(userId);
            postImageMapper.insert(image);
            mutationMapper.publishMedia(file.getId());
            retainedFileIds.add(file.getId());
        }
        oldImages.stream()
                .map(PostImage::getMediaFileId)
                .filter(java.util.Objects::nonNull)
                .filter(fileId -> !retainedFileIds.contains(fileId))
                .distinct()
                .forEach(mediaStorageService::releaseIfUnreferenced);

        auditService.submit(
                "post",
                postId,
                userId,
                "publish",
                postAuditText(command.content(), command.tags()),
                files.stream().map(file -> new ImageAsset(file.getId(), file.getUrl())).toList());
        PostRow row = queryMapper.selectPostRow(postId, userId);
        return assembler.toPostView(row, userId);
    }

    @Transactional
    public DeleteResult delete(long userId, long postId)
    {
        Post post = requirePost(postId);
        if (!post.getUserId().equals(userId))
        {
            throw new PetsBusinessException(PetsErrorCode.FORBIDDEN, "只能删除自己发布的内容");
        }
        List<PostImage> images = postImageMapper.selectList(new LambdaQueryWrapper<PostImage>()
                .eq(PostImage::getPostId, postId));
        postImageMapper.delete(new LambdaQueryWrapper<PostImage>()
                .eq(PostImage::getPostId, postId));
        images.forEach(image -> mediaStorageService.releaseIfUnreferenced(image.getMediaFileId()));
        if (post.getPetId() != null && "vote".equals(post.getCardType()))
        {
            ballotMapper.delete(new LambdaQueryWrapper<com.ruoyi.pets.domain.entity.VoteBallot>()
                    .eq(com.ruoyi.pets.domain.entity.VoteBallot::getVoteId, postId));
            voteMapper.deleteById(postId);
        }
        postPetMapper.delete(new LambdaQueryWrapper<PostPet>().eq(PostPet::getPostId, postId));
        postMapper.deleteById(postId);
        if ("published".equals(post.getReviewStatus()))
        {
            boolean isVote = "vote".equals(post.getCardType());
            mutationMapper.adjustProfileCounters(
                    userId,
                    isVote ? 0 : -1,
                    isVote ? -1 : 0);
        }
        return new DeleteResult(Long.toString(postId));
    }

    // ------------------------------------------------------------------ 点赞与举报

    @Transactional
    public LikeState like(long userId, long postId)
    {
        Post post = requirePost(postId);
        if (!"published".equals(post.getReviewStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_STATE_CONFLICT, "内容尚未发布");
        }
        int inserted = mutationMapper.insertPostLike(postId, userId);
        if (inserted > 0)
        {
            mutationMapper.incrementPostLikeCount(postId, userId);
            mutationMapper.adjustProfileLikeCount(post.getUserId(), 1);
            if (!post.getUserId().equals(userId))
            {
                messageService.notify(
                        post.getUserId(),
                        "interaction",
                        "收到一个赞",
                        "你的内容被点赞了",
                        "post",
                        postId,
                        null,
                        "post-like:" + postId + ":" + userId);
            }
        }
        Post latest = postMapper.selectById(postId);
        return new LikeState(true, latest.getLikeCount() == null ? 0 : latest.getLikeCount(), 0);
    }

    @Transactional
    public LikeState unlike(long userId, long postId)
    {
        Post post = requirePost(postId);
        int deleted = mutationMapper.deletePostLike(postId, userId);
        if (deleted > 0)
        {
            mutationMapper.decrementPostLikeCount(postId, userId);
            mutationMapper.adjustProfileLikeCount(post.getUserId(), -1);
        }
        Post latest = postMapper.selectById(postId);
        return new LikeState(false, latest.getLikeCount() == null ? 0 : latest.getLikeCount(), 0);
    }

    @Transactional
    public ReportResult report(long userId, CreateReportCommand command)
    {
        if (!REPORT_TARGETS.contains(command.targetType()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报目标类型非法");
        }
        long targetId = parseId(command.targetId(), "举报目标 ID 格式非法");
        if ("post".equals(command.targetType()))
        {
            requirePost(targetId);
        }
        else if (voteMapper.selectById(targetId) == null)
        {
            throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(command.targetType());
        report.setTargetId(targetId);
        report.setReason(command.reason());
        report.setDetail(command.detail() == null ? "" : command.detail());
        report.setStatus("pending");
        report.setCreatedBy(userId);
        report.setUpdatedBy(userId);
        report.setCreatedAt(now);
        report.setUpdatedAt(now);
        reportMapper.insert(report);

        // 举报进入独立人工审核任务，并保留原举报记录关联。
        auditService.submitReport(command.targetType(), targetId, userId, report.getId());
        return new ReportResult(
                Long.toString(report.getId()),
                report.getStatus(),
                TimeSupport.toOffsetDateTime(now));
    }

    @Transactional
    public Success dismiss(long userId, long targetId, boolean isVote)
    {
        long postId = targetId;
        if (isVote)
        {
            var vote = voteMapper.selectById(targetId);
            if (vote == null)
            {
                throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
            }
            postId = vote.getPostId();
        }
        else
        {
            requirePost(targetId);
        }
        mutationMapper.insertDismissal(userId, postId);
        return new Success(true);
    }

    // ------------------------------------------------------------------ 内部

    public Post requirePost(long postId)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    /** 供投票服务复用：列表项统一装配。 */
    public VotePostView voteView(PostRow row, Long viewerId)
    {
        return assembler.toVotePostView(row, viewerId);
    }

    private List<MediaFile> requireMedia(long userId, List<PostImageCommand> images)
    {
        if (images == null || images.isEmpty() || images.size() > MAX_IMAGES)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "图片数量需为 1-9 张");
        }
        List<MediaFile> files = new ArrayList<>(images.size());
        for (PostImageCommand image : images)
        {
            Long id = parseId(image.fileId(), "图片 ID 格式非法");
            MediaFile file = mediaFileMapper.selectById(id);
            if (file == null || file.getOwnerUserId() == null || file.getOwnerUserId() != userId)
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片不存在或不属于当前用户");
            }
            files.add(file);
        }
        return files;
    }

    /**
     * 解析发帖关联的宠物：最多 3 只，保持请求顺序。
     *
     * <p>契约 §5.11：{@code petIds} 为准，{@code petId} 保留为单宠兼容字段；
     * {@code petCategoryL1Ids} 与 {@code petIds} 一一对应，个数不一致视为参数非法（分类本身以宠物档案为准）。</p>
     */
    private List<Pet> resolveLinkedPets(long userId, CreatePostCommand command)
    {
        List<String> petIds = command.petIds() == null ? List.of() : command.petIds();
        List<String> categories = command.petCategoryL1Ids() == null ? List.of() : command.petCategoryL1Ids();
        List<String> effective = petIds.stream()
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .toList();
        if (effective.isEmpty())
        {
            Pet single = requireLinkedPet(userId, command.petId());
            return single == null ? List.of() : List.of(single);
        }
        if (effective.size() > MAX_LINKED_PETS)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "最多关联 3 只宠物");
        }
        if (!categories.isEmpty() && categories.size() != effective.size())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "petCategoryL1Ids（" + categories.size() + " 个）必须与 petIds（"
                            + effective.size() + " 个）一一对应");
        }
        List<Pet> pets = new ArrayList<>(effective.size());
        for (String petId : effective)
        {
            pets.add(requireLinkedPet(userId, petId));
        }
        return pets;
    }

    private void saveLinkedPets(long userId, long postId, List<Pet> pets)
    {
        int order = 0;
        for (Pet pet : pets)
        {
            PostPet row = new PostPet();
            row.setPostId(postId);
            row.setPetId(pet.getId());
            row.setCategoryL1Id(pet.getCategoryL1Id() == null ? "" : pet.getCategoryL1Id());
            row.setSortOrder(order++);
            row.setCreatedBy(userId);
            row.setUpdatedBy(userId);
            row.setCreatedAt(java.time.LocalDateTime.now());
            row.setUpdatedAt(java.time.LocalDateTime.now());
            postPetMapper.insert(row);
        }
    }

    private Pet requireLinkedPet(long userId, String petIdValue)
    {
        if (petIdValue == null || petIdValue.isBlank())
        {
            return null;
        }
        Long petId = parseId(petIdValue, "宠物 ID 格式非法");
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

    private String writeTags(List<String> tags)
    {
        try
        {
            return objectMapper.writeValueAsString(tags == null ? List.of() : tags);
        }
        catch (JsonProcessingException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "话题标签格式无效");
        }
    }

    private String postAuditText(String content, List<String> tags)
    {
        String body = content == null ? "" : content.trim();
        String tagText = tags == null ? "" : String.join(" ", tags);
        return (body + "\n" + tagText).trim();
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
