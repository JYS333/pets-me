package com.ruoyi.pets.service.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService
{
    private final AuditTaskMapper auditTaskMapper;
    private final PostMapper postMapper;
    private final CommunityMutationMapper mutationMapper;
    private final MessageService messageService;
    private final PetsProperties properties;

    public AuditService(
            AuditTaskMapper auditTaskMapper,
            PostMapper postMapper,
            CommunityMutationMapper mutationMapper,
            MessageService messageService,
            PetsProperties properties)
    {
        this.auditTaskMapper = auditTaskMapper;
        this.postMapper = postMapper;
        this.mutationMapper = mutationMapper;
        this.messageService = messageService;
        this.properties = properties;
    }

    public AuditTask createPostTask(long postId)
    {
        AuditTask task = new AuditTask();
        task.setTargetType("post");
        task.setTargetId(postId);
        task.setMachineStatus("pending");
        task.setHumanStatus("pending");
        task.setCreatedAt(LocalDateTime.now());
        auditTaskMapper.insert(task);
        return task;
    }

    public boolean shouldAutoApprove()
    {
        return properties.getAudit().isAutoApprove();
    }

    @Transactional
    public void approvePost(long postId, Long operatorId)
    {
        Post post = requirePost(postId);
        boolean wasOnline = "online".equals(post.getReviewStatus());
        auditTaskMapper.update(null, new LambdaUpdateWrapper<AuditTask>()
                .eq(AuditTask::getTargetType, "post")
                .eq(AuditTask::getTargetId, postId)
                .eq(AuditTask::getHumanStatus, "pending")
                .set(AuditTask::getMachineStatus, "passed")
                .set(AuditTask::getHumanStatus, "approved")
                .set(AuditTask::getOperatorId, operatorId)
                .set(AuditTask::getFinishedAt, LocalDateTime.now()));
        mutationMapper.updatePostReviewStatus(postId, "online");
        if (!wasOnline)
        {
            incrementProfileCounters(post);
        }
        messageService.create(
                post.getUserId(),
                "system",
                "内容审核通过",
                "你的内容已通过审核并公开展示。",
                "{\"type\":\"audit\",\"postId\":\"" + postId + "\"}",
                "audit:" + postId + ":approved");
    }

    @Transactional
    public void rejectPost(long postId, Long operatorId, String reason)
    {
        if (reason == null || reason.isBlank())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "请填写驳回原因");
        }
        Post post = requirePost(postId);
        auditTaskMapper.update(null, new LambdaUpdateWrapper<AuditTask>()
                .eq(AuditTask::getTargetType, "post")
                .eq(AuditTask::getTargetId, postId)
                .set(AuditTask::getMachineStatus, "rejected")
                .set(AuditTask::getHumanStatus, "rejected")
                .set(AuditTask::getRejectReason, reason)
                .set(AuditTask::getOperatorId, operatorId)
                .set(AuditTask::getFinishedAt, LocalDateTime.now()));
        mutationMapper.updatePostReviewStatus(postId, "rejected");
        messageService.create(
                post.getUserId(),
                "system",
                "内容审核未通过",
                reason,
                "{\"type\":\"audit\",\"postId\":\"" + postId + "\"}",
                "audit:" + postId + ":rejected:" + reason.hashCode());
    }

    public void autoApprove(long postId)
    {
        if (shouldAutoApprove())
        {
            approvePost(postId, null);
        }
    }

    private Post requirePost(long postId)
    {
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POST_NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    private void incrementProfileCounters(Post post)
    {
        int voteDelta = "vote".equals(post.getCardType()) ? 1 : 0;
        mutationMapper.adjustProfileCounters(post.getUserId(), 1, voteDelta);
    }
}
