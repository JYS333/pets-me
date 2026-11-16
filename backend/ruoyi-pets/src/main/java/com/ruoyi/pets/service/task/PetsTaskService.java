package com.ruoyi.pets.service.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.domain.entity.PetMilestone;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetMilestoneMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.vote.VoteService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PetsTaskService
{
    private final VoteService voteService;
    private final PetCareRecordMapper careRecordMapper;
    private final PetMapper petMapper;
    private final PetMilestoneMapper milestoneMapper;
    private final MediaFileMapper mediaFileMapper;
    private final MediaStorageService mediaStorageService;
    private final MessageService messageService;

    public PetsTaskService(
            VoteService voteService,
            PetCareRecordMapper careRecordMapper,
            PetMapper petMapper,
            PetMilestoneMapper milestoneMapper,
            MediaFileMapper mediaFileMapper,
            MediaStorageService mediaStorageService,
            MessageService messageService)
    {
        this.voteService = voteService;
        this.careRecordMapper = careRecordMapper;
        this.petMapper = petMapper;
        this.milestoneMapper = milestoneMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.mediaStorageService = mediaStorageService;
        this.messageService = messageService;
    }

    public int closeExpiredVotes()
    {
        return voteService.closeExpired(200);
    }

    public int sendCareReminders()
    {
        LocalDate today = LocalDate.now();
        List<PetCareRecord> records = careRecordMapper.selectDueBefore(today.plusDays(7));
        int sent = 0;
        for (PetCareRecord record : records)
        {
            Pet pet = petMapper.selectById(record.getPetId());
            if (pet == null || !"normal".equals(pet.getStatus()))
            {
                continue;
            }
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    today, record.getNextDueAt());
            String when = days < 0 ? "已逾期 " + Math.abs(days) + " 天"
                    : days == 0 ? "今天到期" : days + " 天后到期";
            messageService.createService(
                    pet.getUserId(),
                    "健康提醒",
                    pet.getName() + "的" + record.getTitle() + when + "。",
                    "{\"type\":\"care\",\"petId\":\"" + pet.getId()
                            + "\",\"recordId\":\"" + record.getId() + "\"}",
                    "care:" + record.getId() + ":" + record.getNextDueAt() + ":site");
            sent++;
        }
        return sent;
    }

    @Transactional
    public int createBirthdayMilestones()
    {
        LocalDate today = LocalDate.now();
        int created = 0;
        for (Pet pet : petMapper.selectBirthdayPets(today))
        {
            PetMilestone milestone = new PetMilestone();
            milestone.setPetId(pet.getId());
            milestone.setType("birthday");
            milestone.setHappenedAt(today);
            milestone.setTitle(pet.getName() + "生日快乐");
            milestone.setDescription("又长大了一岁。");
            milestone.setSourceType("birthday");
            milestone.setSourceId(pet.getId() * 10_000 + today.getYear());
            milestone.setCreatedAt(LocalDateTime.now());
            try
            {
                milestoneMapper.insert(milestone);
                created++;
            }
            catch (DuplicateKeyException ignored)
            {
                // 同一年生日事件已生成。
            }
            messageService.createService(
                    pet.getUserId(),
                    "生日提醒",
                    "今天是" + pet.getName() + "的生日，给它留下一段成长记录吧。",
                    "{\"type\":\"birthday\",\"petId\":\"" + pet.getId() + "\"}",
                    "birthday:" + pet.getId() + ":" + today.getYear());
        }
        return created;
    }

    @Transactional
    public int queueExpiredMedia()
    {
        List<MediaFile> files = mediaFileMapper.selectList(
                new LambdaQueryWrapper<MediaFile>()
                        .eq(MediaFile::getStatus, "temporary")
                        .le(MediaFile::getExpiresAt, LocalDateTime.now())
                        .orderByAsc(MediaFile::getId)
                        .last("LIMIT 200"));
        int queued = 0;
        for (MediaFile file : files)
        {
            if (mediaStorageService.queueCleanup(List.of(file.getObjectKey())))
            {
                mediaFileMapper.deleteById(file.getId());
                queued++;
            }
        }
        return queued;
    }

    public int retryMediaCleanup()
    {
        return mediaStorageService.retryPending(200);
    }
}
