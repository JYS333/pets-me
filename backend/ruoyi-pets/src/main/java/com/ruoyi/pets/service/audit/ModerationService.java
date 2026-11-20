package com.ruoyi.pets.service.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 人工审核与举报处置（管理端）。
 *
 * <p>内容状态、计数、审核任务和审核结果消息统一由 {@link AuditService} 处理，避免帖子与投票
 * 使用不同口径。</p>
 */
@Service
public class ModerationService
{
    private final AuditTaskMapper auditTaskMapper;
    private final ReportMapper reportMapper;
    private final AuditService auditService;
    private final MessageService messageService;

    public ModerationService(
            AuditTaskMapper auditTaskMapper,
            ReportMapper reportMapper,
            AuditService auditService,
            MessageService messageService)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.reportMapper = reportMapper;
        this.auditService = auditService;
        this.messageService = messageService;
    }

    public List<AuditTask> pendingTasks(int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        return auditTaskMapper.selectList(new LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getHumanStatus, "pending")
                .in(AuditTask::getTargetType, List.of("post", "vote", "profile"))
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

    @Transactional
    public void review(long auditId, long operatorId, boolean approve, String rejectReason)
    {
        auditService.finishManual(auditId, operatorId, approve, rejectReason);
    }

    /** 管理端下架：写入一条 spot_check 审核任务、记录原因并通知作者。 */
    @Transactional
    public void takeDown(long postId, long operatorId, String reason)
    {
        auditService.rejectPostId(postId, operatorId, reason, null);
    }

    @Transactional
    public void handleReport(long reportId, long operatorId, boolean accepted, String note)
    {
        Report report = reportMapper.selectById(reportId);
        if (report == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_REPORT, "举报不存在");
        }
        if (!"pending".equals(report.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_STATE_CONFLICT, "举报已处理");
        }
        if (accepted)
        {
            auditService.resolveReportAudit(
                    report.getTargetType(),
                    report.getTargetId(),
                    report.getId(),
                    operatorId,
                    true,
                    note);
        }
        else
        {
            auditService.resolveReportAudit(
                    report.getTargetType(),
                    report.getTargetId(),
                    report.getId(),
                    operatorId,
                    false,
                    note);
        }

        report.setStatus(accepted ? "accepted" : "rejected");
        report.setHandledBy(operatorId);
        report.setHandledAt(LocalDateTime.now());
        report.setUpdatedBy(operatorId);
        report.setUpdatedAt(LocalDateTime.now());
        reportMapper.updateById(report);

        messageService.notify(
                report.getReporterId(),
                "system",
                accepted ? "举报已处理" : "举报未通过",
                accepted
                        ? "你提交的举报已处理：" + note.trim()
                        : "你提交的举报经复核未通过" + noteSuffix(note),
                report.getTargetType(),
                report.getTargetId(),
                null,
                "report-handled:" + reportId);
    }

    private String noteSuffix(String note)
    {
        return note == null || note.isBlank() ? "" : "：" + note.trim();
    }
}
