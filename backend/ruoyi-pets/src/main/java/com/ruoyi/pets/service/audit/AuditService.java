package com.ruoyi.pets.service.audit;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.mapper.AuditTaskMapper;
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

    public AuditService(AuditTaskMapper auditTaskMapper, PetsProperties properties)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.properties = properties;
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
        return submit(targetType, targetId, operatorId, "publish");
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
