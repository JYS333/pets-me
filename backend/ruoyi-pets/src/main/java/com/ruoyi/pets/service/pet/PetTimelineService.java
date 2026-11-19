package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateTimelineEventCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PatchTimelineEventCommand;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetTimelineEvent;
import com.ruoyi.pets.domain.entity.PetTimelinePhoto;
import com.ruoyi.pets.domain.result.CommunityResponses.PetTimeline;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineEventPermissions;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineEventView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetTimelineEventMapper;
import com.ruoyi.pets.mapper.PetTimelinePhotoMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.service.support.ViewAssembler;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 宠物成长时间线：事件主表 + 照片子表，可见性受 pets.timeline_public 与节点 visibility 双层控制。
 *
 * <p>业务规则见共享开发方案 §1.3：</p>
 * <ul>
 *   <li>成员可新建节点，节点署名 creator，编辑不得覆盖原作者；</li>
 *   <li>成员只能编辑/删除/改可见性自己创建的节点；</li>
 *   <li>访客只能看到 timelinePublic=true 且节点 visibility=public 的节点。</li>
 * </ul>
 */
@Service
public class PetTimelineService
{
    private static final Set<String> VISIBILITIES = Set.of("public", "private");
    private static final int MAX_PHOTOS = 3;

    private final PetMapper petMapper;
    private final PetTimelineEventMapper eventMapper;
    private final PetTimelinePhotoMapper photoMapper;
    private final MediaFileMapper mediaFileMapper;
    private final PmUserProfileMapper profileMapper;
    private final CommunityMutationMapper mutationMapper;
    private final PetAccess petAccess;
    private final ViewAssembler assembler;

    public PetTimelineService(
            PetMapper petMapper,
            PetTimelineEventMapper eventMapper,
            PetTimelinePhotoMapper photoMapper,
            MediaFileMapper mediaFileMapper,
            PmUserProfileMapper profileMapper,
            CommunityMutationMapper mutationMapper,
            PetAccess petAccess,
            ViewAssembler assembler)
    {
        this.petMapper = petMapper;
        this.eventMapper = eventMapper;
        this.photoMapper = photoMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.profileMapper = profileMapper;
        this.mutationMapper = mutationMapper;
        this.petAccess = petAccess;
        this.assembler = assembler;
    }

    // ------------------------------------------------------------------ 查询

    public PetTimeline list(long petId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.role(pet, viewerId);
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());

        List<PetTimelineEvent> events = eventMapper.selectList(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getPetId, petId)
                .orderByDesc(PetTimelineEvent::getOccurredAt)
                .orderByDesc(PetTimelineEvent::getCreatedAt)
                .orderByDesc(PetTimelineEvent::getId));

        List<TimelineEventView> views = new ArrayList<>();
        for (PetTimelineEvent event : events)
        {
            boolean effectivePublic = timelinePublic && "public".equals(event.getVisibility());
            boolean visible = role != PetAccess.Role.VISITOR || effectivePublic;
            if (!visible)
            {
                continue;
            }
            views.add(toView(event, role, viewerId, timelinePublic));
        }
        return new PetTimeline(Long.toString(petId), role.wire(), timelinePublic, views);
    }

    public TimelineEventView node(long petId, long nodeId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.role(pet, viewerId);
        PetTimelineEvent event = requireEvent(petId, nodeId);
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        boolean effectivePublic = timelinePublic && "public".equals(event.getVisibility());
        if (role == PetAccess.Role.VISITOR && !effectivePublic)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "该记录不可见");
        }
        return toView(event, role, viewerId, timelinePublic);
    }

    // ------------------------------------------------------------------ 写入

    @Transactional
    public TimelineEventView create(long userId, long petId, CreateTimelineEventCommand command)
    {
        Pet pet = requirePetForUpdate(petId);
        PetAccess.Role role = petAccess.requireMemberOrAdmin(pet, userId);

        LocalDateTime occurredAt = parseDateTime(command.occurredAt(), "发生时间格式非法");
        String visibility = command.visibility() == null ? "public" : command.visibility();
        if (!VISIBILITIES.contains(visibility))
        {
            throw invalid("可见性只能是 public 或 private");
        }

        LocalDateTime now = LocalDateTime.now();
        PetTimelineEvent event = new PetTimelineEvent();
        event.setPetId(petId);
        event.setTitle(requireText(command.title(), "标题不能为空", 100));
        event.setBody(command.body() == null ? "" : command.body().trim());
        event.setOccurredAt(occurredAt);
        event.setVisibility(visibility);
        event.setOrigin("manual");
        event.setCreatedBy(userId);
        event.setUpdatedBy(userId);
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        eventMapper.insert(event);

        savePhotos(userId, event.getId(), command.photos());
        return toView(event, role, userId, Boolean.TRUE.equals(pet.getTimelinePublic()));
    }

    @Transactional
    public TimelineEventView patch(
            long userId,
            long petId,
            long nodeId,
            PatchTimelineEventCommand command)
    {
        Pet pet = requirePetForUpdate(petId);
        PetAccess.Role role = petAccess.role(pet, userId);
        PetTimelineEvent event = requireEvent(petId, nodeId);
        requireEventEdit(role, userId, event);

        if (command.title() != null)
        {
            event.setTitle(requireText(command.title(), "标题不能为空", 100));
        }
        if (command.body() != null)
        {
            event.setBody(command.body().trim());
        }
        if (command.occurredAt() != null)
        {
            event.setOccurredAt(parseDateTime(command.occurredAt(), "发生时间格式非法"));
        }
        if (command.visibility() != null)
        {
            if (!VISIBILITIES.contains(command.visibility()))
            {
                throw invalid("可见性只能是 public 或 private");
            }
            event.setVisibility(command.visibility());
        }
        event.setUpdatedBy(userId);
        event.setUpdatedAt(LocalDateTime.now());
        eventMapper.updateById(event);

        if (command.photos() != null)
        {
            photoMapper.delete(new LambdaQueryWrapper<PetTimelinePhoto>()
                    .eq(PetTimelinePhoto::getTimelineEventId, nodeId));
            savePhotos(userId, nodeId, command.photos());
        }
        return toView(event, role, userId, Boolean.TRUE.equals(pet.getTimelinePublic()));
    }

    @Transactional
    public TimelineEventView updateVisibility(long userId, long petId, long nodeId, String visibility)
    {
        Pet pet = requirePetForUpdate(petId);
        PetAccess.Role role = petAccess.role(pet, userId);
        PetTimelineEvent event = requireEvent(petId, nodeId);
        requireEventEdit(role, userId, event);
        if (!VISIBILITIES.contains(visibility))
        {
            throw invalid("可见性只能是 public 或 private");
        }
        // 只更新可见性字段，避免覆盖并用其他字段（§9.3）。
        event.setVisibility(visibility);
        event.setUpdatedBy(userId);
        event.setUpdatedAt(LocalDateTime.now());
        eventMapper.updateById(event);
        return toView(event, role, userId, Boolean.TRUE.equals(pet.getTimelinePublic()));
    }

    @Transactional
    public void delete(long userId, long petId, long nodeId)
    {
        Pet pet = requirePetForUpdate(petId);
        PetAccess.Role role = petAccess.role(pet, userId);
        PetTimelineEvent event = requireEvent(petId, nodeId);
        requireEventEdit(role, userId, event);
        photoMapper.delete(new LambdaQueryWrapper<PetTimelinePhoto>()
                .eq(PetTimelinePhoto::getTimelineEventId, nodeId));
        eventMapper.deleteById(nodeId);
    }

    @Transactional
    public void updateSettings(long userId, long petId, boolean timelinePublic)
    {
        Pet pet = requirePetForUpdate(petId);
        petAccess.requireAdmin(pet, userId);
        pet.setTimelinePublic(timelinePublic);
        pet.setUpdatedBy(userId);
        pet.setUpdatedAt(LocalDateTime.now());
        petMapper.updateById(pet);
    }

    // ------------------------------------------------------------------ 健康记录投影

    /**
     * 健康记录写入后同步一条时间线节点（origin=care）。
     *
     * <p>健康信息默认不加进公开时间线，节点可见性固定 private，由成员在时间线里决定是否公开。</p>
     */
    @Transactional
    public void syncCareEvent(
            long userId,
            Pet pet,
            Long careRecordId,
            String careType,
            String title,
            LocalDateTime occurredAt)
    {
        PetTimelineEvent event = eventMapper.selectOne(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getSourceCareRecordId, careRecordId)
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (event == null)
        {
            event = new PetTimelineEvent();
            event.setPetId(pet.getId());
            event.setTitle(title);
            event.setBody("");
            event.setOccurredAt(occurredAt);
            event.setVisibility("private");
            event.setOrigin("care");
            event.setCareType(careType);
            event.setSourceCareRecordId(careRecordId);
            event.setCreatedBy(userId);
            event.setUpdatedBy(userId);
            event.setCreatedAt(now);
            event.setUpdatedAt(now);
            eventMapper.insert(event);
            return;
        }
        event.setTitle(title);
        event.setOccurredAt(occurredAt);
        event.setUpdatedBy(userId);
        event.setUpdatedAt(now);
        eventMapper.updateById(event);
    }

    @Transactional
    public void deleteCareEvent(Long careRecordId)
    {
        if (careRecordId == null)
        {
            return;
        }
        PetTimelineEvent event = eventMapper.selectOne(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getSourceCareRecordId, careRecordId)
                .last("LIMIT 1"));
        if (event == null)
        {
            return;
        }
        photoMapper.delete(new LambdaQueryWrapper<PetTimelinePhoto>()
                .eq(PetTimelinePhoto::getTimelineEventId, event.getId()));
        eventMapper.deleteById(event.getId());
    }

    // ------------------------------------------------------------------ 内部

    private Pet requirePet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        return pet;
    }

    private Pet requirePetForUpdate(long petId)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        return pet;
    }

    private PetTimelineEvent requireEvent(long petId, long nodeId)
    {
        PetTimelineEvent event = eventMapper.selectById(nodeId);
        if (event == null || !event.getPetId().equals(petId))
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "时间线记录不存在");
        }
        return event;
    }

    private void requireEventEdit(PetAccess.Role role, long userId, PetTimelineEvent event)
    {
        if (role == PetAccess.Role.ADMIN)
        {
            return;
        }
        if (role == PetAccess.Role.MEMBER && event.getCreatedBy() != null
                && Objects.equals(event.getCreatedBy(), userId))
        {
            return;
        }
        throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只能修改自己创建的时间线记录");
    }

    private void savePhotos(long userId, long eventId, List<com.ruoyi.pets.domain.command.CommunityCommands.PostImageCommand> photos)
    {
        if (photos == null || photos.isEmpty())
        {
            return;
        }
        if (photos.size() > MAX_PHOTOS)
        {
            throw invalid("时间线最多 3 张照片");
        }
        int sort = 0;
        for (var photo : photos)
        {
            MediaFile file = requireOwnedMedia(userId, photo.fileId());
            PetTimelinePhoto row = new PetTimelinePhoto();
            row.setTimelineEventId(eventId);
            row.setMediaFileId(file.getId());
            row.setUrl(file.getUrl());
            row.setWidth(file.getWidth());
            row.setHeight(file.getHeight());
            row.setSortOrder(sort++);
            row.setCreatedBy(userId);
            row.setUpdatedBy(userId);
            photoMapper.insert(row);
            if (!"published".equals(file.getStatus()))
            {
                mutationMapper.publishMedia(file.getId());
            }
        }
    }

    private MediaFile requireOwnedMedia(long userId, String fileId)
    {
        Long id;
        try
        {
            id = Long.parseLong(fileId.trim());
        }
        catch (RuntimeException e)
        {
            throw invalid("图片 ID 格式非法");
        }
        MediaFile file = mediaFileMapper.selectById(id);
        if (file == null || file.getOwnerUserId() == null || file.getOwnerUserId() != userId)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片不存在或不属于当前用户");
        }
        return file;
    }

    private TimelineEventView toView(
            PetTimelineEvent event,
            PetAccess.Role role,
            Long viewerId,
            boolean timelinePublic)
    {
        List<PetTimelinePhoto> photoRows = photoMapper.selectList(new LambdaQueryWrapper<PetTimelinePhoto>()
                .eq(PetTimelinePhoto::getTimelineEventId, event.getId())
                .orderByAsc(PetTimelinePhoto::getSortOrder)
                .orderByAsc(PetTimelinePhoto::getId));
        List<String> photos = photoRows.stream().map(PetTimelinePhoto::getUrl).toList();
        // 编辑已有节点需要稳定 fileId，photos 只有 URL 无法回填
        List<com.ruoyi.pets.domain.result.CommunityResponses.TimelinePhotoRef> photoFiles =
                photoRows.stream()
                        .map(row -> new com.ruoyi.pets.domain.result.CommunityResponses.TimelinePhotoRef(
                                row.getMediaFileId() == null ? "" : Long.toString(row.getMediaFileId()),
                                row.getUrl() == null ? "" : row.getUrl(),
                                row.getWidth() == null ? 0 : row.getWidth(),
                                row.getHeight() == null ? 0 : row.getHeight()))
                        .toList();

        // 必须用 equals：createdBy 是 Long，id 超过 127 时 == 比较引用会恒为 false
        boolean own = viewerId != null && Objects.equals(event.getCreatedBy(), viewerId);
        boolean canEdit = role == PetAccess.Role.ADMIN || (role == PetAccess.Role.MEMBER && own);
        var createdByProfile = event.getCreatedBy() == null ? null : profileMapper.selectById(event.getCreatedBy());
        var updatedByProfile = event.getUpdatedBy() == null ? null : profileMapper.selectById(event.getUpdatedBy());

        return new TimelineEventView(
                Long.toString(event.getId()),
                Long.toString(event.getPetId()),
                event.getTitle(),
                event.getBody() == null ? "" : event.getBody(),
                photos,
                photoFiles,
                TimeSupport.toOffsetDateTime(event.getOccurredAt()),
                event.getVisibility(),
                timelinePublic && "public".equals(event.getVisibility()),
                TimeSupport.toOffsetDateTime(event.getCreatedAt()),
                TimeSupport.toOffsetDateTime(event.getUpdatedAt()),
                createdByProfile == null ? null : new com.ruoyi.pets.domain.result.CommunityResponses.UserSummary(
                        Long.toString(createdByProfile.getUserId()),
                        createdByProfile.getPublicUserNo(),
                        createdByProfile.getNickname(),
                        createdByProfile.getAvatarUrl() == null ? "" : createdByProfile.getAvatarUrl()),
                updatedByProfile == null ? null : new com.ruoyi.pets.domain.result.CommunityResponses.UserSummary(
                        Long.toString(updatedByProfile.getUserId()),
                        updatedByProfile.getPublicUserNo(),
                        updatedByProfile.getNickname(),
                        updatedByProfile.getAvatarUrl() == null ? "" : updatedByProfile.getAvatarUrl()),
                event.getOrigin(),
                event.getCareType() == null ? "" : event.getCareType(),
                event.getSourceCareRecordId() == null ? "" : Long.toString(event.getSourceCareRecordId()),
                new TimelineEventPermissions(canEdit, canEdit, canEdit));
    }

    private LocalDateTime parseDateTime(String value, String message)
    {
        if (value == null || value.isBlank())
        {
            throw invalid(message);
        }
        String trimmed = value.trim();
        try
        {
            return LocalDateTime.parse(trimmed, DateTimeFormatter.ISO_DATE_TIME);
        }
        catch (DateTimeParseException ignored)
        {
            // 允许只给日期，按当天 00:00 处理
        }
        try
        {
            return LocalDate.parse(trimmed).atStartOfDay();
        }
        catch (DateTimeParseException e)
        {
            throw invalid(message);
        }
    }

    private String requireText(String value, String message, int max)
    {
        if (value == null || value.isBlank())
        {
            throw invalid(message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > max)
        {
            throw invalid("文字长度超过上限");
        }
        return trimmed;
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }
}
