package com.ruoyi.pets.service.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 人工审核与举报处置（管理端）。
 *
 * <p>驳回或下架统一落 review_status=rejected，并在 audit_tasks.reject_reason 记录原因；
 * 人工驳回必须填写原因，同时发站内系统消息通知作者。</p>
 */
@Service
public class ModerationService
{
    private final AuditTaskMapper auditTaskMapper;
    private final ReportMapper reportMapper;
    private final PostMapper postMapper;
    private final CommunityMutationMapper mutationMapper;
    private final AuditService auditService;
    private final MessageService messageService;

    public ModerationService(
            AuditTaskMapper auditTaskMapper,
            ReportMapper reportMapper,
            PostMapper postMapper,
            CommunityMutationMapper mutationMapper,
            AuditService auditService,
            MessageService messageService)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.reportMapper = reportMapper;
        this.postMapper = postMapper;
        this.mutationMapper = mutationMapper;
        this.auditService = auditService;
        this.messageService = messageService;
    }

    public List<AuditTask> pendingTasks(int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        return auditTaskMapper.selectList(new LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getHumanStatus, "pending")
                .orderByAsc(AuditTask::getId)
                .last("LIMIT " + safeSize + " OFFSET " + (safePage - 1) * safeSize));
    }

    public List<Report> pendingReports(int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        return reportMapper.selectList(new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, "pending")
                .orderByAsc(Report::getId)
                .last("LIMIT " + safeSize + " OFFSET " + (safePage - 1) * safeSize));
    }

    /**
     * 审核通过或驳回。
     *
     * @param approve      是否通过
     * @param rejectReason 驳回原因，驳回时必填
     */
    @Transactional
    public void review(long auditId, long operatorId, boolean approve, String rejectReason)
    {
        AuditTask task = auditTaskMapper.selectById(auditId);
        if (task == null)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "审核任务不存在");
        }
        if (!approve && (rejectReason == null || rejectReason.isBlank()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "驳回必须填写原因");
        }
        auditService.finishManual(auditId, operatorId, approve, rejectReason);

        if ("post".equals(task.getTargetType()))
        {
            applyPostStatus(task.getTargetId(), approve ? "published" : "rejected", operatorId);
            notifyAuthor(task.getTargetId(), approve, rejectReason);
        }
        else if ("vote".equals(task.getTargetType()))
        {
            var vote = postMapper.selectById(task.getTargetId());
            if (vote != null)
            {
                applyPostStatus(vote.getId(), approve ? "published" : "rejected", operatorId);
                notifyAuthor(vote.getId(), approve, rejectReason);
            }
        }
    }

    /** 管理端下架：直接置 rejected 并记录原因。 */
    @Transactional
    public void takeDown(long postId, long operatorId, String reason)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在");
        }
        mutationMapper.updatePostReviewStatus(postId, "rejected");
        notifyAuthor(postId, false, reason);
    }

    @Transactional
    public void handleReport(long reportId, long operatorId, boolean accepted, String note)
    {
        Report report = reportMapper.selectById(reportId);
        if (report == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报不存在");
        }
        report.setStatus(accepted ? "accepted" : "rejected");
        report.setHandledBy(operatorId);
        report.setHandledAt(LocalDateTime.now());
        report.setUpdatedBy(operatorId);
        report.setUpdatedAt(LocalDateTime.now());
        reportMapper.updateById(report);

        if (accepted)
        {
            if ("post".equals(report.getTargetType()))
            {
                mutationMapper.updatePostReviewStatus(report.getTargetId(), "rejected");
            }
            messageService.notify(
                    report.getReporterId(),
                    "system",
                    "举报已处理",
                    "你提交的举报已处理：" + (note == null ? "内容已下架" : note),
                    report.getTargetType(),
                    report.getTargetId(),
                    null,
                    "report-handled:" + reportId);
        }
    }

    private void applyPostStatus(long postId, String status, long operatorId)
    {
        mutationMapper.updatePostReviewStatus(postId, status);
        if ("published".equals(status))
        {
            Post post = postMapper.selectById(postId);
            if (post != null)
            {
                mutationMapper.adjustProfileCounters(post.getUserId(), 1,
                        "vote".equals(post.getCardType()) ? 1 : 0);
            }
        }
    }

    private void notifyAuthor(long postId, boolean approved, String rejectReason)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            return;
        }
        messageService.notify(
                post.getUserId(),
                "system",
                approved ? "内容已通过审核" : "内容未通过审核",
                approved ? "你发布的内容已公开展示" : "驳回原因：" + (rejectReason == null ? "" : rejectReason),
                "post",
                postId,
                null,
                "audit-result:" + postId + ":" + (approved ? "ok" : "reject"),
                "audit-result");
    }
}
