package com.ruoyi.pets.domain.result;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 管理端「内容」聚合视图：把运营需要看的图片、作者、关联宠物、投票选项拼成一份，
 * 避免前端为了一条帖子再发 5 个请求。
 *
 * <p>只读视图，不含任何隐私字段（疫苗细节、手机号等不在其中）。</p>
 */
public final class AdminContentResponses
{
    private AdminContentResponses()
    {
    }

    /** 图片（帖子图 / 宠物照片 / 时间线照片共用） */
    public record AdminImage(
            String fileId,
            String url,
            int width,
            int height,
            int sort)
    {
    }

    /** 用户引用：管理端只展示昵称与公开号 */
    public record AdminUserRef(
            String userId,
            String nickname,
            String publicUserNo,
            String avatarUrl)
    {
    }

    /** 关联宠物摘要 */
    public record AdminPetRef(
            String id,
            String name,
            String avatarUrl,
            String categoryName,
            String categoryL1Id)
    {
    }

    public record AdminVoteOption(
            String id,
            String text,
            String imageUrl,
            int voteCount,
            int sort)
    {
    }

    public record AdminVote(
            String id,
            String question,
            String status,
            int totalVotes,
            OffsetDateTime deadlineAt,
            OffsetDateTime closedAt,
            List<AdminVoteOption> options)
    {
    }

    /** 帖子/投票卡片（`posts` 一行） */
    public record AdminPost(
            String id,
            String cardType,
            String content,
            String coverUrl,
            String reviewStatus,
            String categoryL1Id,
            String provinceId,
            String provinceName,
            String petId,
            AdminUserRef author,
            int likeCount,
            List<AdminImage> images,
            List<AdminPetRef> pets,
            AdminVote vote,
            OffsetDateTime createdAt,
            OffsetDateTime publishedAt)
    {
    }

    /** 宠物列表行 */
    public record AdminPet(
            String id,
            String adminUserId,
            String adminNickname,
            String name,
            String categoryId,
            String categoryName,
            String categoryL1Id,
            String gender,
            Boolean neutered,
            Boolean neuteredVisible,
            Boolean wallPublic,
            String visibility,
            int likeCount,
            String mbtiTypeCode,
            String avatarUrl,
            int photoCount,
            Boolean timelinePublic,
            String status,
            OffsetDateTime createdAt)
    {
    }

    public record AdminPhotoWall(
            String layoutId,
            String mode,
            List<String> photoIds,
            String singlePhotoId,
            int gap)
    {
    }

    public record AdminCareRecord(
            String id,
            String type,
            String title,
            String productName,
            String happenedAt,
            String nextDueAt,
            OffsetDateTime createdAt)
    {
    }

    public record AdminTimelineEvent(
            String id,
            String title,
            String body,
            OffsetDateTime occurredAt,
            String visibility,
            String origin,
            String careType,
            List<AdminImage> photos,
            String createdByNickname,
            OffsetDateTime createdAt)
    {
    }

    public record AdminMember(
            String id,
            String userId,
            String nickname,
            String publicUserNo,
            int slotNo,
            OffsetDateTime joinedAt)
    {
    }

    /** 宠物详情：档案 + 相册 + 照片墙 + 健康记录 + 时间线 + 共养成员 */
    public record AdminPetDetail(
            AdminPet pet,
            List<AdminImage> photos,
            AdminPhotoWall wall,
            List<AdminCareRecord> careRecords,
            List<AdminTimelineEvent> timeline,
            List<AdminMember> members)
    {
    }

    /** 媒体文件行（带可直接打开的地址） */
    public record AdminMedia(
            String id,
            String ownerUserId,
            String ownerNickname,
            String url,
            String mime,
            long size,
            Integer width,
            Integer height,
            String status,
            String storageType,
            OffsetDateTime createdAt,
            OffsetDateTime expiresAt)
    {
    }
}
