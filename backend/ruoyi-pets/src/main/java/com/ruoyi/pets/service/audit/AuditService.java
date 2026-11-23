package com.ruoyi.pets.service.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 内容审核：文本同步机审、图片异步机审、人工审核兜底和审核结果通知。
 *
 * <p>内容主任务保存最终结论；每张图片有一条指向主任务的 image 子任务，微信回调按 traceId
 * 更新子任务后汇总回主任务。审核通过、驳回都统一写入系统站内消息。</p>
 */
@Service
public class AuditService
{
    private static final Logger LOG = LoggerFactory.getLogger(AuditService.class);

    public static final String PUBLISHED = "published";
    public static final String PENDING = "pending";
    public static final String REJECTED = "rejected";

    private static final String MACHINE_PENDING = "pending";
    private static final String MACHINE_PASSED = "passed";
    private static final String MACHINE_REJECTED = "rejected";
    private static final String MACHINE_ERROR = "error";
    private static final String HUMAN_PENDING = "pending";
    private static final String HUMAN_APPROVED = "approved";
    private static final String HUMAN_REJECTED = "rejected";

    private final AuditTaskMapper auditTaskMapper;
    private final PetsProperties properties;
    private final ContentSecurityPort contentSecurity;
    private final MessageService messageService;
    private final PostMapper postMapper;
    private final VoteMapper voteMapper;
    private final CommunityMutationMapper mutationMapper;

    public AuditService(
            AuditTaskMapper auditTaskMapper,
            PetsProperties properties,
            ContentSecurityPort contentSecurity,
            MessageService messageService,
            PostMapper postMapper,
            VoteMapper voteMapper,
            CommunityMutationMapper mutationMapper)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.properties = properties;
        this.contentSecurity = contentSecurity;
        this.messageService = messageService;
        this.postMapper = postMapper;
        this.voteMapper = voteMapper;
        this.mutationMapper = mutationMapper;
    }

    /** 无文本、无图片的兼容入口。 */
    @Transactional
    public String submit(String targetType, Long targetId, Long operatorId)
    {
        return submit(targetType, targetId, operatorId, "publish", null, List.of());
    }

    /**
     * 提交内容审核。
     *
     * @param targetType post/vote
     * @param targetId   帖子 ID 或投票 ID
     * @param text       文案，包含帖子正文或投票问题与选项
     * @param images     待异步机审的全部图片
     * @return published/pending/rejected
     */
    @Transactional
    public String submit(
            String targetType,
            Long targetId,
            Long operatorId,
            String source,
            String text,
            List<ContentSecurityPort.ImageAsset> images)
    {
        requireContent(targetType, targetId);
        AuditTask task = newTask(targetType, targetId, operatorId, source);
        auditTaskMapper.insert(task);

        ContentSecurityPort.Verdict textVerdict = ContentSecurityPort.Verdict.PASS;
        String textLabel = null;
        if (text != null && !text.isBlank())
        {
            ContentSecurityPort.Result result = contentSecurity.checkText(operatorId, text);
            textVerdict = result.verdict();
            textLabel = result.label();
        }
        if (textVerdict == ContentSecurityPort.Verdict.RISKY)
        {
            finishAutoReject(task, label(textLabel, "msg_sec_check:risky"));
            return REJECTED;
        }
        if (textVerdict == ContentSecurityPort.Verdict.REVIEW)
        {
            task.setMachineStatus(MACHINE_PENDING);
            task.setRejectReason(label(textLabel, "msg_sec_check:review"));
            updateTask(task);
        }
        else
        {
            task.setMachineStatus(MACHINE_PASSED);
            updateTask(task);
        }

        List<ContentSecurityPort.ImageCheckResult> imageChecks = images == null || images.isEmpty()
                ? List.of()
                : contentSecurity.submitImages(operatorId, images);
        for (ContentSecurityPort.ImageCheckResult check : imageChecks)
        {
            createImageTask(task, operatorId, check);
        }

        boolean imagesPending = !imageChecks.isEmpty();
        if (!imagesPending && textVerdict == ContentSecurityPort.Verdict.PASS
                && properties.getAudit().isAutoApprove())
        {
            finishAutoPass(task);
            return PUBLISHED;
        }

        applyContentStatus(targetType, targetId, PENDING);
        LOG.info("内容进入{}：{} #{}", imagesPending ? "图片机审/人工复核" : "人工审核队列",
                targetType, targetId);
        return PENDING;
    }

    /** 举报任务只进入人工队列，不对已公开内容重复执行文本和图片机审。 */
    @Transactional
    public Long submitReport(String targetType, Long targetId, Long reporterId, Long reportId)
    {
        requireContent(targetType, targetId);
        AuditTask task = newTask(targetType, targetId, reporterId, "report");
        task.setMachineStatus(MACHINE_PASSED);
        task.setReportId(reportId);
        auditTaskMapper.insert(task);
        return task.getId();
    }

    /**
     * 微信图片审核回调。相同 traceId 重放时只更新子任务，不会重复发消息。
     */
    @Transactional
    public void handleMediaCheck(String traceId, String suggest, String detail)
    {
        AuditTask imageTask = auditTaskMapper.selectOne(new LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getProviderTraceId, traceId)
                .eq(AuditTask::getTargetType, "image")
                .orderByDesc(AuditTask::getId)
                .last("LIMIT 1"));
        if (imageTask == null)
        {
            LOG.warn("收到未知图片审核回调 traceId={}", traceId);
            return;
        }

        String verdict = normalizeSuggestion(suggest);
        imageTask.setMachineStatus(verdict);
        imageTask.setRejectReason(detail);
        imageTask.setUpdatedAt(LocalDateTime.now());
        if (MACHINE_PASSED.equals(verdict) || MACHINE_REJECTED.equals(verdict))
        {
            imageTask.setFinishedAt(LocalDateTime.now());
        }
        auditTaskMapper.updateById(imageTask);

        AuditTask parent = imageTask.getParentAuditId() == null
                ? null
                : auditTaskMapper.selectByIdForUpdate(imageTask.getParentAuditId());
        if (parent == null)
        {
            LOG.warn("图片审核子任务缺少主任务 parentAuditId={}", imageTask.getId());
            return;
        }
        if ("publish".equals(parent.getSource()) && !isLatestPublishTask(parent))
        {
            LOG.info("忽略已失效审核轮次的图片回调：auditId={} traceId={}",
                    parent.getId(), traceId);
            return;
        }
        List<AuditTask> imageTasks = auditTaskMapper.selectList(new LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getParentAuditId, parent.getId())
                .eq(AuditTask::getTargetType, "image"));
        boolean rejected = imageTasks.stream()
                .anyMatch(item -> MACHINE_REJECTED.equals(item.getMachineStatus()));
        if (rejected)
        {
            String reason = imageTasks.stream()
                    .filter(item -> MACHINE_REJECTED.equals(item.getMachineStatus()))
                    .map(AuditTask::getRejectReason)
                    .filter(value -> value != null && !value.isBlank())
                    .findFirst()
                    .orElse("image_sec_check:risky");
            if (!HUMAN_REJECTED.equals(parent.getHumanStatus()))
            {
                // 图片结果可能晚于人工通过；风险结果必须覆盖已发布状态。
                finishAutoReject(parent, reason);
            }
            return;
        }

        boolean imageReviewRequired = imageTasks.stream()
                .anyMatch(item -> MACHINE_PENDING.equals(item.getMachineStatus())
                        || MACHINE_ERROR.equals(item.getMachineStatus()));
        if (!HUMAN_PENDING.equals(parent.getHumanStatus()))
        {
            if (imageReviewRequired && HUMAN_APPROVED.equals(parent.getHumanStatus()))
            {
                // 迟到的人工复核/失败结果也必须先把已公开内容撤回到待审核。
                parent.setHumanStatus(HUMAN_PENDING);
                parent.setMachineStatus(MACHINE_PENDING);
                parent.setRejectReason(imageTask.getRejectReason());
                parent.setFinishedAt(null);
                parent.setUpdatedAt(LocalDateTime.now());
                persistFinalState(parent);
                applyContentStatus(parent.getTargetType(), parent.getTargetId(), PENDING);
            }
            return;
        }
        boolean allPassed = !imageTasks.isEmpty() && imageTasks.stream()
                .allMatch(item -> MACHINE_PASSED.equals(item.getMachineStatus()));
        if (allPassed && MACHINE_PASSED.equals(parent.getMachineStatus())
                && properties.getAudit().isAutoApprove())
        {
            finishAutoPass(parent);
        }
    }

    /**
     * 人工审核结果回写。重复提交相同结论幂等，冲突结论返回状态错误。
     */
    @Transactional
    public void finishManual(Long auditId, long operatorId, boolean approved, String rejectReason)
    {
        AuditTask task = auditTaskMapper.selectByIdForUpdate(auditId);
        if (task == null)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "审核任务不存在");
        }
        if ("image".equals(task.getTargetType()) && task.getParentAuditId() != null)
        {
            task = auditTaskMapper.selectByIdForUpdate(task.getParentAuditId());
        }
        if (task == null)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "内容审核主任务不存在");
        }
        String targetStatus = approved ? HUMAN_APPROVED : HUMAN_REJECTED;
        if (targetStatus.equals(task.getHumanStatus()))
        {
            return;
        }
        if (!HUMAN_PENDING.equals(task.getHumanStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_STATE_CONFLICT, "审核任务已结束");
        }
        String normalizedReason = approved ? null : normalizeReason(rejectReason, "驳回必须填写原因");

        LocalDateTime now = LocalDateTime.now();
        task.setHumanStatus(targetStatus);
        task.setMachineStatus(approved ? MACHINE_PASSED : MACHINE_REJECTED);
        task.setRejectReason(normalizedReason);
        task.setOperatorId(operatorId);
        task.setUpdatedBy(operatorId);
        task.setUpdatedAt(now);
        task.setFinishedAt(now);
        persistFinalState(task);

        applyContentStatus(task.getTargetType(), task.getTargetId(),
                approved ? PUBLISHED : REJECTED);
        notifyReviewResult(task, approved, task.getRejectReason());
    }

    /** 后台下架或举报受理：记录一条 spot_check 审核任务并发送审核结果消息。 */
    @Transactional
    public void rejectWithAudit(
            String targetType,
            Long targetId,
            long operatorId,
            String reason,
            Long reportId)
    {
        String normalizedReason = normalizeReason(reason, "下架必须填写原因");
        AuditTask task = newTask(targetType, targetId, operatorId, "spot_check");
        task.setMachineStatus(MACHINE_PASSED);
        task.setReportId(reportId);
        auditTaskMapper.insert(task);
        finishManual(task.getId(), operatorId, false, normalizedReason);
    }

    /** 管理端按帖子 ID 下架；投票载体自动转换为 vote_review 目标。 */
    @Transactional
    public void rejectPostId(long postId, long operatorId, String reason, Long reportId)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在");
        }
        if ("vote".equals(post.getCardType()))
        {
            Vote vote = voteMapper.selectOne(new LambdaQueryWrapper<Vote>()
                    .eq(Vote::getPostId, postId)
                    .last("LIMIT 1"));
            if (vote == null)
            {
                throw new PetsBusinessException(PetsErrorCode.VOTE_NOT_FOUND, "投票不存在");
            }
            rejectWithAudit("vote", vote.getId(), operatorId, reason, reportId);
            return;
        }
        rejectWithAudit("post", postId, operatorId, reason, reportId);
    }

    /**
     * 举报处置收敛审核任务：受理时复用原举报任务驳回内容；不受理时关闭原任务但不影响内容。
     */
    @Transactional
    public void resolveReportAudit(
            String targetType,
            Long targetId,
            Long reportId,
            long operatorId,
            boolean accepted,
            String note)
    {
        AuditTask reportTask = auditTaskMapper.selectOne(new LambdaQueryWrapper<AuditTask>()
                .eq(AuditTask::getReportId, reportId)
                .eq(AuditTask::getSource, "report")
                .orderByDesc(AuditTask::getId)
                .last("LIMIT 1"));
        if (accepted)
        {
            if (reportTask != null && HUMAN_PENDING.equals(reportTask.getHumanStatus()))
            {
                finishManual(reportTask.getId(), operatorId, false, note);
            }
            else
            {
                rejectWithAudit(targetType, targetId, operatorId, note, reportId);
            }
            return;
        }
        if (reportTask != null && HUMAN_PENDING.equals(reportTask.getHumanStatus()))
        {
            LocalDateTime now = LocalDateTime.now();
            reportTask.setMachineStatus(MACHINE_PASSED);
            reportTask.setHumanStatus(HUMAN_APPROVED);
            reportTask.setRejectReason(null);
            reportTask.setOperatorId(operatorId);
            reportTask.setUpdatedBy(operatorId);
            reportTask.setUpdatedAt(now);
            reportTask.setFinishedAt(now);
            persistFinalState(reportTask);
        }
    }

    private AuditTask newTask(String targetType, Long targetId, Long operatorId, String source)
    {
        String safeSource = "report".equals(source) || "spot_check".equals(source)
                ? source
                : "publish";
        LocalDateTime now = LocalDateTime.now();
        AuditTask task = new AuditTask();
        task.setTargetType(targetType);
        task.setTargetId(targetId);
        task.setSource(safeSource);
        task.setMachineStatus(MACHINE_PENDING);
        task.setHumanStatus(HUMAN_PENDING);
        task.setCreatedBy(operatorId);
        task.setUpdatedBy(operatorId);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        return task;
    }

    private void createImageTask(
            AuditTask parent,
            Long operatorId,
            ContentSecurityPort.ImageCheckResult check)
    {
        LocalDateTime now = LocalDateTime.now();
        AuditTask task = new AuditTask();
        task.setTargetType("image");
        task.setTargetId(check.fileId());
        task.setSource("publish");
        task.setMachineStatus(check.traceId() == null ? MACHINE_ERROR : MACHINE_PENDING);
        task.setHumanStatus(HUMAN_PENDING);
        task.setProviderTraceId(check.traceId());
        task.setParentAuditId(parent.getId());
        task.setRejectReason(check.error());
        task.setCreatedBy(operatorId);
        task.setUpdatedBy(operatorId);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        if (MACHINE_ERROR.equals(task.getMachineStatus()))
        {
            task.setFinishedAt(now);
        }
        auditTaskMapper.insert(task);
    }

    private void finishAutoPass(AuditTask task)
    {
        LocalDateTime now = LocalDateTime.now();
        task.setMachineStatus(MACHINE_PASSED);
        task.setHumanStatus(HUMAN_APPROVED);
        task.setRejectReason(null);
        task.setUpdatedAt(now);
        task.setFinishedAt(now);
        persistFinalState(task);
        applyContentStatus(task.getTargetType(), task.getTargetId(), PUBLISHED);
        notifyReviewResult(task, true, null);
    }

    private void finishAutoReject(AuditTask task, String reason)
    {
        LocalDateTime now = LocalDateTime.now();
        task.setMachineStatus(MACHINE_REJECTED);
        task.setHumanStatus(HUMAN_REJECTED);
        task.setRejectReason(reason);
        task.setUpdatedAt(now);
        task.setFinishedAt(now);
        persistFinalState(task);
        applyContentStatus(task.getTargetType(), task.getTargetId(), REJECTED);
        notifyReviewResult(task, false, reason);
    }

    private void notifyReviewResult(AuditTask task, boolean approved, String rejectReason)
    {
        Post post = resolvePost(task.getTargetType(), task.getTargetId());
        if (post == null)
        {
            return;
        }
        String messageTarget = "vote".equals(task.getTargetType()) ? "vote_review" : "post_review";
        String body = approved
                ? "你发布的内容已公开展示"
                : "驳回原因：" + (rejectReason == null ? "" : rejectReason);
        messageService.notify(
                post.getUserId(),
                "system",
                approved ? "内容已通过审核" : "内容未通过审核",
                body,
                messageTarget,
                task.getTargetId(),
                null,
                "audit-result:" + task.getId() + ":" + (approved ? PUBLISHED : REJECTED),
                "audit-result");
    }

    private void applyContentStatus(String targetType, Long targetId, String status)
    {
        Post post = resolvePost(targetType, targetId);
        if (post == null)
        {
            return;
        }
        String previous = post.getReviewStatus();
        if (status.equals(previous))
        {
            return;
        }
        mutationMapper.updatePostReviewStatus(post.getId(), status);
        boolean wasPublished = PUBLISHED.equals(previous);
        boolean nowPublished = PUBLISHED.equals(status);
        if (wasPublished != nowPublished && post.getUserId() != null)
        {
            int delta = nowPublished ? 1 : -1;
            boolean isVote = "vote".equals(post.getCardType());
            mutationMapper.adjustProfileCounters(
                    post.getUserId(),
                    isVote ? 0 : delta,
                    isVote ? delta : 0);
        }
    }

    private Post resolvePost(String targetType, Long targetId)
    {
        if ("post".equals(targetType))
        {
            return postMapper.selectById(targetId);
        }
        if ("vote".equals(targetType))
        {
            Vote vote = voteMapper.selectById(targetId);
            return vote == null ? null : postMapper.selectById(vote.getPostId());
        }
        return null;
    }

    private void requireContent(String targetType, Long targetId)
    {
        if (!"post".equals(targetType) && !"vote".equals(targetType))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "审核目标类型非法");
        }
        if (resolvePost(targetType, targetId) == null)
        {
            throw new PetsBusinessException(PetsErrorCode.CONTENT_UNAVAILABLE, "待审核内容不存在");
        }
    }

    private void updateTask(AuditTask task)
    {
        task.setUpdatedAt(LocalDateTime.now());
        auditTaskMapper.updateById(task);
    }

    private void persistFinalState(AuditTask task)
    {
        auditTaskMapper.updateFinalState(task);
    }

    private boolean isLatestPublishTask(AuditTask task)
    {
        Long latestId = auditTaskMapper.selectLatestPublishTaskId(
                task.getTargetType(), task.getTargetId());
        return latestId != null && latestId.equals(task.getId());
    }

    private String normalizeSuggestion(String suggest)
    {
        String value = suggest == null ? "" : suggest.toLowerCase(Locale.ROOT);
        return switch (value)
        {
            case "pass" -> MACHINE_PASSED;
            case "risky" -> MACHINE_REJECTED;
            case "review" -> MACHINE_PENDING;
            default -> MACHINE_ERROR;
        };
    }

    private String label(String value, String fallback)
    {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String normalizeReason(String value, String blankMessage)
    {
        if (value == null || value.isBlank())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, blankMessage);
        }
        String trimmed = value.trim();
        if (trimmed.length() > 500)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "审核原因最多 500 字");
        }
        return trimmed;
    }
}
