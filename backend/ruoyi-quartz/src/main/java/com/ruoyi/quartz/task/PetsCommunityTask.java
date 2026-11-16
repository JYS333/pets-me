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
        taskService.sendCareReminders();
    }

    public void birthdayMilestones()
    {
        taskService.createBirthdayMilestones();
    }

    public void mediaCleanup()
    {
        taskService.queueExpiredMedia();
        taskService.retryMediaCleanup();
    }
}
