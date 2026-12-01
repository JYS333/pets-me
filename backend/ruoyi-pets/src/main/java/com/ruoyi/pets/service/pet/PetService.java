package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.PetCareTypes;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateCareRecordCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePetCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PatchPetCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PostImageCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.WallCommand;
import com.ruoyi.pets.domain.entity.MbtiType;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.domain.entity.PetCategory;
import com.ruoyi.pets.domain.entity.PetPhoto;
import com.ruoyi.pets.domain.entity.PetPhotoWall;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.CareRecordView;
import com.ruoyi.pets.domain.result.CommunityResponses.CoCarePermissions;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PetDetail;
import com.ruoyi.pets.domain.result.CommunityResponses.PetImageView;
import com.ruoyi.pets.domain.result.CommunityResponses.PetMbtiSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.PetSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.PetWallView;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.MbtiTypeMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetCategoryMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetPhotoMapper;
import com.ruoyi.pets.mapper.PetPhotoWallMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.profile.ProfileService;
import com.ruoyi.pets.service.support.ViewAssembler;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 宠物档案、照片、照片墙与健康记录。
 *
 * <p>归属规则：主管理员拥有档案、照片墙和健康记录；共同养护成员可查看档案、写时间线；
 * 访客只能看到公开宠物的公开信息。</p>
 */
@Service
public class PetService
{
    private static final Set<String> GENDERS = Set.of("male", "female", "unknown");
    private static final Set<String> VISIBILITIES = Set.of("public", "private");
    private static final Set<Integer> WALL_MULTI_COUNTS = Set.of(1, 3, 4, 6, 8, 9);
    private static final Set<Integer> WALL_SINGLE_COUNTS = Set.of(4, 9);
    private static final int MAX_PHOTOS = 9;
    private static final int MAX_SELF_PETS = 3;
    private static final int MAX_INTRO = 120;
    private static final int WALL_GAP = 3;

    private final PetMapper petMapper;
    private final PetPhotoMapper photoMapper;
    private final PetPhotoWallMapper wallMapper;
    private final PetCareRecordMapper careRecordMapper;
    private final PetCategoryMapper categoryMapper;
    private final MbtiTypeMapper mbtiTypeMapper;
    private final MediaFileMapper mediaFileMapper;
    private final PmUserProfileMapper profileMapper;
    private final CommunityMutationMapper mutationMapper;
    private final PetAccess petAccess;
    private final PetTimelineService timelineService;
    private final ProfileService profileService;
    private final MediaStorageService mediaStorageService;
    private final ViewAssembler assembler;
    private final ObjectMapper objectMapper;

    public PetService(
            PetMapper petMapper,
            PetPhotoMapper photoMapper,
            PetPhotoWallMapper wallMapper,
            PetCareRecordMapper careRecordMapper,
            PetCategoryMapper categoryMapper,
            MbtiTypeMapper mbtiTypeMapper,
            MediaFileMapper mediaFileMapper,
            PmUserProfileMapper profileMapper,
            CommunityMutationMapper mutationMapper,
            PetAccess petAccess,
            PetTimelineService timelineService,
            ProfileService profileService,
            MediaStorageService mediaStorageService,
            ViewAssembler assembler,
            ObjectMapper objectMapper)
    {
        this.petMapper = petMapper;
        this.photoMapper = photoMapper;
        this.wallMapper = wallMapper;
        this.careRecordMapper = careRecordMapper;
        this.categoryMapper = categoryMapper;
        this.mbtiTypeMapper = mbtiTypeMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.profileMapper = profileMapper;
        this.mutationMapper = mutationMapper;
        this.petAccess = petAccess;
        this.timelineService = timelineService;
        this.profileService = profileService;
        this.mediaStorageService = mediaStorageService;
        this.assembler = assembler;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ 查询

    /**
     * 我的宠物。
     *
     * @param scope owned 仅主管理；care 主管理 + 当前共同养护
     */
    public List<PetSummary> listMine(long userId, String scope)
    {
        boolean includeCare = "care".equalsIgnoreCase(scope);
        List<Pet> owned = petMapper.selectOwnedPets(userId);
        List<Pet> pets = new ArrayList<>(owned);
        if (includeCare)
        {
            Set<Long> seen = owned.stream().map(Pet::getId).collect(Collectors.toCollection(HashSet::new));
            for (Pet care : petMapper.selectCarePets(userId))
            {
                if (seen.add(care.getId()))
                {
                    pets.add(care);
                }
            }
        }
        Map<Long, List<PetPhoto>> photos = loadPhotos(pets.stream().map(Pet::getId).toList());
        return pets.stream()
                .map(pet -> toSummary(pet, petAccess.role(pet, userId), photos))
                .toList();
    }

    public PetDetail getPet(long petId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.role(pet, viewerId);
        petAccess.requireReadable(pet, role);
        return toDetail(pet, role);
    }

    // ------------------------------------------------------------------ 创建与更新

    @Transactional
    public PetDetail create(long userId, CreatePetCommand command)
    {
        requireUser(userId);
        String categoryId = command.categoryId().trim();
        PetCategorySecondLevelView category = requireSecondLevel(categoryId);
        String gender = requireGender(command.gender());
        List<Integer> sortOrders = petMapper.selectSortOrders(userId);
        if (sortOrders.size() >= MAX_SELF_PETS)
        {
            throw new PetsBusinessException(PetsErrorCode.PET_LIMIT_REACHED, "最多只能添加 3 只宠物");
        }
        if (sortOrders.contains(command.sortOrder()))
        {
            throw invalid("宠物列表顺序已被其他宠物占用");
        }

        List<MediaFile> photos = requireMedia(userId, command.photos());
        String avatarFileId = command.avatarFileId().trim();
        if (!avatarFileId.equals(photos.get(0).getId().toString()))
        {
            throw invalid("封面必须是第一张照片");
        }
        String personality = writePersonality(command.personality());
        LocalDateTime now = LocalDateTime.now();

        Pet pet = new Pet();
        pet.setAdminUserId(userId);
        pet.setName(requireText(command.name(), "宠物名不能为空", 30));
        pet.setCategoryL1Id(category.parentId());
        pet.setCategoryId(category.id());
        pet.setCategoryNameSnapshot(category.name());
        pet.setGender(gender);
        pet.setBirthday(parseDate(command.birthday()));
        pet.setHomeDate(parseDate(command.homeDate()));
        pet.setNeutered(Boolean.TRUE.equals(command.neutered()));
        // 绝育状态默认不公开，照片墙默认公开（保持既有行为）。
        pet.setNeuteredVisible(Boolean.TRUE.equals(command.isNeuteredVisible()));
        pet.setWallPublic(!Boolean.FALSE.equals(command.wallPublic()));
        pet.setPersonality(personality);
        pet.setIntro(command.intro() == null ? "" : truncate(command.intro().trim(), MAX_INTRO));
        pet.setAvatarFileId(photos.get(0).getId());
        pet.setAvatarUrl(photos.get(0).getUrl());
        pet.setLikeCount(0);
        pet.setVisibility("public");
        pet.setTimelinePublic(false);
        pet.setMemberLimit(1);
        pet.setStatus("normal");
        pet.setSortOrder(command.sortOrder());
        pet.setCreatedBy(userId);
        pet.setUpdatedBy(userId);
        pet.setCreatedAt(now);
        pet.setUpdatedAt(now);
        petMapper.insert(pet);

        // 新建时库中没有历史照片，syncPhotos 等价于整批插入
        syncPhotos(userId, pet.getId(), photos);
        if (command.wall() != null)
        {
            applyWall(userId, pet, command.wall(), true);
        }
        profileService.syncPetCount(userId);
        return toDetail(pet, PetAccess.Role.ADMIN);
    }

    @Transactional
    public PetDetail patch(long userId, long petId, PatchPetCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);

        if (command.name() != null)
        {
            pet.setName(requireText(command.name(), "宠物名不能为空", 30));
        }
        if (command.categoryId() != null)
        {
            if (command.categoryId().isBlank())
            {
                throw invalid("分类不能为空");
            }
            PetCategorySecondLevelView category = requireSecondLevel(command.categoryId().trim());
            pet.setCategoryL1Id(category.parentId());
            pet.setCategoryId(category.id());
            pet.setCategoryNameSnapshot(category.name());
        }
        if (command.gender() != null)
        {
            pet.setGender(requireGender(command.gender()));
        }
        if (command.birthday() != null)
        {
            pet.setBirthday(parseDate(command.birthday()));
        }
        if (command.homeDate() != null)
        {
            pet.setHomeDate(parseDate(command.homeDate()));
        }
        if (command.neutered() != null)
        {
            pet.setNeutered(command.neutered());
        }
        if (command.isNeuteredVisible() != null)
        {
            pet.setNeuteredVisible(command.isNeuteredVisible());
        }
        if (command.wallPublic() != null)
        {
            pet.setWallPublic(command.wallPublic());
        }
        if (command.personality() != null)
        {
            pet.setPersonality(writePersonality(command.personality()));
        }
        if (command.intro() != null)
        {
            pet.setIntro(truncate(command.intro().trim(), MAX_INTRO));
        }
        if (command.sortOrder() != null)
        {
            if (command.sortOrder() < 0 || command.sortOrder() > 2)
            {
                throw invalid("宠物列表顺序只能为 0-2");
            }
            if (!command.sortOrder().equals(pet.getSortOrder()))
            {
                List<Integer> used = petMapper.selectSortOrders(userId);
                if (used.contains(command.sortOrder()))
                {
                    throw invalid("宠物列表顺序已被其他宠物占用");
                }
                pet.setSortOrder(command.sortOrder());
            }
        }
        if (command.visibility() != null)
        {
            if (!VISIBILITIES.contains(command.visibility()))
            {
                throw invalid("可见性只能是 public 或 private");
            }
            pet.setVisibility(command.visibility());
        }
        if (command.photos() != null)
        {
            List<MediaFile> photos = requireMedia(userId, command.photos());
            Set<Long> removedPhotoIds = syncPhotos(userId, petId, photos);
            pet.setAvatarFileId(photos.get(0).getId());
            pet.setAvatarUrl(photos.get(0).getUrl());
            // 只有被照片墙引用的照片确实被删除时才重置整墙，重复保存同一批照片不再清空照片墙。
            pruneWall(petId, removedPhotoIds);
        }
        if (command.avatarFileId() != null)
        {
            if (command.avatarFileId().isBlank())
            {
                throw invalid("封面不能为空");
            }
            Long avatarFileId = parseId(command.avatarFileId(), "封面文件 ID 格式非法");
            PetPhoto cover = photoMapper.selectOne(new LambdaQueryWrapper<PetPhoto>()
                    .eq(PetPhoto::getPetId, petId)
                    .eq(PetPhoto::getMediaFileId, avatarFileId)
                    .last("LIMIT 1"));
            if (cover == null)
            {
                throw invalid("封面必须来自该宠物已有照片");
            }
            pet.setAvatarFileId(cover.getMediaFileId());
            pet.setAvatarUrl(cover.getUrl());
        }
        pet.setUpdatedBy(userId);
        pet.setUpdatedAt(LocalDateTime.now());
        petMapper.updateById(pet);

        if (command.wall() != null)
        {
            applyWall(userId, pet, command.wall(), false);
        }
        return toDetail(pet, PetAccess.Role.ADMIN);
    }

    @Transactional
    public PetWallView updateWall(long userId, long petId, WallCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        applyWall(userId, pet, command, false);
        return toWallView(wallMapper.selectById(petId));
    }

    @Transactional
    public DeleteResult delete(long userId, long petId)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);

        // 帖子与投票保留，关联宠物字段由查询侧过滤；宠物侧数据物理删除。
        List<PetPhoto> photos = photoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                .eq(PetPhoto::getPetId, petId));
        photoMapper.delete(new LambdaQueryWrapper<PetPhoto>().eq(PetPhoto::getPetId, petId));
        wallMapper.deleteById(petId);
        careRecordMapper.delete(new LambdaQueryWrapper<PetCareRecord>()
                .eq(PetCareRecord::getPetId, petId));
        petMapper.deleteById(petId);
        photos.forEach(photo -> mediaStorageService.releaseIfUnreferenced(photo.getMediaFileId()));
        mediaStorageService.releaseIfUnreferenced(pet.getAvatarFileId());
        profileService.syncPetCount(pet.getAdminUserId());
        return new DeleteResult(Long.toString(petId));
    }

    // ------------------------------------------------------------------ 健康记录

    public List<CareRecordView> listCareRecords(long userId, long petId)
    {
        Pet pet = requirePet(petId);
        petAccess.requireAdmin(pet, userId);
        return careRecordMapper.selectList(new LambdaQueryWrapper<PetCareRecord>()
                        .eq(PetCareRecord::getPetId, petId)
                        .orderByDesc(PetCareRecord::getHappenedAt)
                        .orderByDesc(PetCareRecord::getId))
                .stream()
                .map(this::toCareView)
                .toList();
    }

    @Transactional
    public CareRecordView createCareRecord(long userId, long petId, CreateCareRecordCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        if (!PetCareTypes.SUPPORTED.contains(command.type()))
        {
            throw invalid("健康记录类型不受支持");
        }
        LocalDate happenedAt = parseDate(command.happenedAt());
        if (happenedAt == null)
        {
            throw invalid("发生日期不能为空");
        }
        LocalDate nextDueAt = parseDate(command.nextDueAt());
        if (nextDueAt != null && nextDueAt.isBefore(happenedAt))
        {
            throw invalid("下次到期日期不能早于发生日期");
        }

        LocalDateTime now = LocalDateTime.now();
        PetCareRecord record = new PetCareRecord();
        record.setPetId(petId);
        record.setType(command.type());
        record.setTitle(requireText(command.title(), "记录名称不能为空", 64));
        record.setProductName(command.productName() == null ? "" : truncate(command.productName().trim(), 128));
        record.setHappenedAt(happenedAt);
        record.setNextDueAt(nextDueAt);
        record.setCreatedBy(userId);
        record.setUpdatedBy(userId);
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        careRecordMapper.insert(record);

        timelineService.syncCareEvent(
                userId, pet, record.getId(), record.getType(), record.getTitle(),
                happenedAt.atStartOfDay());
        return toCareView(record);
    }

    @Transactional
    public CareRecordView updateCareRecord(
            long userId,
            long petId,
            long recordId,
            CreateCareRecordCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        PetCareRecord record = requireCareRecord(petId, recordId);
        if (!PetCareTypes.SUPPORTED.contains(command.type()))
        {
            throw invalid("健康记录类型不受支持");
        }
        LocalDate happenedAt = parseDate(command.happenedAt());
        if (happenedAt == null)
        {
            throw invalid("发生日期不能为空");
        }
        LocalDate nextDueAt = parseDate(command.nextDueAt());
        if (nextDueAt != null && nextDueAt.isBefore(happenedAt))
        {
            throw invalid("下次到期日期不能早于发生日期");
        }
        record.setType(command.type());
        record.setTitle(requireText(command.title(), "记录名称不能为空", 64));
        record.setProductName(command.productName() == null ? "" : truncate(command.productName().trim(), 128));
        record.setHappenedAt(happenedAt);
        record.setNextDueAt(nextDueAt);
        record.setUpdatedBy(userId);
        record.setUpdatedAt(LocalDateTime.now());
        careRecordMapper.updateById(record);

        timelineService.syncCareEvent(
                userId, pet, record.getId(), record.getType(), record.getTitle(),
                happenedAt.atStartOfDay());
        return toCareView(record);
    }

    @Transactional
    public void deleteCareRecord(long userId, long petId, long recordId)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        PetCareRecord record = requireCareRecord(petId, recordId);
        careRecordMapper.deleteById(record.getId());
        timelineService.deleteCareEvent(record.getId());
    }

    // ------------------------------------------------------------------ 内部：装配

    private PetDetail toDetail(Pet pet, PetAccess.Role role)
    {
        Map<Long, List<PetPhoto>> photos = loadPhotos(List.of(pet.getId()));
        PetSummary summary = toSummary(pet, role, photos);
        PetWallView wall = wallVisible(pet, role) ? toWallView(wallMapper.selectById(pet.getId())) : null;
        if (wall == null && wallVisible(pet, role) && summary.photos().size() == 1)
        {
            // 只有一张照片（封面）时回退为 1-a 单张 1:1 照片墙，不要求作者先保存墙配置。
            String photoId = summary.photos().get(0).id();
            wall = new PetWallView("1-a", "multi", List.of(photoId), photoId, WALL_GAP);
        }
        return new PetDetail(summary, wall);
    }

    /** 照片墙对当前访问者是否可见：主管理员与共同养护始终可见，访客取决于 pets.wall_public。 */
    private boolean wallVisible(Pet pet, PetAccess.Role role)
    {
        return role != PetAccess.Role.VISITOR || Boolean.TRUE.equals(pet.getWallPublic());
    }

    /** 绝育状态对当前访问者是否可见：主管理员与共同养护始终可见，访客取决于 pets.neutered_visible。 */
    private boolean neuteredVisible(Pet pet, PetAccess.Role role)
    {
        return role != PetAccess.Role.VISITOR || Boolean.TRUE.equals(pet.getNeuteredVisible());
    }

    private PetSummary toSummary(Pet pet, PetAccess.Role role, Map<Long, List<PetPhoto>> photos)
    {
        PmUserProfile owner = profileMapper.selectById(pet.getAdminUserId());
        List<PetImageView> photoViews = wallVisible(pet, role)
                ? photos.getOrDefault(pet.getId(), List.of()).stream()
                        .map(photo -> assembler.petImageView(
                                photo.getId(), photo.getMediaFileId(), photo.getUrl(),
                                photo.getWidth(), photo.getHeight(), photo.getSortOrder()))
                        .toList()
                : List.of();
        return new PetSummary(
                Long.toString(pet.getId()),
                Long.toString(pet.getAdminUserId()),
                owner == null
                        ? new UserSummary(Long.toString(pet.getAdminUserId()), "", "主管理员", "")
                        : new UserSummary(
                                Long.toString(owner.getUserId()),
                                owner.getPublicUserNo(),
                                owner.getNickname(),
                                owner.getAvatarUrl() == null ? "" : owner.getAvatarUrl()),
                role.wire(),
                (int) petAccess.memberCount(pet.getId()),
                pet.getMemberLimit() == null ? 1 : pet.getMemberLimit(),
                pet.getName(),
                pet.getCategoryId(),
                assembler.categoryRef(pet.getCategoryId(), pet.getCategoryNameSnapshot(),
                        pet.getCategoryL1Id(), null),
                pet.getGender(),
                pet.getBirthday() == null ? "" : pet.getBirthday().toString(),
                pet.getHomeDate() == null ? "" : pet.getHomeDate().toString(),
                neuteredVisible(pet, role) ? Boolean.valueOf(Boolean.TRUE.equals(pet.getNeutered())) : null,
                Boolean.TRUE.equals(pet.getNeuteredVisible()),
                assembler.readStringList(pet.getPersonality()),
                pet.getIntro() == null ? "" : pet.getIntro(),
                toMbtiSummary(pet),
                pet.getAvatarUrl() == null ? "" : pet.getAvatarUrl(),
                photoViews,
                pet.getSortOrder() == null ? 0 : pet.getSortOrder(),
                !Boolean.FALSE.equals(pet.getWallPublic()),
                Boolean.TRUE.equals(pet.getTimelinePublic()),
                petAccess.permissions(pet, role));
    }

    private PetMbtiSummary toMbtiSummary(Pet pet)
    {
        if (pet.getMbtiTypeCode() == null || pet.getMbtiBitKey() == null)
        {
            return null;
        }
        String typeName = pet.getMbtiTypeCode();
        if (mbtiTypeMapper != null)
        {
            MbtiType type = mbtiTypeMapper.selectById(pet.getMbtiBitKey());
            if (type != null && type.getTypeName() != null)
            {
                typeName = type.getTypeName();
            }
        }
        return new PetMbtiSummary(
                pet.getMbtiBitKey(),
                pet.getMbtiTypeCode(),
                typeName,
                TimeSupport.toOffsetDateTime(pet.getMbtiTestedAt()));
    }

    private PetWallView toWallView(PetPhotoWall wall)
    {
        if (wall == null)
        {
            return null;
        }
        List<String> photoIds = assembler.readStringList(wall.getPhotoIds());
        return new PetWallView(
                wall.getLayoutId(),
                wall.getMode(),
                photoIds,
                wall.getSinglePhotoId() == null ? "" : Long.toString(wall.getSinglePhotoId()),
                wall.getGap() == null ? WALL_GAP : wall.getGap());
    }

    private Map<Long, List<PetPhoto>> loadPhotos(List<Long> petIds)
    {
        if (petIds.isEmpty())
        {
            return Map.of();
        }
        return photoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                        .in(PetPhoto::getPetId, petIds)
                        .orderByAsc(PetPhoto::getSortOrder)
                        .orderByAsc(PetPhoto::getId))
                .stream()
                .collect(Collectors.groupingBy(PetPhoto::getPetId,
                        Collectors.mapping(Function.identity(), Collectors.toList())));
    }

    // ------------------------------------------------------------------ 内部：写入校验

    /**
     * 照片整体替换：顺序与内容仍按请求整体覆盖，但已存在的同一 media_file 复用原 {@code pet_photos.id}。
     *
     * <p>客户端保存照片墙是两步写入（先 {@code PATCH /pets/{petId}} 存照片，再
     * {@code PUT /pets/{petId}/wall} 存墙体），第二步携带的是先前读到的 {@code pet_photos.id}。
     * 历史实现整体删除再插入会让这些 ID 全部失效，第二步必被判成「照片不属于该宠物」并返回 400。</p>
     *
     * @return 本次不再存在的 {@code pet_photos.id}，供照片墙清理悬挂引用
     */
    private Set<Long> syncPhotos(long userId, long petId, List<MediaFile> mediaFiles)
    {
        List<PetPhoto> existing = photoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                .eq(PetPhoto::getPetId, petId));
        Map<Long, Long> reusableIdByMedia = new java.util.HashMap<>();
        for (PetPhoto photo : existing)
        {
            if (photo.getMediaFileId() != null)
            {
                reusableIdByMedia.put(photo.getMediaFileId(), photo.getId());
            }
        }
        if (!existing.isEmpty())
        {
            photoMapper.delete(new LambdaQueryWrapper<PetPhoto>().eq(PetPhoto::getPetId, petId));
        }

        int sort = 0;
        for (MediaFile file : mediaFiles)
        {
            PetPhoto photo = new PetPhoto();
            // 复用的照片沿用原 ID，新照片交给自增主键
            photo.setId(reusableIdByMedia.remove(file.getId()));
            photo.setPetId(petId);
            photo.setMediaFileId(file.getId());
            photo.setUrl(file.getUrl());
            photo.setWidth(file.getWidth());
            photo.setHeight(file.getHeight());
            photo.setSortOrder(sort++);
            photo.setCreatedBy(userId);
            photo.setUpdatedBy(userId);
            photoMapper.insert(photo);
        }
        return new HashSet<>(reusableIdByMedia.values());
    }

    /**
     * 照片替换后清理照片墙悬挂引用：只有被墙体引用的照片确实被删除时才重置整墙。
     */
    private void pruneWall(long petId, Set<Long> removedPhotoIds)
    {
        if (removedPhotoIds == null || removedPhotoIds.isEmpty())
        {
            return;
        }
        PetPhotoWall wall = wallMapper.selectById(petId);
        if (wall == null)
        {
            return;
        }
        boolean dangling = wall.getSinglePhotoId() != null && removedPhotoIds.contains(wall.getSinglePhotoId());
        if (!dangling)
        {
            for (String photoId : assembler.readStringList(wall.getPhotoIds()))
            {
                try
                {
                    if (removedPhotoIds.contains(Long.parseLong(photoId.trim())))
                    {
                        dangling = true;
                        break;
                    }
                }
                catch (RuntimeException ignored)
                {
                    // 历史脏数据：解析不了就不能证明引用有效，按悬挂处理
                    dangling = true;
                    break;
                }
            }
        }
        if (dangling)
        {
            wallMapper.deleteById(petId);
        }
    }

    private void applyWall(long userId, Pet pet, WallCommand command, boolean creating)
    {
        String mode = command.mode();
        int expected = layoutCount(command.layoutId());
        List<String> photoIds = command.photoIds() == null ? List.of() : command.photoIds();

        if ("multi".equals(mode))
        {
            if (!WALL_MULTI_COUNTS.contains(expected) || photoIds.size() != expected)
            {
                throw invalid("多图照片墙模板与照片数不匹配");
            }
        }
        else if ("single".equals(mode))
        {
            if (!WALL_SINGLE_COUNTS.contains(expected))
            {
                throw invalid("单图照片墙只支持 4 或 9 张模板");
            }
            if (command.singlePhotoId() == null || command.singlePhotoId().isBlank())
            {
                throw invalid("单图模式必须指定照片");
            }
        }
        else
        {
            throw invalid("照片墙模式只能是 multi 或 single");
        }

        // 创建时客户端用 mediaFileId，更新时用 pet_photos.id，两种都接受。
        Map<String, Long> resolve = resolvePhotoIds(pet.getId(), photoIds);
        List<String> storedIds = new ArrayList<>(photoIds.size());
        for (String photoId : photoIds)
        {
            storedIds.add(Long.toString(resolve.get(photoId.trim()) == null
                    ? parseId(photoId, "照片 ID 格式非法")
                    : resolve.get(photoId.trim())));
        }
        Long singlePhotoId = null;
        if (command.singlePhotoId() != null && !command.singlePhotoId().isBlank())
        {
            String raw = command.singlePhotoId().trim();
            Long resolved = resolve.get(raw);
            singlePhotoId = resolved == null ? parseId(raw, "照片 ID 格式非法") : resolved;
            if (!photoExists(pet.getId(), singlePhotoId))
            {
                throw invalid("单图模板照片必须来自该宠物已有照片");
            }
        }
        for (String storedId : storedIds)
        {
            if (!photoExists(pet.getId(), Long.parseLong(storedId)))
            {
                throw invalid("照片墙只能引用该宠物已有照片");
            }
        }

        PetPhotoWall wall = wallMapper.selectById(pet.getId());
        boolean insert = wall == null;
        if (insert)
        {
            wall = new PetPhotoWall();
            wall.setPetId(pet.getId());
            wall.setCreatedBy(userId);
        }
        wall.setLayoutId(command.layoutId().trim());
        wall.setMode(mode);
        wall.setPhotoIds(writeStringList(storedIds));
        wall.setSinglePhotoId(singlePhotoId);
        wall.setGap(command.gap() == null ? WALL_GAP : WALL_GAP);
        wall.setUpdatedBy(userId);
        if (insert)
        {
            wallMapper.insert(wall);
        }
        else
        {
            wallMapper.updateById(wall);
        }
    }

    private Map<String, Long> resolvePhotoIds(long petId, List<String> rawIds)
    {
        Map<String, Long> resolved = new java.util.HashMap<>();
        if (rawIds.isEmpty())
        {
            return resolved;
        }
        List<PetPhoto> photos = photoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                .eq(PetPhoto::getPetId, petId));
        for (PetPhoto photo : photos)
        {
            resolved.put(Long.toString(photo.getId()), photo.getId());
            if (photo.getMediaFileId() != null)
            {
                resolved.put(Long.toString(photo.getMediaFileId()), photo.getId());
            }
        }
        return resolved;
    }

    private boolean photoExists(long petId, Long photoId)
    {
        if (photoId == null)
        {
            return false;
        }
        PetPhoto photo = photoMapper.selectById(photoId);
        return photo != null && photo.getPetId() == petId;
    }

    private List<MediaFile> requireMedia(long userId, List<PostImageCommand> photos)
    {
        if (photos == null || photos.isEmpty() || photos.size() > MAX_PHOTOS)
        {
            throw invalid("照片数量需为 1-9 张");
        }
        List<MediaFile> files = new ArrayList<>(photos.size());
        Set<Long> seen = new HashSet<>();
        for (PostImageCommand photo : photos)
        {
            MediaFile file = requireOwnedMedia(userId, photo.fileId());
            if (!seen.add(file.getId()))
            {
                throw invalid("照片不能重复");
            }
            if (!"temporary".equals(file.getStatus()) && !"published".equals(file.getStatus()))
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片状态不可用");
            }
            files.add(file);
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
        if ("temporary".equals(file.getStatus()))
        {
            mutationMapper.publishMedia(file.getId());
            file.setStatus("published");
        }
        return file;
    }

    private PetCategorySecondLevelView requireSecondLevel(String categoryId)
    {
        PetCategory category = categoryMapper.selectById(categoryId);
        if (category == null || category.getLevel() == null || category.getLevel() != 2)
        {
            throw invalid("宠物分类不存在或不是二级分类");
        }
        if (!Boolean.TRUE.equals(category.getEnabled()))
        {
            throw invalid("该分类已停用");
        }
        PetCategory parent = categoryMapper.selectById(category.getParentId());
        if (parent == null || !Boolean.TRUE.equals(parent.getEnabled()))
        {
            throw invalid("该分类所属一级分类已停用");
        }
        return new PetCategorySecondLevelView(category.getId(), category.getParentId(), category.getName());
    }

    private Pet requirePet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        return pet;
    }

    private PetCareRecord requireCareRecord(long petId, long recordId)
    {
        PetCareRecord record = careRecordMapper.selectById(recordId);
        if (record == null || record.getPetId() != petId)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "健康记录不存在");
        }
        return record;
    }

    private void requireUser(long userId)
    {
        if (petMapper.selectUserId(userId) == null)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "用户不存在");
        }
    }

    private CareRecordView toCareView(PetCareRecord record)
    {
        return new CareRecordView(
                Long.toString(record.getId()),
                Long.toString(record.getPetId()),
                record.getType(),
                record.getTitle(),
                record.getProductName() == null ? "" : record.getProductName(),
                record.getHappenedAt() == null ? "" : record.getHappenedAt().toString(),
                record.getNextDueAt() == null ? "" : record.getNextDueAt().toString());
    }

    private String requireGender(String gender)
    {
        if (gender == null || !GENDERS.contains(gender))
        {
            throw invalid("性别只能是 male、female、unknown");
        }
        return gender;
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

    private String truncate(String value, int max)
    {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String writePersonality(List<String> personality)
    {
        if (personality == null || personality.isEmpty() || personality.size() > 5)
        {
            throw invalid("性格标签需为 1-5 个");
        }
        List<String> cleaned = personality.stream()
                .map(tag -> tag == null ? "" : tag.trim())
                .filter(tag -> !tag.isEmpty())
                .toList();
        if (cleaned.isEmpty())
        {
            throw invalid("性格标签需为 1-5 个");
        }
        try
        {
            return objectMapper.writeValueAsString(cleaned);
        }
        catch (JsonProcessingException e)
        {
            throw invalid("性格标签格式无效");
        }
    }

    private String writeStringList(List<String> values)
    {
        try
        {
            return objectMapper.writeValueAsString(values);
        }
        catch (JsonProcessingException e)
        {
            throw invalid("照片墙配置格式无效");
        }
    }

    private int layoutCount(String layoutId)
    {
        String digits = layoutId.replaceAll("[^0-9].*$", "");
        try
        {
            return Integer.parseInt(digits);
        }
        catch (NumberFormatException e)
        {
            throw invalid("照片墙模板 ID 非法");
        }
    }

    private LocalDate parseDate(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            return LocalDate.parse(value.trim());
        }
        catch (RuntimeException e)
        {
            throw invalid("日期格式非法");
        }
    }

    private Long parseId(String value, String message)
    {
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (RuntimeException e)
        {
            throw invalid(message);
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }

    /** 二级分类视图，避免对外暴露完整分类实体。 */
    private record PetCategorySecondLevelView(String id, String parentId, String name)
    {
    }

    /** 允许其它服务以只读方式复用可见性校验常量。 */
    public static CoCarePermissions visitorPermissions()
    {
        return CoCarePermissions.visitor();
    }
}
