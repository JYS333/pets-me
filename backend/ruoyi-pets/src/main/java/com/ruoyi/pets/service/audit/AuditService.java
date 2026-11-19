package com.ruoyi.pets.service.audit;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import java.util.List;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 内容审核：写入 audit_tasks 并给出初始审核状态。
 *
 * <p>一期按配置决定是否自动放行；真实机审（微信 msgSecCheck / mediaCheckAsync）接入后，
 * 只需在 {@link #submit} 里替换机审判定，调用方拿到的审核状态语义不变。</p>
 */
@Service
public class AuditService
{
    private static final Logger LOG = LoggerFactory.getLogger(AuditService.class);

    /** 机审通过后的内容状态 */
    public static final String PUBLISHED = "published";
    /** 需要人工复核时的内容状态 */
    public static final String PENDING = "pending";

    private final AuditTaskMapper auditTaskMapper;
    private final PetsProperties properties;
    private final ContentSecurityPort contentSecurity;

    public AuditService(
            AuditTaskMapper auditTaskMapper,
            PetsProperties properties,
            ContentSecurityPort contentSecurity)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.properties = properties;
        this.contentSecurity = contentSecurity;
    }

    /**
     * 提交审核。
     *
     * @param targetType post/vote/image/profile
     * @param targetId   目标 ID
     * @param operatorId 提交人
     * @return 内容应落库的审核状态：published 或 pending
     */
    @Transactional
    public String submit(String targetType, Long targetId, Long operatorId)
    {
        return submit(targetType, targetId, operatorId, "publish", null, List.of());
    }

    /**
     * 带文本与图片的提交：先机审文本/图片，再决定内容状态。
     *
     * @param text       待检查文本，可为空
     * @param imageUrls  待异步检查的图片地址
     */
    @Transactional
    public String submit(
            String targetType,
            Long targetId,
            Long operatorId,
            String source,
            String text,
            List<String> imageUrls)
    {
        String status = submit(targetType, targetId, operatorId, source);
        if (text != null && !text.isBlank())
        {
            var result = contentSecurity.checkText(operatorId, text);
            if (result.verdict() == ContentSecurityPort.Verdict.RISKY)
            {
                recordMachineVerdict(targetType, targetId, "rejected", result.label());
                return "rejected";
            }
            if (result.verdict() == ContentSecurityPort.Verdict.REVIEW)
            {
                recordMachineVerdict(targetType, targetId, "pending", result.label());
                return PENDING;
            }
        }
        String traceId = contentSecurity.submitImages(operatorId, imageUrls);
        if (traceId != null)
        {
            recordTrace(targetType, targetId, traceId);
        }
        return status;
    }

    private void recordMachineVerdict(String targetType, Long targetId, String machineStatus, String label)
    {
        AuditTask task = auditTaskMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getTargetType, targetType)
                .eq(AuditTask::getTargetId, targetId)
                .orderByDesc(AuditTask::getId)
                .last("LIMIT 1"));
        if (task == null)
        {
            return;
        }
        task.setMachineStatus(machineStatus);
        task.setRejectReason(label);
        task.setUpdatedAt(LocalDateTime.now());
        auditTaskMapper.updateById(task);
    }

    private void recordTrace(String targetType, Long targetId, String traceId)
    {
        AuditTask task = auditTaskMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getTargetType, targetType)
                .eq(AuditTask::getTargetId, targetId)
                .orderByDesc(AuditTask::getId)
                .last("LIMIT 1"));
        if (task == null)
        {
            return;
        }
        task.setProviderTraceId(traceId);
        task.setUpdatedAt(LocalDateTime.now());
        auditTaskMapper.updateById(task);
    }

    /**
     * 带来源的提交：publish 发布、report 举报、spot_check 后台抽查。
     */
    @Transactional
    public String submit(String targetType, Long targetId, Long operatorId, String source)
    {
        String safeSource = "report".equals(source) || "spot_check".equals(source)
                ? source
                : "publish";
        boolean autoApprove = properties.getAudit().isAutoApprove();
        LocalDateTime now = LocalDateTime.now();

        AuditTask task = new AuditTask();
        task.setTargetType(targetType);
        task.setTargetId(targetId);
        task.setSource(safeSource);
        task.setMachineStatus(autoApprove ? "passed" : "pending");
        task.setHumanStatus("pending");
        task.setCreatedBy(operatorId);
        task.setUpdatedBy(operatorId);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        if (autoApprove)
        {
            task.setFinishedAt(now);
            task.setHumanStatus("approved");
        }
        auditTaskMapper.insert(task);

        if (!autoApprove)
        {
            LOG.info("内容进入人工审核队列：{} #{}", targetType, targetId);
        }
        return autoApprove ? PUBLISHED : PENDING;
    }

    /** 人工审核结果回写。 */
    @Transactional
    public void finishManual(Long auditId, long operatorId, boolean approved, String rejectReason)
    {
        AuditTask task = auditTaskMapper.selectById(auditId);
        if (task == null)
        {
            return;
        }
        task.setHumanStatus(approved ? "approved" : "rejected");
        task.setRejectReason(rejectReason);
        task.setOperatorId(operatorId);
        task.setUpdatedBy(operatorId);
        task.setUpdatedAt(LocalDateTime.now());
        task.setFinishedAt(LocalDateTime.now());
        auditTaskMapper.updateById(task);
    }
}
