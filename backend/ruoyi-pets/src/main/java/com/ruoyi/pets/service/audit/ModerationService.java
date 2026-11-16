package com.ruoyi.pets.service.audit;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ModerationService
{
    private final AuditService auditService;
    private final CommunityMutationMapper mutationMapper;
    private final PostMapper postMapper;
    private final VoteMapper voteMapper;
    private final ReportMapper reportMapper;
    private final MessageService messageService;

    public ModerationService(
            AuditService auditService,
            CommunityMutationMapper mutationMapper,
            PostMapper postMapper,
            VoteMapper voteMapper,
            ReportMapper reportMapper,
            MessageService messageService)
    {
        this.auditService = auditService;
        this.mutationMapper = mutationMapper;
        this.postMapper = postMapper;
        this.voteMapper = voteMapper;
        this.reportMapper = reportMapper;
        this.messageService = messageService;
    }

    @Transactional
    public void reviewPost(long postId, long operatorId, boolean approved, String reason)
    {
        if (approved)
        {
            auditService.approvePost(postId, operatorId);
        }
        else
        {
            auditService.rejectPost(postId, operatorId, reason);
        }
    }

    @Transactional
    public void takeDown(long postId, long operatorId, String reason)
    {
        if (reason == null || reason.isBlank())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "请填写下架原因");
        }
        Post post = requirePost(postId);
        mutationMapper.updatePostReviewStatus(postId, "offline");
        messageService.create(
                post.getUserId(),
                "system",
                "内容已下架",
                reason,
                "{\"type\":\"offline\",\"postId\":\"" + postId + "\"}",
                "offline:" + postId + ":" + reason.hashCode());
    }

    @Transactional
    public void handleReport(
            long reportId,
            long operatorId,
            boolean accepted,
            String reason)
    {
        Report report = reportMapper.selectById(reportId);
        if (report == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "举报不存在");
        }
        if (!"pending".equals(report.getStatus()))
        {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        report.setStatus(accepted ? "accepted" : "rejected");
        report.setHandledBy(operatorId);
        report.setHandledAt(now);
        report.setUpdatedAt(now);
        reportMapper.updateById(report);
        if (!accepted)
        {
            return;
        }
        long postId = report.getTargetId();
        if ("vote".equals(report.getTargetType()))
        {
            Vote vote = voteMapper.selectById(report.getTargetId());
            if (vote == null)
            {
                return;
            }
            postId = vote.getPostId();
        }
        Post post = postMapper.selectById(postId);
        if (post == null)
        {
            return;
        }
        mutationMapper.updatePostReviewStatus(postId, "offline");
        messageService.create(
                post.getUserId(),
                "system",
                "举报处理结果",
                reason == null || reason.isBlank() ? "内容经复核后已下架。" : reason,
                "{\"type\":\"report\",\"postId\":\"" + postId
                        + "\",\"reportId\":\"" + reportId + "\"}",
                "report:" + reportId + ":accepted");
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
}
