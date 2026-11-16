package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateCareRecordCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.SavePetCommand;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetAvatarConfig;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.domain.entity.PetMilestone;
import com.ruoyi.pets.domain.entity.PetTimelineItem;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.result.CommunityResponses.CareRecord;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Milestone;
import com.ruoyi.pets.domain.result.CommunityResponses.PetProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.Reminder;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineItem;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PetAvatarConfigMapper;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetMilestoneMapper;
import com.ruoyi.pets.mapper.PetTimelineItemMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.support.CursorCodec;
import com.ruoyi.pets.support.PageSupport;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PetService
{
    private static final Set<String> SPECIES = Set.of("cat", "dog", "other");
    private static final Set<String> GENDERS = Set.of("male", "female", "unknown");
    private static final Set<String> VISIBILITIES = Set.of("public", "private");
    private static final Set<String> CARE_TYPES = Set.of("vaccine", "deworm");

    private final PetMapper petMapper;
    private final PetCareRecordMapper careRecordMapper;
    private final PetTimelineItemMapper timelineMapper;
    private final PetMilestoneMapper milestoneMapper;
    private final PetAvatarConfigMapper avatarConfigMapper;
    private final PostMapper postMapper;
    private final ObjectMapper objectMapper;

    public PetService(
            PetMapper petMapper,
            PetCareRecordMapper careRecordMapper,
            PetTimelineItemMapper timelineMapper,
            PetMilestoneMapper milestoneMapper,
            PetAvatarConfigMapper avatarConfigMapper,
            PostMapper postMapper,
            ObjectMapper objectMapper)
    {
        this.petMapper = petMapper;
        this.careRecordMapper = careRecordMapper;
        this.timelineMapper = timelineMapper;
        this.milestoneMapper = milestoneMapper;
        this.avatarConfigMapper = avatarConfigMapper;
        this.postMapper = postMapper;
        this.objectMapper = objectMapper;
    }

    public List<PetProfile> listMine(long userId)
    {
        return petMapper.selectList(new LambdaQueryWrapper<Pet>()
                        .eq(Pet::getUserId, userId)
                        .eq(Pet::getStatus, "normal")
                        .orderByAsc(Pet::getCreatedAt)
                        .orderByAsc(Pet::getId))
                .stream()
                .map(pet -> toResponse(pet, userId, true))
                .toList();
    }

    public PetProfile getPet(long petId, Long viewerId)
    {
        Pet pet = requireNormalPet(petId);
        boolean owner = viewerId != null && viewerId.equals(pet.getUserId());
        if (!owner && "private".equals(pet.getVisibility()))
        {
            throw petNotFound();
        }
        return toResponse(pet, viewerId, owner);
    }

    @Transactional
    public PetProfile createPet(long userId, SavePetCommand command)
    {
        validatePetCommand(command);
        if (petMapper.lockUser(userId) == null)
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "用户不存在");
        }
        long count = petMapper.selectCount(new LambdaQueryWrapper<Pet>()
                .eq(Pet::getUserId, userId)
                .eq(Pet::getStatus, "normal"));
        if (count >= 3)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.PET_LIMIT_REACHED, "最多只能添加 3 只宠物");
        }

        LocalDateTime now = LocalDateTime.now();
        Pet pet = new Pet();
        applyCommand(pet, command);
        pet.setUserId(userId);
        pet.setAvatarUrl("");
        pet.setStatus("normal");
        pet.setCreatedAt(now);
        pet.setUpdatedAt(now);
        petMapper.insert(pet);
        addHomeMilestone(pet);
        return toResponse(pet, userId, true);
    }

    @Transactional
    public PetProfile updatePet(long userId, long petId, SavePetCommand command)
    {
        Pet pet = requireOwnedPet(petId, userId);
        validatePetCommand(command);
        applyCommand(pet, command);
        pet.setUpdatedAt(LocalDateTime.now());
        petMapper.updateById(pet);
        return toResponse(pet, userId, true);
    }

    @Transactional
    public DeleteResult deletePet(long userId, long petId)
    {
        requireOwnedPet(petId, userId);
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getPetId, petId)
                .set(Post::getPetId, null)
                .set(Post::getUpdatedAt, LocalDateTime.now()));
        careRecordMapper.delete(new LambdaQueryWrapper<PetCareRecord>()
                .eq(PetCareRecord::getPetId, petId));
        timelineMapper.delete(new LambdaQueryWrapper<PetTimelineItem>()
                .eq(PetTimelineItem::getPetId, petId));
        milestoneMapper.delete(new LambdaQueryWrapper<PetMilestone>()
                .eq(PetMilestone::getPetId, petId));
        avatarConfigMapper.deleteById(petId);
        petMapper.deleteById(petId);
        return new DeleteResult(true, false);
    }

    public List<CareRecord> listCareRecords(long userId, long petId)
    {
        requireOwnedPet(petId, userId);
        return careRecordMapper.selectList(new LambdaQueryWrapper<PetCareRecord>()
                        .eq(PetCareRecord::getPetId, petId)
                        .orderByDesc(PetCareRecord::getHappenedAt)
                        .orderByDesc(PetCareRecord::getId))
                .stream()
                .map(this::toCareResponse)
                .toList();
    }

    @Transactional
    public CareRecord addCareRecord(long userId, long petId, CreateCareRecordCommand command)
    {
        requireOwnedPet(petId, userId);
        if (!CARE_TYPES.contains(command.type()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_ARGUMENT, "健康记录类型无效");
        }
        if (command.nextDueAt() != null
                && command.nextDueAt().isBefore(command.happenedAt()))
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_ARGUMENT, "下次到期日期不能早于发生日期");
        }

        LocalDateTime now = LocalDateTime.now();
        PetCareRecord record = new PetCareRecord();
        record.setPetId(petId);
        record.setType(command.type());
        record.setTitle(command.title().trim());
        record.setProductName(trimToNull(command.productName()));
        record.setHappenedAt(command.happenedAt());
        record.setNextDueAt(command.nextDueAt());
        record.setCreatedBy(userId);
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        careRecordMapper.insert(record);
        addCareTimelineAndMilestone(record);
        return toCareResponse(record);
    }

    public CursorPage<TimelineItem> listTimeline(long userId, long petId, String cursor, Integer limit)
    {
        requireOwnedPet(petId, userId);
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<PetTimelineItem> rows = timelineMapper.selectPage(
                petId,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<TimelineItem> items = rows.stream()
                .map(row -> new TimelineItem(
                        Long.toString(row.getId()),
                        Long.toString(row.getPetId()),
                        TimeSupport.toOffsetDateTime(row.getHappenedAt()),
                        row.getContent(),
                        row.getImageUrl()))
                .toList();
        return page(items, rows, row -> row.getHappenedAt().atZone(TimeSupport.ZONE)
                .toEpochSecond(), PetTimelineItem::getId, hasMore);
    }

    public CursorPage<Milestone> listMilestones(long userId, long petId, String cursor, Integer limit)
    {
        requireOwnedPet(petId, userId);
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<PetMilestone> rows = milestoneMapper.selectPage(
                petId,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<Milestone> items = rows.stream()
                .map(row -> new Milestone(
                        Long.toString(row.getId()),
                        Long.toString(row.getPetId()),
                        row.getType(),
                        row.getHappenedAt(),
                        row.getTitle(),
                        row.getDescription(),
                        row.getImageUrl()))
                .toList();
        return page(items, rows, row -> row.getHappenedAt().toEpochDay(),
                PetMilestone::getId, hasMore);
    }

    public Pet requireOwnedPet(long petId, long userId)
    {
        Pet pet = requireNormalPet(petId);
        if (!Long.valueOf(userId).equals(pet.getUserId()))
        {
            throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "非宠物主人");
        }
        return pet;
    }

    public Pet requireNormalPet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petNotFound();
        }
        return pet;
    }

    public void updateAvatarUrl(long petId, String avatarUrl)
    {
        petMapper.update(null, new LambdaUpdateWrapper<Pet>()
                .eq(Pet::getId, petId)
                .set(Pet::getAvatarUrl, avatarUrl)
                .set(Pet::getUpdatedAt, LocalDateTime.now()));
    }

    private PetProfile toResponse(Pet pet, Long viewerId, boolean owner)
    {
        return new PetProfile(
                Long.toString(pet.getId()),
                pet.getName(),
                pet.getSpecies(),
                pet.getBreed(),
                pet.getGender(),
                pet.getBirthday(),
                pet.getHomeDate(),
                owner ? pet.getNeutered() : null,
                readPersonality(pet.getPersonality()),
                pet.getAvatarUrl(),
                pet.getVisibility(),
                owner,
                owner ? reminder(pet.getId()) : null);
    }

    private Reminder reminder(long petId)
    {
        List<PetCareRecord> records = careRecordMapper.selectList(
                new LambdaQueryWrapper<PetCareRecord>()
                        .eq(PetCareRecord::getPetId, petId)
                        .isNotNull(PetCareRecord::getNextDueAt)
                        .orderByAsc(PetCareRecord::getNextDueAt));
        PetCareRecord next = records.stream()
                .min(Comparator.comparing(PetCareRecord::getNextDueAt))
                .orElse(null);
        if (next == null)
        {
            return new Reminder(null, "normal", "暂无到期提醒");
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), next.getNextDueAt());
        String status;
        String label;
        if (days < 0)
        {
            status = "overdue";
            label = Math.abs(days) + " 天前已到期";
        }
        else if (days <= 7)
        {
            status = "soon";
            label = days == 0 ? "今天到期" : days + " 天后到期";
        }
        else
        {
            status = "normal";
            label = days + " 天后到期";
        }
        return new Reminder(
                next.getNextDueAt().atStartOfDay().atZone(TimeSupport.ZONE)
                        .toOffsetDateTime().toString(),
                status,
                label);
    }

    private void applyCommand(Pet pet, SavePetCommand command)
    {
        pet.setName(command.name().trim());
        pet.setSpecies(command.species());
        pet.setBreed(command.breed().trim());
        pet.setGender(command.gender());
        pet.setBirthday(command.birthday());
        pet.setHomeDate(command.homeDate());
        pet.setNeutered(Boolean.TRUE.equals(command.neutered()));
        pet.setPersonality(writePersonality(command.personality()));
        pet.setVisibility(command.visibility() == null ? "public" : command.visibility());
    }

    private void validatePetCommand(SavePetCommand command)
    {
        if (!SPECIES.contains(command.species()))
        {
            throw invalid("宠物物种无效");
        }
        if (!GENDERS.contains(command.gender()))
        {
            throw invalid("宠物性别无效");
        }
        if (command.visibility() != null && !VISIBILITIES.contains(command.visibility()))
        {
            throw invalid("宠物可见性无效");
        }
        if (command.personality() != null
                && command.personality().stream().anyMatch(value -> value == null || value.isBlank()))
        {
            throw invalid("性格标签不能为空");
        }
    }

    private void addHomeMilestone(Pet pet)
    {
        if (pet.getHomeDate() == null)
        {
            return;
        }
        PetMilestone milestone = new PetMilestone();
        milestone.setPetId(pet.getId());
        milestone.setType("home");
        milestone.setHappenedAt(pet.getHomeDate());
        milestone.setTitle("来到家里");
        milestone.setDescription("从此有了自己的小窝。");
        milestone.setSourceType("pet");
        milestone.setSourceId(pet.getId());
        milestone.setCreatedAt(LocalDateTime.now());
        try
        {
            milestoneMapper.insert(milestone);
        }
        catch (DuplicateKeyException ignored)
        {
            // 系统事件按来源幂等。
        }
    }

    private void addCareTimelineAndMilestone(PetCareRecord record)
    {
        LocalDateTime happened = record.getHappenedAt().atTime(9, 0);
        PetTimelineItem timeline = new PetTimelineItem();
        timeline.setPetId(record.getPetId());
        timeline.setHappenedAt(happened);
        timeline.setContent(record.getTitle());
        timeline.setSourceType("care");
        timeline.setSourceId(record.getId());
        timeline.setCreatedAt(LocalDateTime.now());
        try
        {
            timelineMapper.insert(timeline);
        }
        catch (DuplicateKeyException ignored)
        {
            // source_type/source_id 保证自动同步幂等。
        }

        PetMilestone milestone = new PetMilestone();
        milestone.setPetId(record.getPetId());
        milestone.setType("care");
        milestone.setHappenedAt(record.getHappenedAt());
        milestone.setTitle(record.getTitle());
        milestone.setDescription(record.getProductName());
        milestone.setSourceType("care");
        milestone.setSourceId(record.getId());
        milestone.setCreatedAt(LocalDateTime.now());
        try
        {
            milestoneMapper.insert(milestone);
        }
        catch (DuplicateKeyException ignored)
        {
            // 同上。
        }
    }

    private CareRecord toCareResponse(PetCareRecord record)
    {
        return new CareRecord(
                Long.toString(record.getId()),
                Long.toString(record.getPetId()),
                record.getType(),
                record.getTitle(),
                record.getProductName(),
                record.getHappenedAt(),
                record.getNextDueAt());
    }

    private <T, R> CursorPage<T> page(
            List<T> items,
            List<R> rows,
            java.util.function.ToDoubleFunction<R> score,
            java.util.function.ToLongFunction<R> id,
            boolean hasMore)
    {
        String next = rows.isEmpty() ? ""
                : CursorCodec.encode(score.applyAsDouble(rows.get(rows.size() - 1)),
                        id.applyAsLong(rows.get(rows.size() - 1)));
        return new CursorPage<>(items, hasMore ? next : "", hasMore);
    }

    private List<String> readPersonality(String json)
    {
        if (json == null || json.isBlank())
        {
            return List.of();
        }
        try
        {
            return objectMapper.readValue(json, new TypeReference<List<String>>()
            {
            });
        }
        catch (JsonProcessingException e)
        {
            return List.of();
        }
    }

    private String writePersonality(List<String> personality)
    {
        try
        {
            return objectMapper.writeValueAsString(personality == null ? List.of() : personality);
        }
        catch (JsonProcessingException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "性格标签格式无效");
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }

    private PetsBusinessException petNotFound()
    {
        return new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在或不可见");
    }

    private String trimToNull(String value)
    {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
