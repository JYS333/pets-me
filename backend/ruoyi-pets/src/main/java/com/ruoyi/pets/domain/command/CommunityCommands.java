package com.ruoyi.pets.domain.command;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.ruoyi.pets.domain.PetCareTypes;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * 小程序接口请求体（契约 §5）。
 *
 * <p>只做单字段约束，跨字段规则（例如壁纸模式与照片数、照片封面一致）在 Service 校验。</p>
 */
public final class CommunityCommands
{
    private CommunityCommands()
    {
    }

    // ---------------------------------------------------------------- 用户

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UpdateProfileCommand(
            @Size(max = 20) String nickname,
            String avatarFileId,
            @Size(max = 60) String bio,
            @Min(0) @Max(2) Integer gender,
            Boolean isGenderVisible,
            String birthday)
    {
    }

    // ---------------------------------------------------------------- 媒体

    // 上传走 multipart，无请求体 DTO。

    // ---------------------------------------------------------------- 帖子与投票

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PostImageCommand(@NotBlank String fileId)
    {
    }

    /**
     * 发帖请求。
     *
     * <p>{@code petIds} 为多宠关联（最多 3 只，契约 §5.11）；{@code petId} 保留为单个关联的兼容字段，
     * 两者都传时以 {@code petIds} 为准。{@code petCategoryL1Ids} 与 {@code petIds} 一一对应，
     * 只用于校验与兜底分类，实际分类以宠物档案为准。</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreatePostCommand(
            @Size(max = 1000) String content,
            @NotNull @Size(min = 1, max = 9) List<@Valid PostImageCommand> images,
            @Size(max = 5) List<@Size(max = 16) String> tags,
            String categoryL1Id,
            String petId,
            @Size(max = 3) List<@Size(max = 32) String> petIds,
            @Size(max = 3) List<@Size(max = 64) String> petCategoryL1Ids)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateVoteOptionCommand(
            @NotBlank @Size(max = 30) String text,
            String imageFileId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateVoteCommand(
            @NotBlank @Size(max = 100) String question,
            @NotNull @Size(min = 2, max = 4) List<@Valid CreateVoteOptionCommand> options,
            @NotNull @Min(1) @Max(720) Integer durationHours,
            @Size(max = 3) List<@Valid PostImageCommand> images,
            String categoryL1Id,
            String petId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParticipateVoteCommand(
            @NotBlank String optionId,
            @Size(max = 200) String reason)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateReportCommand(
            @NotBlank String targetType,
            @NotBlank String targetId,
            @NotBlank @Size(max = 64) String reason,
            @Size(max = 500) String detail)
    {
    }

    // ---------------------------------------------------------------- 宠物

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WallCommand(
            @NotBlank @Size(max = 32) String layoutId,
            @NotBlank @Pattern(regexp = "multi|single") String mode,
            List<String> photoIds,
            String singlePhotoId,
            Integer gap)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreatePetCommand(
            @NotBlank @Size(max = 30) String name,
            @NotBlank String categoryId,
            @NotBlank String gender,
            String birthday,
            String homeDate,
            Boolean neutered,
            /** 是否公开绝育状态；null 或 false 写入 0 */
            Boolean isNeuteredVisible,
            /** 是否公开照片墙；null 或 true 写入 1 */
            Boolean wallPublic,
            @NotNull @Size(min = 1, max = 5) List<@Size(max = 12) String> personality,
            @Size(max = 120) String intro,
            @NotBlank String avatarFileId,
            @NotNull @Size(min = 1, max = 9) List<@Valid PostImageCommand> photos,
            @NotNull @Min(0) @Max(2) Integer sortOrder,
            @Valid WallCommand wall)
    {
    }

    /**
     * 部分更新：字段为 null 表示不修改，显式传空串表示清空；列表传空数组表示清空。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PatchPetCommand(
            String name,
            String categoryId,
            String gender,
            String birthday,
            String homeDate,
            Boolean neutered,
            /** 是否公开绝育状态；null 表示不修改 */
            Boolean isNeuteredVisible,
            /** 是否公开照片墙；null 表示不修改 */
            Boolean wallPublic,
            @Size(max = 5) List<@Size(max = 12) String> personality,
            String intro,
            String avatarFileId,
            @Size(max = 9) List<@Valid PostImageCommand> photos,
            @Min(0) @Max(2) Integer sortOrder,
            @Pattern(regexp = "public|private") String visibility,
            @Valid WallCommand wall)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BindMemberCommand(@NotBlank String userId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateCareRecordCommand(
            @NotBlank @Pattern(regexp = PetCareTypes.VALIDATION_REGEX) String type,
            @NotBlank @Size(max = 64) String title,
            @Size(max = 128) String productName,
            @NotBlank String happenedAt,
            String nextDueAt)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateTimelineEventCommand(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 1000) String body,
            @Size(max = 3) List<@Valid PostImageCommand> photos,
            @NotBlank String occurredAt,
            @Pattern(regexp = "public|private") String visibility,
            /** 错位时空关联源：必须是当前宠物下当前用户可编辑的手写记录，不传则创建普通手写记录（契约 §5.30.0）。 */
            String spacetimeSourceId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PatchTimelineEventCommand(
            @Size(max = 100) String title,
            @Size(max = 1000) String body,
            @Size(max = 3) List<@Valid PostImageCommand> photos,
            String occurredAt,
            @Pattern(regexp = "public|private") String visibility)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UpdateVisibilityCommand(
            @NotBlank @Pattern(regexp = "public|private") String visibility)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UpdateTimelineSettingsCommand(@NotNull Boolean timelinePublic)
    {
    }

    // ---------------------------------------------------------------- 形象与消息

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SaveAvatarCommand(
            @NotBlank String baseId,
            @NotBlank String coatColor,
            @NotBlank String patternId,
            String patternColor,
            @NotBlank String eyeColor,
            @NotBlank String pawColor,
            @NotBlank String tail)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReadMessagesCommand(@NotBlank String type)
    {
    }

    /** 日期解析辅助：空串与 null 都视为未提供。 */
    public static LocalDate parseDate(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        return LocalDate.parse(value.trim());
    }
}
