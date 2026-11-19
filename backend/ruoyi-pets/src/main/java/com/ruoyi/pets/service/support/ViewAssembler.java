package com.ruoyi.pets.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.VoteImage;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.query.PostRow;
import com.ruoyi.pets.domain.result.CommunityResponses.CategoryRef;
import com.ruoyi.pets.domain.result.CommunityResponses.FirstLevelRef;
import com.ruoyi.pets.domain.result.CommunityResponses.LinkedPet;
import com.ruoyi.pets.domain.result.CommunityResponses.MediaView;
import com.ruoyi.pets.domain.result.CommunityResponses.PetImageView;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteOptionView;
import com.ruoyi.pets.domain.result.CommunityResponses.VotePostView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteView;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.mapper.PostImageMapper;
import com.ruoyi.pets.mapper.VoteImageMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.support.TimeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 把聚合查询行装配成对外视图，供 Feed、帖子详情、公开主页和投票接口复用。
 *
 * <p>只依赖 Mapper，不依赖任何 Service，避免服务之间循环引用。</p>
 */
@Component
public class ViewAssembler
{
    private static final Logger LOG = LoggerFactory.getLogger(ViewAssembler.class);

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>()
    {
    };

    private final PostImageMapper postImageMapper;
    private final VoteOptionMapper voteOptionMapper;
    private final VoteImageMapper voteImageMapper;
    private final MediaFileMapper mediaFileMapper;
    private final PmUserProfileMapper profileMapper;
    private final CommunityQueryMapper queryMapper;
    private final ObjectMapper objectMapper;

    public ViewAssembler(
            PostImageMapper postImageMapper,
            VoteOptionMapper voteOptionMapper,
            VoteImageMapper voteImageMapper,
            MediaFileMapper mediaFileMapper,
            PmUserProfileMapper profileMapper,
            CommunityQueryMapper queryMapper,
            ObjectMapper objectMapper)
    {
        this.postImageMapper = postImageMapper;
        this.voteOptionMapper = voteOptionMapper;
        this.voteImageMapper = voteImageMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.profileMapper = profileMapper;
        this.queryMapper = queryMapper;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ 用户

    public UserSummary userSummary(Long userId)
    {
        if (userId == null)
        {
            return null;
        }
        var profile = profileMapper.selectById(userId);
        if (profile == null)
        {
            return new UserSummary(Long.toString(userId), "", "pets-me新用户", "");
        }
        return new UserSummary(
                Long.toString(userId),
                profile.getPublicUserNo(),
                profile.getNickname(),
                profile.getAvatarUrl() == null ? "" : profile.getAvatarUrl());
    }

    public UserSummary rowAuthor(PostRow row)
    {
        if (row.getUserId() == null)
        {
            return null;
        }
        return new UserSummary(
                Long.toString(row.getUserId()),
                row.getAuthorPublicNo(),
                row.getAuthorNickname() == null ? "pets-me新用户" : row.getAuthorNickname(),
                row.getAuthorAvatarUrl() == null ? "" : row.getAuthorAvatarUrl());
    }

    // ------------------------------------------------------------------ 帖子

    public PostView toPostView(PostRow row)
    {
        return new PostView(
                Long.toString(row.getId()),
                row.getCardType(),
                1,
                row.getContent() == null ? "" : row.getContent(),
                row.getCoverUrl() == null ? "" : row.getCoverUrl(),
                row.getImageWidth(),
                row.getImageHeight(),
                postImages(row.getId()),
                row.getCategoryL1Id() == null ? "" : row.getCategoryL1Id(),
                row.getPetId() == null ? "" : Long.toString(row.getPetId()),
                rowAuthor(row),
                row.getLikeCount() == null ? 0 : row.getLikeCount(),
                Boolean.TRUE.equals(row.getLiked()),
                readStringList(row.getTags()),
                linkedPet(row),
                TimeSupport.toOffsetDateTime(row.getPublishedAt() == null
                        ? row.getCreatedAt()
                        : row.getPublishedAt()),
                row.getReviewStatus(),
                row.getProvinceId(),
                row.getProvinceName());
    }

    public VotePostView toVotePostView(PostRow row)
    {
        return new VotePostView(
                Long.toString(row.getVoteId()),
                "vote",
                2,
                row.getCategoryL1Id() == null ? "" : row.getCategoryL1Id(),
                rowAuthor(row),
                TimeSupport.toOffsetDateTime(row.getPublishedAt() == null
                        ? row.getCreatedAt()
                        : row.getPublishedAt()),
                row.getReviewStatus(),
                toVoteView(row, null));
    }

    /**
     * 组装投票主体。
     *
     * @param row        聚合行
     * @param viewerId   当前访问者，用于个性化状态
     */
    public VoteView toVoteView(PostRow row, Long viewerId)
    {
        Long voteId = row.getVoteId();
        List<VoteOption> options = voteOptionMapper.selectList(new LambdaQueryWrapper<VoteOption>()
                .eq(VoteOption::getVoteId, voteId)
                .orderByAsc(VoteOption::getSortOrder)
                .orderByAsc(VoteOption::getId));
        Map<Long, MediaFile> media = loadMedia(options.stream()
                .map(VoteOption::getImageFileId)
                .filter(java.util.Objects::nonNull)
                .toList());
        List<VoteOptionView> optionViews = options.stream()
                .map(option -> new VoteOptionView(
                        Long.toString(option.getId()),
                        option.getText(),
                        toMediaView(option.getImageFileId(), media),
                        option.getVoteCount() == null ? 0 : option.getVoteCount()))
                .toList();

        List<PetImageView> images = voteImageMapper.selectList(new LambdaQueryWrapper<VoteImage>()
                        .eq(VoteImage::getVoteId, voteId)
                        .orderByAsc(VoteImage::getSortOrder)
                        .orderByAsc(VoteImage::getId))
                .stream()
                .map(image -> new PetImageView(
                        Long.toString(image.getId()),
                        Long.toString(image.getMediaFileId()),
                        image.getUrl(),
                        image.getWidth() == null ? 0 : image.getWidth(),
                        image.getHeight() == null ? 0 : image.getHeight(),
                        image.getSortOrder() == null ? 0 : image.getSortOrder()))
                .toList();

        Long selectedOptionId = row.getSelectedOptionId();
        return new VoteView(
                Long.toString(voteId),
                row.getQuestion() == null ? "" : row.getQuestion(),
                optionViews,
                queryMapper.countReasonEntries(voteId),
                images,
                rowAuthor(row),
                row.getCategoryL1Id() == null ? "" : row.getCategoryL1Id(),
                row.getPetId() == null ? "" : Long.toString(row.getPetId()),
                TimeSupport.toOffsetDateTime(row.getCreatedAt()),
                TimeSupport.toOffsetDateTime(row.getDeadlineAt()),
                selectedOptionId != null,
                selectedOptionId == null ? "" : Long.toString(selectedOptionId),
                row.getTotalVotes() == null ? 0 : row.getTotalVotes());
    }

    public List<PetImageView> postImages(Long postId)
    {
        return postImageMapper.selectList(new LambdaQueryWrapper<PostImage>()
                        .eq(PostImage::getPostId, postId)
                        .orderByAsc(PostImage::getSortOrder)
                        .orderByAsc(PostImage::getId))
                .stream()
                .map(image -> new PetImageView(
                        Long.toString(image.getId()),
                        image.getMediaFileId() == null ? "" : Long.toString(image.getMediaFileId()),
                        image.getImageUrl(),
                        image.getWidth() == null ? 0 : image.getWidth(),
                        image.getHeight() == null ? 0 : image.getHeight(),
                        image.getSortOrder() == null ? 0 : image.getSortOrder()))
                .toList();
    }

    public CategoryRef categoryRef(String categoryId, String categoryName, String l1Id, String l1Name)
    {
        if (categoryId == null || categoryId.isBlank())
        {
            return null;
        }
        return new CategoryRef(
                categoryId,
                categoryName == null ? "" : categoryName,
                new FirstLevelRef(
                        l1Id == null ? "" : l1Id,
                        l1Id == null ? "" : l1Id,
                        l1Name == null ? "" : l1Name));
    }

    /** 关联宠物摘要，私密或已删除宠物返回 null。 */
    public LinkedPet linkedPet(PostRow row)
    {
        if (row.getPetId() == null || row.getPetName() == null)
        {
            return null;
        }
        return new LinkedPet(
                Long.toString(row.getPetId()),
                row.getPetName(),
                row.getPetCategoryId(),
                categoryRef(row.getPetCategoryId(), row.getPetCategoryName(),
                        row.getPetCategoryL1Id(), row.getPetCategoryL1Name()),
                row.getPetAvatarUrl() == null ? "" : row.getPetAvatarUrl());
    }

    public PetImageView petImageView(Long id, Long fileId, String url, Integer width, Integer height, Integer sort)
    {
        return new PetImageView(
                id == null ? "" : Long.toString(id),
                fileId == null ? "" : Long.toString(fileId),
                url == null ? "" : url,
                width == null ? 0 : width,
                height == null ? 0 : height,
                sort == null ? 0 : sort);
    }

    public MediaView toMediaView(MediaFile file)
    {
        if (file == null)
        {
            return null;
        }
        return new MediaView(
                Long.toString(file.getId()),
                file.getUrl(),
                file.getWidth() == null ? 0 : file.getWidth(),
                file.getHeight() == null ? 0 : file.getHeight(),
                file.getMime(),
                file.getSize() == null ? 0 : file.getSize(),
                file.getStatus());
    }

    public List<String> readStringList(String json)
    {
        if (json == null || json.isBlank())
        {
            return List.of();
        }
        try
        {
            List<String> values = objectMapper.readValue(json, STRING_LIST);
            return values == null ? List.of() : values;
        }
        catch (Exception e)
        {
            LOG.warn("JSON 数组字段内容非法，已按空数组处理");
            return List.of();
        }
    }

    private MediaView toMediaView(Long fileId, Map<Long, MediaFile> media)
    {
        if (fileId == null)
        {
            return null;
        }
        return toMediaView(media.get(fileId));
    }

    private Map<Long, MediaFile> loadMedia(Collection<Long> fileIds)
    {
        Map<Long, MediaFile> result = new HashMap<>();
        if (fileIds == null || fileIds.isEmpty())
        {
            return result;
        }
        List<MediaFile> files = mediaFileMapper.selectBatchIds(new ArrayList<>(fileIds));
        for (MediaFile file : files)
        {
            result.put(file.getId(), file);
        }
        return result;
    }

}
