package com.ruoyi.pets.service.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetCareTypes;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.ranking.RankingService;
import com.ruoyi.pets.service.vote.VoteService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 定时任务入口集合：投票截止、疫苗/驱虫提醒、媒体清理和统计聚合。
 *
 * <p>所有任务必须幂等：提醒类任务用 dedupeKey 去重，清理类任务用状态位推进。</p>
 */
@Service
public class PetsTaskService
{
    private static final Logger LOG = LoggerFactory.getLogger(PetsTaskService.class);

    private static final int REMIND_DAYS_BEFORE = 7;

    private final VoteService voteService;
    private final PetCareRecordMapper careRecordMapper;
    private final PetMapper petMapper;
    private final MediaStorageService mediaStorageService;
    private final MessageService messageService;
    private final RankingService rankingService;

    public PetsTaskService(
            VoteService voteService,
            PetCareRecordMapper careRecordMapper,
            PetMapper petMapper,
            MediaStorageService mediaStorageService,
            MessageService messageService,
            RankingService rankingService)
    {
        this.voteService = voteService;
        this.careRecordMapper = careRecordMapper;
        this.petMapper = petMapper;
        this.mediaStorageService = mediaStorageService;
        this.messageService = messageService;
        this.rankingService = rankingService;
    }

    /**
     * 关闭到期投票并通知发起人。
     *
     * @return 本次关闭数量
     */
    public int closeExpiredVotes()
    {
        int closed = voteService.closeExpired(LocalDateTime.now());
        if (closed > 0)
        {
            LOG.info("本次关闭 {} 个到期投票", closed);
        }
        return closed;
    }

    /**
     * 健康记录到期提醒：`next_due_at` 在 7 天内的记录提醒宠物主管理员，按记录 + 日期去重。
     *
     * <p>类型覆盖 {@link PetCareTypes#SUPPORTED} 全部 8 类，展示名由 {@link PetCareTypes#labelOf} 统一提供。</p>
     */
    public int remindCareDue()
    {
        LocalDate until = LocalDate.now().plusDays(REMIND_DAYS_BEFORE);
        List<PetCareRecord> due = careRecordMapper.selectList(new LambdaQueryWrapper<PetCareRecord>()
                .isNotNull(PetCareRecord::getNextDueAt)
                .le(PetCareRecord::getNextDueAt, until)
                .orderByAsc(PetCareRecord::getNextDueAt)
                .last("LIMIT 200"));
        int sent = 0;
        for (PetCareRecord record : due)
        {
            Pet pet = petMapper.selectById(record.getPetId());
            if (pet == null || !"normal".equals(pet.getStatus()))
            {
                continue;
            }
            messageService.notify(
                    pet.getAdminUserId(),
                    "service",
                    "健康提醒",
                    pet.getName() + " 的" + label(record.getType()) + "将在 "
                            + record.getNextDueAt() + " 到期",
                    "pet",
                    pet.getId(),
                    null,
                    "care-due:" + record.getId() + ":" + record.getNextDueAt(),
                    "care-reminder");
            sent++;
        }
        return sent;
    }

    /** 生日提醒：当天生日的主管理员收到服务消息。 */
    public int remindBirthdays()
    {
        List<Pet> pets = petMapper.selectBirthdayPets(LocalDate.now());
        for (Pet pet : pets)
        {
            messageService.notify(
                    pet.getAdminUserId(),
                    "service",
                    "生日快乐",
                    "今天是 " + pet.getName() + " 的生日，去时间线记一笔吧",
                    "pet",
                    pet.getId(),
                    null,
                    "pet-birthday:" + pet.getId() + ":" + LocalDate.now(),
                    "care-reminder");
        }
        return pets.size();
    }

    /** 媒体清理：先登记过期临时文件，再重试失败任务。 */
    public int cleanupMedia()
    {
        int queued = mediaStorageService.cleanupExpiredTemporary();
        int done = mediaStorageService.retryCleanup();
        LOG.info("媒体清理：登记 {} 个过期文件，完成 {} 个物理删除", queued, done);
        return queued + done;
    }

    /**
     * 结算上一周期榜单。
     *
     * @param periodType week 或 month
     */
    public int settleRanking(String periodType)
    {
        int published = rankingService.settlePreviousPeriod(periodType);
        LOG.info("榜单结算完成：{} 个批次", published);
        return published;
    }

    /** 统计聚合占位：一期实时计算，达到容量阈值后再物化。 */
    public void aggregateStats()
    {
        LOG.debug("统计聚合任务暂为空实现（一期 Feed 与榜单实时计算）");
    }

    private String label(String type)
    {
        return PetCareTypes.labelOf(type);
    }
}
