package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.service.audit.ModerationService;
import com.ruoyi.pets.service.task.PetsTaskService;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pet-admin/moderation")
public class PetCommunityModerationController
{
    private final ModerationService moderationService;
    private final PetsTaskService taskService;

    public PetCommunityModerationController(
            ModerationService moderationService,
            PetsTaskService taskService)
    {
        this.moderationService = moderationService;
        this.taskService = taskService;
    }

    @PreAuthorize("@ss.hasPermi('pets:audit:edit')")
    @Log(title = "宠物内容审核", businessType = BusinessType.UPDATE)
    @PostMapping("/posts/{postId}/review")
    public AjaxResult review(
            @PathVariable long postId,
            @RequestBody Map<String, Object> body)
    {
        boolean approved = Boolean.TRUE.equals(body.get("approved"));
        String reason = body.get("reason") == null ? "" : body.get("reason").toString();
        moderationService.reviewPost(
                postId, SecurityUtils.getUserId(), approved, reason);
        return AjaxResult.success();
    }

    @PreAuthorize("@ss.hasPermi('pets:post:edit')")
    @Log(title = "宠物内容下架", businessType = BusinessType.UPDATE)
    @PostMapping("/posts/{postId}/take-down")
    public AjaxResult takeDown(
            @PathVariable long postId,
            @RequestBody Map<String, Object> body)
    {
        moderationService.takeDown(
                postId,
                SecurityUtils.getUserId(),
                body.get("reason") == null ? "" : body.get("reason").toString());
        return AjaxResult.success();
    }

    @PreAuthorize("@ss.hasPermi('pets:report:edit')")
    @Log(title = "宠物举报处理", businessType = BusinessType.UPDATE)
    @PostMapping("/reports/{reportId}/handle")
    public AjaxResult handleReport(
            @PathVariable long reportId,
            @RequestBody Map<String, Object> body)
    {
        moderationService.handleReport(
                reportId,
                SecurityUtils.getUserId(),
                Boolean.TRUE.equals(body.get("accepted")),
                body.get("reason") == null ? "" : body.get("reason").toString());
        return AjaxResult.success();
    }

    @PreAuthorize("@ss.hasPermi('pets:audit:edit')")
    @PostMapping("/tasks/close-votes")
    public AjaxResult closeVotes()
    {
        return AjaxResult.success(Map.of("processed", taskService.closeExpiredVotes()));
    }

    @PreAuthorize("@ss.hasPermi('pets:care:edit')")
    @PostMapping("/tasks/care-reminders")
    public AjaxResult careReminders()
    {
        return AjaxResult.success(Map.of("processed", taskService.sendCareReminders()));
    }

    @PreAuthorize("@ss.hasPermi('pets:milestone:edit')")
    @PostMapping("/tasks/birthdays")
    public AjaxResult birthdays()
    {
        return AjaxResult.success(Map.of("processed", taskService.createBirthdayMilestones()));
    }

    @PreAuthorize("@ss.hasPermi('pets:mediaCleanup:edit')")
    @PostMapping("/tasks/media-cleanup")
    public AjaxResult mediaCleanup()
    {
        int queued = taskService.queueExpiredMedia();
        int processed = taskService.retryMediaCleanup();
        return AjaxResult.success(Map.of("queued", queued, "processed", processed));
    }
}
