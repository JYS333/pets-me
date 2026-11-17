package com.ruoyi.quartz.task;

import com.ruoyi.pets.service.task.PetsTaskService;
import org.springframework.stereotype.Component;

/**
 * 宠物社区 Quartz 调度入口，业务幂等由领域服务保证。
 */
@Component("petsCommunityTask")
public class PetsCommunityTask
{
    private final PetsTaskService taskService;

    public PetsCommunityTask(PetsTaskService taskService)
    {
        this.taskService = taskService;
    }

    public void closeVotes()
    {
        taskService.closeExpiredVotes();
    }

    public void careReminders()
    {
        taskService.remindCareDue();
    }

    public void birthdayReminders()
    {
        taskService.remindBirthdays();
    }

    public void mediaCleanup()
    {
        taskService.cleanupMedia();
    }

    public void aggregateStats()
    {
        taskService.aggregateStats();
    }

    public void settleWeeklyRanking()
    {
        taskService.settleRanking("week");
    }

    public void settleMonthlyRanking()
    {
        taskService.settleRanking("month");
    }
}
