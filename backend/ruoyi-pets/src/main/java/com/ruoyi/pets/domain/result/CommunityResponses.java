package com.ruoyi.pets.domain.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruoyi.pets.domain.mbti.MbtiModels;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 小程序接口响应模型（契约 §4）。
 *
 * <p>字段命名保持 camelCase，时间字段统一用 {@link OffsetDateTime} 输出 ISO 8601。</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CommunityResponses
{
    private CommunityResponses()
    {
    }

    public record PageResult<T>(List<T> list, int page, int pageSize, long total, boolean hasMore)
    {
        public static <T> PageResult<T> of(List<T> list, int page, int pageSize, long total)
        {
            boolean hasMore = (long) page * pageSize < total;
            return new PageResult<>(list, page, pageSize, total, hasMore);
        }
    }

    public record UserSummary(String id, String publicUserNo, String nickname, String avatarUrl)
    {
    }

    public record UserStats(
            long postCount,
            long likeCount,
            long createdVoteCount,
            long participatedVoteCount,
            long petLikeCount,
            long followerCount,
            long followingCount)
    {
    }

    /**
     * 当前用户全量资料（{@code GET /users/me} 与注册接口共用）。
     *
     * <p>{@code registrationStatus=unregistered} 表示尚未完成手机号注册；{@code accountStatus}
     * 与 {@code phoneBound/phoneMasked} 来自认证域，由 {@code UserAccountPort} 提供。</p>
     */
    public record UserProfile(
            String id,
            String publicUserNo,
            String nickname,
            String avatarUrl,
            String bio,
            int gender,
            boolean isGenderVisible,
            String birthday,
            String city,
            boolean phoneBound,
            String phoneMasked,
            String registrationStatus,
            String accountStatus,
            String createdAt,
            String updatedAt,
            UserStats stats)
    {
    }

    public record UserSearchItem(
            String userId,
            String publicUserNo,
            String nickname,
            String avatarUrl,
            String bio,
            boolean isSelf,
            String bindingStatus)
    {
    }

    public record PublicProfile(
            String id,
            String publicUserNo,
            String nickname,
            String avatarUrl,
            String bio,
            int gender,
            boolean isGenderVisible,
            String birthday,
            UserStats stats,
            List<PetSummary> pets,
            List<PostView> posts,
            List<VotePostView> votes,
            boolean isFollowing)
    {
    }

    public record MediaView(
            String fileId,
            String url,
            int width,
            int height,
            String mime,
            long size,
            String status)
    {
    }

    public record PetImageView(String id, String fileId, String url, int width, int height, int sort)
    {
    }

    public record PetWallView(
            String layoutId,
            String mode,
            List<String> photoIds,
            String singlePhotoId,
            int gap)
    {
    }

    public record CategorySecondLevel(
            String id,
            String parentId,
            int level,
            String code,
            String name,
            List<String> aliases,
            boolean enabled,
            int sortOrder)
    {
    }

    public record CategoryFirstLevel(
            String id,
            String code,
            String name,
            List<String> aliases,
            boolean enabled,
            int sortOrder,
            List<CategorySecondLevel> children)
    {
    }

    public record CategoryRef(String id, String name, FirstLevelRef firstLevel)
    {
    }

    public record FirstLevelRef(String id, String code, String name)
    {
    }

    public record CoCarePermissions(
            boolean canBindMember,
            boolean canRemoveMember,
            boolean canLeave,
            boolean canEditPet,
            boolean canDeletePet,
            boolean canEditPhotoWall,
            boolean canCreateTimelineEvent,
            boolean canSetTimelinePublic)
    {
        public static CoCarePermissions visitor()
        {
            return new CoCarePermissions(false, false, false, false, false, false, false, false);
        }

        public static CoCarePermissions admin()
        {
            return new CoCarePermissions(true, true, false, true, true, true, true, true);
        }

        public static CoCarePermissions member()
        {
            return new CoCarePermissions(false, false, true, false, false, false, true, false);
        }
    }

    public record PetMbtiSummary(String bitKey, String typeCode, String typeName, OffsetDateTime testedAt)
    {
    }

    public record PetSummary(
            String id,
            String adminUserId,
            UserSummary owner,
            String viewerRole,
            int memberCount,
            int memberLimit,
            String name,
            String categoryId,
            CategoryRef category,
            String gender,
            String birthday,
            String homeDate,
            Boolean neutered,
            boolean isNeuteredVisible,
            List<String> personality,
            String intro,
            PetMbtiSummary mbti,
            String avatarUrl,
            List<PetImageView> photos,
            int sortOrder,
            boolean wallPublic,
            boolean timelinePublic,
            CoCarePermissions permissions)
    {
    }

    public record PetDetail(PetSummary pet, PetWallView wall)
    {
    }

    public record LinkedPet(String id, String name, String categoryId, CategoryRef category, String avatarUrl)
    {
    }

    public record PostView(
            String id,
            String cardType,
            Integer span,
            String content,
            String coverUrl,
            Integer imageWidth,
            Integer imageHeight,
            List<PetImageView> images,
            String categoryL1Id,
            String petId,
            List<String> petIds,
            UserSummary author,
            int likeCount,
            boolean isLiked,
            List<String> tags,
            LinkedPet linkedPet,
            List<LinkedPet> linkedPets,
            OffsetDateTime createdAt,
            String reviewStatus,
            String reviewRejectionReason,
            OffsetDateTime reviewedAt,
            Long provinceId,
            String provinceName)
    {
    }

    public record VoteOptionView(String id, String text, MediaView image, int voteCount)
    {
    }

    public record VoteView(
            String id,
            String question,
            List<VoteOptionView> options,
            long reasonCount,
            List<PetImageView> images,
            UserSummary author,
            String categoryL1Id,
            String petId,
            OffsetDateTime createdAt,
            OffsetDateTime endsAt,
            boolean hasVoted,
            String selectedOptionId,
            int totalVotes)
    {
    }

    public record VotePostView(
            String id,
            String cardType,
            Integer span,
            String categoryL1Id,
            UserSummary author,
            OffsetDateTime createdAt,
            String reviewStatus,
            String reviewRejectionReason,
            OffsetDateTime reviewedAt,
            VoteView vote)
    {
    }

    public record VoteReasonView(
            String id,
            String voteId,
            String optionId,
            String optionText,
            String reason,
            UserSummary user,
            OffsetDateTime createdAt)
    {
    }

    public record CareRecordView(
            String id,
            String petId,
            String type,
            String title,
            String productName,
            String happenedAt,
            String nextDueAt)
    {
    }

    public record TimelineEventPermissions(boolean canEdit, boolean canDelete, boolean canUpdateVisibility)
    {
    }

    /**
     * 时间线节点照片的稳定引用：编辑已有节点时用它回填 `fileId`，
     * `photos` 只给展示用的 URL。两者同序同数量。
     */
    public record TimelinePhotoRef(
            String fileId,
            String url,
            int width,
            int height)
    {
    }

    public record TimelineEventView(
            String id,
            String petId,
            String title,
            String body,
            List<String> photos,
            List<TimelinePhotoRef> photoFiles,
            OffsetDateTime occurredAt,
            String visibility,
            boolean effectivePublic,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            UserSummary createdBy,
            UserSummary updatedBy,
            String origin,
            String careType,
            String sourceId,
            /** 错位时空组 ID：当前查看者可见的同组记录达到 2 条时才有值，否则为 null。 */
            String spacetimeGroupId,
            /** 当前查看者可见的同组有效记录数；未分组或不足 2 条时固定为 0。 */
            int spacetimeVisibleCount,
            TimelineEventPermissions permissions)
    {
    }

    public record PetTimeline(
            String petId,
            String viewerRole,
            boolean timelinePublic,
            List<TimelineEventView> events)
    {
    }

    /**
     * 错位时空整组：同一宠物下共享同一 `spacetimeGroupId` 的手写记录，
     * 只包含当前查看者可见的部分，按发生时间倒序（契约 §5.30.6）。
     */
    public record TimelineSpacetimeGroup(
            String id,
            String petId,
            List<TimelineEventView> events)
    {
    }

    public record RankingItem(
            int rank,
            String petId,
            String ownerId,
            String name,
            String categoryId,
            String categoryName,
            String categoryL1Id,
            String photoUrl,
            int likeCount)
    {
    }

    public record RankingView(
            String periodType,
            String categoryL1Id,
            String periodStart,
            String periodEnd,
            String publishedAt,
            List<RankingItem> items)
    {
    }

    public record PetPopularity(
            String petId,
            int likeCount,
            boolean isLiked,
            int weeklyLikeCount,
            String weekStart,
            String weekEnd,
            Integer weeklyRank,
            OffsetDateTime updatedAt)
    {
    }

    public record MessageView(
            String id,
            String type,
            String title,
            String body,
            OffsetDateTime createdAt,
            boolean isRead,
            String targetType,
            String targetId)
    {
    }

    public record CoCareMemberView(
            String membershipId,
            String userId,
            String nickname,
            String avatarUrl,
            OffsetDateTime joinedAt,
            String boundById)
    {
    }

    public record CoCareView(
            String petId,
            String viewerRole,
            UserSummary admin,
            List<CoCareMemberView> members,
            int memberCount,
            int memberLimit,
            int availableSlots,
            boolean timelinePublic,
            CoCarePermissions permissions)
    {
    }

    public record FollowState(boolean following, long followerCount)
    {
    }

    public record BindMemberResult(
            String membershipId,
            String petId,
            String userId,
            String role,
            OffsetDateTime joinedAt,
            boolean created,
            int memberCount,
            int memberLimit,
            int availableSlots)
    {
    }

    public record LikeState(boolean isLiked, int likeCount, int weeklyLikeCount)
    {
    }

    public record Success(boolean success)
    {
    }

    public record DeleteResult(String id)
    {
    }

    public record ReportResult(String id, String status, OffsetDateTime createdAt)
    {
    }

    public record Reminder(String nextCareDate, String status, String label)
    {
    }

    public record ManifestAsset(String id, String name, String categoryId, String value)
    {
    }

    public record ManifestBase(String id, String name, String categoryL1Id, String previewUrl, String imageUrl)
    {
    }

    public record ManifestAnimation(int frameCount, int frameDurationMs)
    {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Manifest(
            String version,
            List<ManifestBase> bases,
            List<ManifestAsset> coatColors,
            List<ManifestAsset> patterns,
            List<ManifestAsset> eyeColors,
            List<ManifestAsset> pawColors,
            List<ManifestAsset> tails,
            ManifestAnimation animation)
    {
    }

    public record AvatarConfig(
            String baseId,
            String coatColor,
            String patternId,
            String patternColor,
            String eyeColor,
            String pawColor,
            String tail)
    {
    }

    public record AvatarResult(
            String taskId,
            String renderStatus,
            String staticImageUrl,
            List<String> frameUrls,
            AvatarConfig config)
    {
    }

    public record Session(boolean valid, boolean phoneBound, OffsetDateTime expiresAt)
    {
    }

    /** 供 service 内部使用：把 LocalDateTime 转为对外时间。 */
    public static OffsetDateTime at(LocalDateTime value, java.time.ZoneId zone)
    {
        return value == null ? null : value.atZone(zone).toOffsetDateTime();
    }

    /** 供 service 内部使用：日期输出为 yyyy-MM-dd，空值输出空串。 */
    public static String date(LocalDate value)
    {
        return value == null ? "" : value.toString();
    }
}
