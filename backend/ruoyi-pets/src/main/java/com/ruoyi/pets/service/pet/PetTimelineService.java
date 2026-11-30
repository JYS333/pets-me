package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineSpacetimeGroup;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
 *
 * <p>错位时空（共享契约 §5.30.0/§5.30.2/§5.30.4/§5.30.6）：同一宠物下的手写记录用
 * {@code spacetime_group_id} 扁平分组，每条记录最多属于一个组；新增节点可传
 * {@code spacetimeSourceId} 在同一事务内建组或入组；组内实际有效记录不足 2 条时自动解散；
 * 主时间线与整组读取统一按 {@code occurred_at DESC, id DESC} 排序，创建时间不参与排序。</p>
 */
@Service
public class PetTimelineService
{
    private static final Set<String> VISIBILITIES = Set.of("public", "private");
    private static final int MAX_PHOTOS = 3;
    /** 错位时空组的最小有效记录数，低于该值时组不成立。 */
    private static final int SPACETIME_MIN_SIZE = 2;
    private static final String ORIGIN_MANUAL = "manual";
    private static final String ORIGIN_CARE = "care";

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

        // 排序口径：occurred_at DESC, id DESC；created_at 不参与排序（契约 §5.30.0）
        List<PetTimelineEvent> events = eventMapper.selectList(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getPetId, petId)
                .orderByDesc(PetTimelineEvent::getOccurredAt)
                .orderByDesc(PetTimelineEvent::getId));

        // 先按当前查看者过滤一遍，再统计各错位时空组可见的记录数，避免逐条回查
        List<PetTimelineEvent> visibleEvents = new ArrayList<>(events.size());
        Map<String, Integer> groupCounts = new HashMap<>();
        for (PetTimelineEvent event : events)
        {
            if (!visibleTo(role, timelinePublic, event))
            {
                continue;
            }
            visibleEvents.add(event);
            if (event.getSpacetimeGroupId() != null)
            {
                groupCounts.merge(event.getSpacetimeGroupId(), 1, Integer::sum);
            }
        }

        List<TimelineEventView> views = new ArrayList<>(visibleEvents.size());
        for (PetTimelineEvent event : visibleEvents)
        {
            views.add(toView(event, role, viewerId, timelinePublic, groupCounts));
        }
        return new PetTimeline(Long.toString(petId), role.wire(), timelinePublic, views);
    }

    public TimelineEventView node(long petId, long nodeId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.role(pet, viewerId);
        PetTimelineEvent event = requireEvent(petId, nodeId);
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        if (!visibleTo(role, timelinePublic, event))
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "该记录不可见");
        }
        return toView(event, role, viewerId, timelinePublic,
                groupVisibleCounts(petId, event.getSpacetimeGroupId(), role, timelinePublic));
    }

    /**
     * 错位时空整组读取（契约 §5.30.6）。
     *
     * <p>权限与隐私过滤与主时间线一致：组内可见记录不足 2 条、或组不属于路径宠物时，
     * 统一返回 TIMELINE_SPACETIME_GROUP_NOT_FOUND，不暴露组是否存在。</p>
     */
    public TimelineSpacetimeGroup spacetimeGroup(long petId, String groupId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.role(pet, viewerId);
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        String normalized = groupId == null ? "" : groupId.trim();
        if (normalized.isEmpty())
        {
            throw spacetimeGroupNotFound();
        }

        List<PetTimelineEvent> members = groupEvents(petId, normalized);
        List<PetTimelineEvent> visibleMembers = new ArrayList<>(members.size());
        for (PetTimelineEvent member : members)
        {
            if (visibleTo(role, timelinePublic, member))
            {
                visibleMembers.add(member);
            }
        }
        if (visibleMembers.size() < SPACETIME_MIN_SIZE)
        {
            throw spacetimeGroupNotFound();
        }

        Map<String, Integer> groupCounts = Map.of(normalized, visibleMembers.size());
        List<TimelineEventView> views = new ArrayList<>(visibleMembers.size());
        for (PetTimelineEvent member : visibleMembers)
        {
            views.add(toView(member, role, viewerId, timelinePublic, groupCounts));
        }
        return new TimelineSpacetimeGroup(normalized, Long.toString(petId), views);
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
        // 关联源校验、建组或入组与新节点落库必须同一事务（契约 §5.30.0）
        String spacetimeGroupId = resolveSpacetimeGroup(role, userId, petId, command.spacetimeSourceId(), now);

        PetTimelineEvent event = new PetTimelineEvent();
        event.setPetId(petId);
        event.setTitle(requireText(command.title(), "标题不能为空", 100));
        event.setBody(command.body() == null ? "" : command.body().trim());
        event.setOccurredAt(occurredAt);
        event.setVisibility(visibility);
        event.setOrigin(ORIGIN_MANUAL);
        event.setSpacetimeGroupId(spacetimeGroupId);
        event.setCreatedBy(userId);
        event.setUpdatedBy(userId);
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        eventMapper.insert(event);

        savePhotos(userId, event.getId(), command.photos());
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        return toView(event, role, userId, timelinePublic,
                groupVisibleCounts(petId, spacetimeGroupId, role, timelinePublic));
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
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        return toView(event, role, userId, timelinePublic,
                groupVisibleCounts(petId, event.getSpacetimeGroupId(), role, timelinePublic));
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
        // 单条可见性变化只影响当前查看者，不触发错位时空自动解散（契约 §5.30.4）
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        return toView(event, role, userId, timelinePublic,
                groupVisibleCounts(petId, event.getSpacetimeGroupId(), role, timelinePublic));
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
        // 删除组内手写记录后必须同一事务维护分组关联（契约 §5.30.4）
        dissolveSpacetimeGroup(userId, petId, event.getSpacetimeGroupId(), nodeId);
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
            event.setOrigin(ORIGIN_CARE);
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
        if (canEditEvent(role, userId, event))
        {
            return;
        }
        throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只能修改自己创建的时间线记录");
    }

    /** 主管理员可编辑全部节点，成员只能编辑自己创建的节点。 */
    private boolean canEditEvent(PetAccess.Role role, long userId, PetTimelineEvent event)
    {
        if (role == PetAccess.Role.ADMIN)
        {
            return true;
        }
        return role == PetAccess.Role.MEMBER && event.getCreatedBy() != null
                && Objects.equals(event.getCreatedBy(), userId);
    }

    // ------------------------------------------------------------------ 错位时空

    /**
     * 解析错位时空关联源（契约 §5.30.0）。
     *
     * <p>来源必须是路径宠物下、当前用户有权编辑的手写记录；来源未分组时新建组并回填来源记录，
     * 已分组时新节点直接加入原组。返回 null 表示创建普通手写记录。</p>
     */
    private String resolveSpacetimeGroup(
            PetAccess.Role role,
            long userId,
            long petId,
            String sourceId,
            LocalDateTime now)
    {
        if (sourceId == null || sourceId.isBlank())
        {
            return null;
        }
        long sourceEventId;
        try
        {
            sourceEventId = Long.parseLong(sourceId.trim());
        }
        catch (RuntimeException e)
        {
            throw spacetimeSourceInvalid();
        }
        PetTimelineEvent source = eventMapper.selectById(sourceEventId);
        if (source == null || !source.getPetId().equals(petId) || !ORIGIN_MANUAL.equals(source.getOrigin())
                || !canEditEvent(role, userId, source))
        {
            throw spacetimeSourceInvalid();
        }
        if (source.getSpacetimeGroupId() != null && !source.getSpacetimeGroupId().isBlank())
        {
            return source.getSpacetimeGroupId();
        }
        String groupId = UUID.randomUUID().toString();
        source.setSpacetimeGroupId(groupId);
        source.setUpdatedBy(userId);
        source.setUpdatedAt(now);
        eventMapper.updateById(source);
        return groupId;
    }

    /**
     * 删除组内手写记录后维护分组（契约 §5.30.4）：
     * 剩余至少 2 条保留原组；仅剩 1 条时清空其分组并解散；无剩余则组随之消失。
     */
    private void dissolveSpacetimeGroup(long userId, long petId, String groupId, long deletedEventId)
    {
        if (groupId == null || groupId.isBlank())
        {
            return;
        }
        List<PetTimelineEvent> remaining = groupEvents(petId, groupId).stream()
                .filter(member -> !member.getId().equals(deletedEventId))
                .toList();
        if (remaining.size() >= SPACETIME_MIN_SIZE)
        {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (PetTimelineEvent member : remaining)
        {
            // updateById 默认忽略 null 字段，清空分组必须显式 set
            eventMapper.update(null, new LambdaUpdateWrapper<PetTimelineEvent>()
                    .set(PetTimelineEvent::getSpacetimeGroupId, null)
                    .set(PetTimelineEvent::getUpdatedBy, userId)
                    .set(PetTimelineEvent::getUpdatedAt, now)
                    .eq(PetTimelineEvent::getId, member.getId()));
        }
    }

    /** 组内有效手写记录，按发生时间倒序、ID 倒序；组 ID 为空时返回空列表。 */
    private List<PetTimelineEvent> groupEvents(long petId, String groupId)
    {
        if (groupId == null || groupId.isBlank())
        {
            return List.of();
        }
        return eventMapper.selectList(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getPetId, petId)
                .eq(PetTimelineEvent::getSpacetimeGroupId, groupId)
                .eq(PetTimelineEvent::getOrigin, ORIGIN_MANUAL)
                .orderByDesc(PetTimelineEvent::getOccurredAt)
                .orderByDesc(PetTimelineEvent::getId));
    }

    /** 当前查看者可见的同组记录数；未分组时返回空 map。 */
    private Map<String, Integer> groupVisibleCounts(
            long petId,
            String groupId,
            PetAccess.Role role,
            boolean timelinePublic)
    {
        Map<String, Integer> counts = new HashMap<>();
        if (groupId == null || groupId.isBlank())
        {
            return counts;
        }
        int visible = 0;
        for (PetTimelineEvent member : groupEvents(petId, groupId))
        {
            if (visibleTo(role, timelinePublic, member))
            {
                visible++;
            }
        }
        counts.put(groupId, visible);
        return counts;
    }

    /** 单条记录对当前查看者是否可见：访客还必须满足时间线总开关开启且单条公开。 */
    private boolean visibleTo(PetAccess.Role role, boolean timelinePublic, PetTimelineEvent event)
    {
        return role != PetAccess.Role.VISITOR
                || (timelinePublic && "public".equals(event.getVisibility()));
    }

    /** 同组可见记录数，未分组或不足 2 条时按契约固定为 0。 */
    private int visibleSpacetimeCount(String groupId, Map<String, Integer> groupCounts)
    {
        if (groupId == null || groupCounts == null)
        {
            return 0;
        }
        Integer count = groupCounts.get(groupId);
        return count == null || count < SPACETIME_MIN_SIZE ? 0 : count;
    }

    private PetsBusinessException spacetimeSourceInvalid()
    {
        return new PetsBusinessException(PetsErrorCode.TIMELINE_SPACETIME_SOURCE_INVALID,
                "错位时空关联记录不在当前宠物下，或当前用户无权编辑");
    }

    private PetsBusinessException spacetimeGroupNotFound()
    {
        return new PetsBusinessException(PetsErrorCode.TIMELINE_SPACETIME_GROUP_NOT_FOUND,
                "错位时空记录不存在或当前不可见");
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
            boolean timelinePublic,
            Map<String, Integer> groupCounts)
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

        int spacetimeCount = visibleSpacetimeCount(event.getSpacetimeGroupId(), groupCounts);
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
                // 可见记录不足 2 条时按契约不暴露组 ID，前端据此隐藏错位时空入口
                spacetimeCount > 0 ? event.getSpacetimeGroupId() : null,
                spacetimeCount,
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
