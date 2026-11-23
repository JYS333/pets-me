package com.ruoyi.web.controller.petadmin;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.FeedDismissal;
import com.ruoyi.pets.domain.entity.MediaCleanupTask;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Message;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetAvatarConfig;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.domain.entity.PetCareMember;
import com.ruoyi.pets.domain.entity.PetCareMemberLog;
import com.ruoyi.pets.domain.entity.PetCategory;
import com.ruoyi.pets.domain.entity.PetLike;
import com.ruoyi.pets.domain.entity.MbtiQuestion;
import com.ruoyi.pets.domain.entity.MbtiType;
import com.ruoyi.pets.domain.entity.PetMbtiResult;
import com.ruoyi.pets.domain.entity.PetPhoto;
import com.ruoyi.pets.domain.entity.PetPhotoWall;
import com.ruoyi.pets.domain.entity.PetRankingPeriod;
import com.ruoyi.pets.domain.entity.PetRankingSnapshot;
import com.ruoyi.pets.domain.entity.PetTimelineEvent;
import com.ruoyi.pets.domain.entity.PetTimelinePhoto;
import com.ruoyi.pets.domain.entity.PetWeeklyStats;
import com.ruoyi.pets.domain.entity.VoteImage;
import com.ruoyi.pets.domain.entity.PageAsset;
import com.ruoyi.pets.domain.entity.PmPolicy;
import com.ruoyi.pets.domain.entity.PmShareConfig;
import com.ruoyi.pets.domain.entity.PmUserSetting;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.entity.PmUserStatusLog;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.PostLike;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteBallot;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.FeedDismissalMapper;
import com.ruoyi.pets.mapper.MediaCleanupTaskMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.MessageMapper;
import com.ruoyi.pets.mapper.PetAvatarConfigMapper;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetCareMemberLogMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetCategoryMapper;
import com.ruoyi.pets.mapper.PetLikeMapper;
import com.ruoyi.pets.mapper.MbtiQuestionMapper;
import com.ruoyi.pets.mapper.MbtiTypeMapper;
import com.ruoyi.pets.mapper.PetMbtiResultMapper;
import com.ruoyi.pets.mapper.PetPhotoMapper;
import com.ruoyi.pets.mapper.PetPhotoWallMapper;
import com.ruoyi.pets.mapper.PetRankingPeriodMapper;
import com.ruoyi.pets.mapper.PetRankingSnapshotMapper;
import com.ruoyi.pets.mapper.PetTimelineEventMapper;
import com.ruoyi.pets.mapper.PetTimelinePhotoMapper;
import com.ruoyi.pets.mapper.PetWeeklyStatsMapper;
import com.ruoyi.pets.mapper.VoteImageMapper;
import com.ruoyi.pets.mapper.PageAssetMapper;
import com.ruoyi.pets.mapper.PmPolicyMapper;
import com.ruoyi.pets.mapper.PmShareConfigMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.mapper.PmUserSettingMapper;
import com.ruoyi.pets.mapper.PmUserStatusLogMapper;
import com.ruoyi.pets.mapper.PostImageMapper;
import com.ruoyi.pets.mapper.PostLikeMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.mapper.VoteBallotMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pet-admin/{resource}")
public class PetCommunityAdminController extends BaseController
{
    private final ObjectMapper objectMapper;
    private final List<Resource> resources;

    public PetCommunityAdminController(
            ObjectMapper objectMapper,
            PmUserProfileMapper profileMapper,
            PetMapper petMapper,
            PetCareRecordMapper careMapper,
            PetTimelineEventMapper timelineMapper,
            PetTimelinePhotoMapper timelinePhotoMapper,
            PetCareMemberMapper memberMapper,
            PetCareMemberLogMapper memberLogMapper,
            PetCategoryMapper categoryMapper,
            PetPhotoMapper photoMapper,
            PetPhotoWallMapper wallMapper,
            PetMbtiResultMapper mbtiResultMapper,
            MbtiQuestionMapper mbtiQuestionMapper,
            MbtiTypeMapper mbtiTypeMapper,
            PetLikeMapper petLikeMapper,
            PetWeeklyStatsMapper weeklyStatsMapper,
            PetRankingPeriodMapper rankingPeriodMapper,
            PetRankingSnapshotMapper rankingSnapshotMapper,
            VoteImageMapper voteImageMapper,
            MediaFileMapper mediaMapper,
            MediaCleanupTaskMapper cleanupMapper,
            PostMapper postMapper,
            PostImageMapper postImageMapper,
            PostLikeMapper postLikeMapper,
            FeedDismissalMapper dismissalMapper,
            VoteMapper voteMapper,
            VoteOptionMapper voteOptionMapper,
            VoteBallotMapper voteBallotMapper,
            MessageMapper messageMapper,
            AuditTaskMapper auditTaskMapper,
            ReportMapper reportMapper,
            PetAvatarConfigMapper avatarMapper,
            PmShareConfigMapper shareConfigMapper,
            PmUserStatusLogMapper userStatusLogMapper,
            PageAssetMapper pageAssetMapper,
            PmPolicyMapper policyMapper,
            PmUserSettingMapper userSettingMapper)
    {
        this.objectMapper = objectMapper;
        this.resources = Arrays.asList(
                new Resource("profiles", PmUserProfile.class, profileMapper, true),
                new Resource("share-configs", PmShareConfig.class, shareConfigMapper, true),
                new Resource("user-status-logs", PmUserStatusLog.class, userStatusLogMapper, true),
                new Resource("page-assets", PageAsset.class, pageAssetMapper, true),
                new Resource("policies", PmPolicy.class, policyMapper, true),
                // 用户设置只是便于排障查看，真值由小程序 PATCH /users/me/settings 维护
                new Resource("user-settings", PmUserSetting.class, userSettingMapper, false),
                new Resource("pets", Pet.class, petMapper, true),
                new Resource("categories", PetCategory.class, categoryMapper, true),
                new Resource("care-records", PetCareRecord.class, careMapper, true),
                new Resource("timeline", PetTimelineEvent.class, timelineMapper, true),
                new Resource("timeline-photos", PetTimelinePhoto.class, timelinePhotoMapper, true),
                new Resource("care-members", PetCareMember.class, memberMapper, true),
                new Resource("care-member-logs", PetCareMemberLog.class, memberLogMapper, true),
                new Resource("pet-photos", PetPhoto.class, photoMapper, true),
                new Resource("photo-walls", PetPhotoWall.class, wallMapper, false),
                new Resource("pet-likes", PetLike.class, petLikeMapper, false),
                new Resource("pet-weekly-stats", PetWeeklyStats.class, weeklyStatsMapper, false),
                new Resource("ranking-periods", PetRankingPeriod.class, rankingPeriodMapper, true),
                new Resource("ranking-snapshots", PetRankingSnapshot.class, rankingSnapshotMapper, true),
                new Resource("mbti-questions", MbtiQuestion.class, mbtiQuestionMapper, true),
                new Resource("mbti-types", MbtiType.class, mbtiTypeMapper, true),
                new Resource("mbti-results", PetMbtiResult.class, mbtiResultMapper, true),
                new Resource("media", MediaFile.class, mediaMapper, true),
                new Resource("media-cleanup", MediaCleanupTask.class, cleanupMapper, true),
                new Resource("posts", Post.class, postMapper, true),
                new Resource("post-images", PostImage.class, postImageMapper, true),
                new Resource("post-likes", PostLike.class, postLikeMapper, false),
                new Resource("feed-dismissals", FeedDismissal.class, dismissalMapper, false),
                new Resource("votes", Vote.class, voteMapper, true),
                new Resource("vote-options", VoteOption.class, voteOptionMapper, true),
                new Resource("vote-ballots", VoteBallot.class, voteBallotMapper, true),
                new Resource("vote-images", VoteImage.class, voteImageMapper, true),
                new Resource("messages", Message.class, messageMapper, true),
                new Resource("audit-tasks", AuditTask.class, auditTaskMapper, true),
                new Resource("reports", Report.class, reportMapper, true),
                new Resource("avatar-configs", PetAvatarConfig.class, avatarMapper, false));
    }

    @PreAuthorize("@ss.hasPermi('pets:data:list') or @ss.hasPermi('pets:' + #resource + ':list')")
    @GetMapping("/list")
    public TableDataInfo list(@PathVariable String resource)
    {
        startPage();
        return getDataTable(requireResource(resource).mapper.selectList(null));
    }

    @PreAuthorize("@ss.hasPermi('pets:data:list') or @ss.hasPermi('pets:' + #resource + ':query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable String resource, @PathVariable Serializable id)
    {
        return success(requireResource(resource).selectById(id));
    }

    @PreAuthorize("@ss.hasPermi('pets:data:add') or @ss.hasPermi('pets:' + #resource + ':add')")
    @Log(title = "宠物社区数据", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(
            @PathVariable String resource,
            @RequestBody Object body)
    {
        Resource target = requireCrudResource(resource);
        return toAjax(target.mapper.insert(convert(target.entityType, body)));
    }

    @PreAuthorize("@ss.hasPermi('pets:data:edit') or @ss.hasPermi('pets:' + #resource + ':edit')")
    @Log(title = "宠物社区数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(
            @PathVariable String resource,
            @RequestBody Object body)
    {
        Resource target = requireCrudResource(resource);
        return toAjax(target.mapper.updateById(convert(target.entityType, body)));
    }

    @PreAuthorize("@ss.hasPermi('pets:data:remove') or @ss.hasPermi('pets:' + #resource + ':remove')")
    @Log(title = "宠物社区数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(
            @PathVariable String resource,
            @PathVariable Serializable[] ids)
    {
        Resource target = requireCrudResource(resource);
        int rows = 0;
        for (Serializable id : ids)
        {
            rows += target.mapper.deleteById(id);
        }
        return toAjax(rows);
    }

    private Resource requireResource(String name)
    {
        return resources.stream()
                .filter(resource -> resource.name.equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("管理资源不存在"));
    }

    private Resource requireCrudResource(String name)
    {
        Resource resource = requireResource(name);
        if (!resource.primaryKey)
        {
            throw new IllegalArgumentException("联合主键资源仅允许查询");
        }
        return resource;
    }

    private Object convert(Class<?> type, Object body)
    {
        return objectMapper.convertValue(body, type);
    }

    private static final class Resource
    {
        private final String name;
        private final Class<?> entityType;
        private final BaseMapper<Object> mapper;
        private final boolean primaryKey;

        @SuppressWarnings("unchecked")
        Resource(String name, Class<?> entityType, BaseMapper<?> mapper, boolean primaryKey)
        {
            this.name = name;
            this.entityType = entityType;
            this.mapper = (BaseMapper<Object>) mapper;
            this.primaryKey = primaryKey;
        }

        Object selectById(Serializable id)
        {
            return primaryKey ? mapper.selectById(id) : null;
        }
    }
}
