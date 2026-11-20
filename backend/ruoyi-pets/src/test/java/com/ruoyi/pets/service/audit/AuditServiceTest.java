package com.ruoyi.pets.service.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.service.message.MessageService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest
{
    @Mock
    private AuditTaskMapper auditTaskMapper;
    @Mock
    private ContentSecurityPort contentSecurity;
    @Mock
    private MessageService messageService;
    @Mock
    private PostMapper postMapper;
    @Mock
    private VoteMapper voteMapper;
    @Mock
    private CommunityMutationMapper mutationMapper;
    @Mock
    private PetsProperties properties;
    @Mock
    private PetsProperties.Audit auditProperties;

    private AuditService auditService;
    private Post post;

    @BeforeEach
    void setUp()
    {
        auditService = new AuditService(
                auditTaskMapper,
                properties,
                contentSecurity,
                messageService,
                postMapper,
                voteMapper,
                mutationMapper);
        post = new Post();
        post.setId(11L);
        post.setUserId(7L);
        post.setCardType("image");
        post.setReviewStatus("pending");
    }

    @Test
    void textPassWithAutoApprovePublishesAndCreatesReviewMessage()
    {
        stubNewTask();
        when(postMapper.selectById(11L)).thenReturn(post);
        when(properties.getAudit()).thenReturn(auditProperties);
        when(auditProperties.isAutoApprove()).thenReturn(true);
        when(contentSecurity.checkText(eq(7L), eq("文案")))
                .thenReturn(ContentSecurityPort.Result.pass());

        String status = auditService.submit(
                "post", 11L, 7L, "publish", "文案", List.of());

        assertThat(status).isEqualTo("published");
        verify(mutationMapper).updatePostReviewStatus(11L, "published");
        verify(mutationMapper).adjustProfileCounters(7L, 1, 0);
        verify(messageService).notify(
                eq(7L),
                eq("system"),
                eq("内容已通过审核"),
                eq("你发布的内容已公开展示"),
                eq("post_review"),
                eq(11L),
                isNull(),
                eq("audit-result:101:published"),
                eq("audit-result"));
    }

    @Test
    void riskyTextRejectsAndCreatesReviewMessage()
    {
        stubNewTask();
        when(postMapper.selectById(11L)).thenReturn(post);
        when(contentSecurity.checkText(eq(7L), eq("风险文案")))
                .thenReturn(new ContentSecurityPort.Result(
                        ContentSecurityPort.Verdict.RISKY,
                        "msg_sec_check:risky",
                        null));

        String status = auditService.submit(
                "post", 11L, 7L, "publish", "风险文案", List.of());

        assertThat(status).isEqualTo("rejected");
        verify(mutationMapper).updatePostReviewStatus(11L, "rejected");
        verify(messageService).notify(
                eq(7L),
                eq("system"),
                eq("内容未通过审核"),
                eq("驳回原因：msg_sec_check:risky"),
                eq("post_review"),
                eq(11L),
                isNull(),
                eq("audit-result:101:rejected"),
                eq("audit-result"));
    }

    @Test
    void manualVoteReviewResolvesVoteToPostBeforeUpdating()
    {
        AuditTask task = new AuditTask();
        task.setId(5L);
        task.setTargetType("vote");
        task.setTargetId(50L);
        task.setMachineStatus("pending");
        task.setHumanStatus("pending");
        Vote vote = new Vote();
        vote.setId(50L);
        vote.setPostId(11L);
        post.setCardType("vote");
        when(auditTaskMapper.selectByIdForUpdate(5L)).thenReturn(task);
        when(voteMapper.selectById(50L)).thenReturn(vote);
        when(postMapper.selectById(11L)).thenReturn(post);

        auditService.finishManual(5L, 99L, true, "");

        verify(mutationMapper).updatePostReviewStatus(11L, "published");
        verify(messageService).notify(
                eq(7L),
                eq("system"),
                eq("内容已通过审核"),
                eq("你发布的内容已公开展示"),
                eq("vote_review"),
                eq(50L),
                isNull(),
                eq("audit-result:5:published"),
                eq("audit-result"));
    }

    @Test
    void imageCallbackPassAutoPublishesOnlyAfterAllImagesPass()
    {
        when(auditProperties.isAutoApprove()).thenReturn(true);
        AuditTask parent = new AuditTask();
        parent.setId(101L);
        parent.setTargetType("post");
        parent.setTargetId(11L);
        parent.setSource("publish");
        parent.setMachineStatus("passed");
        parent.setHumanStatus("pending");
        AuditTask imageTask = new AuditTask();
        imageTask.setId(102L);
        imageTask.setTargetType("image");
        imageTask.setTargetId(21L);
        imageTask.setParentAuditId(101L);
        imageTask.setProviderTraceId("trace-1");
        imageTask.setMachineStatus("pending");
        imageTask.setHumanStatus("pending");
        when(properties.getAudit()).thenReturn(auditProperties);
        when(postMapper.selectById(11L)).thenReturn(post);
        when(auditTaskMapper.selectLatestPublishTaskId("post", 11L)).thenReturn(101L);
        when(auditTaskMapper.selectOne(any())).thenReturn(imageTask);
        when(auditTaskMapper.selectByIdForUpdate(101L)).thenReturn(parent);
        when(auditTaskMapper.selectList(any())).thenReturn(List.of(imageTask));

        auditService.handleMediaCheck("trace-1", "pass", "image_sec_check:100");

        assertThat(imageTask.getMachineStatus()).isEqualTo("passed");
        assertThat(parent.getHumanStatus()).isEqualTo("approved");
        verify(mutationMapper).updatePostReviewStatus(11L, "published");
        verify(messageService).notify(
                eq(7L),
                eq("system"),
                eq("内容已通过审核"),
                eq("你发布的内容已公开展示"),
                eq("post_review"),
                eq(11L),
                isNull(),
                eq("audit-result:101:published"),
                eq("audit-result"));
    }

    @Test
    void lateRiskyImageCallbackOverridesPreviouslyApprovedContent()
    {
        AuditTask parent = new AuditTask();
        parent.setId(101L);
        parent.setTargetType("post");
        parent.setTargetId(11L);
        parent.setSource("publish");
        parent.setMachineStatus("passed");
        parent.setHumanStatus("approved");
        AuditTask imageTask = new AuditTask();
        imageTask.setId(102L);
        imageTask.setTargetType("image");
        imageTask.setTargetId(21L);
        imageTask.setParentAuditId(101L);
        imageTask.setProviderTraceId("trace-2");
        imageTask.setMachineStatus("pending");
        imageTask.setHumanStatus("pending");
        post.setReviewStatus("published");
        when(postMapper.selectById(11L)).thenReturn(post);
        when(auditTaskMapper.selectLatestPublishTaskId("post", 11L)).thenReturn(101L);
        when(auditTaskMapper.selectOne(any())).thenReturn(imageTask);
        when(auditTaskMapper.selectByIdForUpdate(101L)).thenReturn(parent);
        when(auditTaskMapper.selectList(any())).thenReturn(List.of(imageTask));

        auditService.handleMediaCheck("trace-2", "risky", "image_sec_check:20001");

        assertThat(parent.getHumanStatus()).isEqualTo("rejected");
        verify(mutationMapper).updatePostReviewStatus(11L, "rejected");
        verify(mutationMapper).adjustProfileCounters(7L, -1, 0);
        verify(messageService).notify(
                eq(7L),
                eq("system"),
                eq("内容未通过审核"),
                eq("驳回原因：image_sec_check:20001"),
                eq("post_review"),
                eq(11L),
                isNull(),
                eq("audit-result:101:rejected"),
                eq("audit-result"));
    }

    @Test
    void lateReviewImageCallbackReturnsPublishedContentToManualQueue()
    {
        AuditTask parent = new AuditTask();
        parent.setId(101L);
        parent.setTargetType("post");
        parent.setTargetId(11L);
        parent.setSource("publish");
        parent.setMachineStatus("passed");
        parent.setHumanStatus("approved");
        AuditTask imageTask = new AuditTask();
        imageTask.setId(102L);
        imageTask.setTargetType("image");
        imageTask.setTargetId(21L);
        imageTask.setParentAuditId(101L);
        imageTask.setProviderTraceId("trace-3");
        imageTask.setMachineStatus("pending");
        imageTask.setHumanStatus("pending");
        post.setReviewStatus("published");
        when(postMapper.selectById(11L)).thenReturn(post);
        when(auditTaskMapper.selectLatestPublishTaskId("post", 11L)).thenReturn(101L);
        when(auditTaskMapper.selectOne(any())).thenReturn(imageTask);
        when(auditTaskMapper.selectByIdForUpdate(101L)).thenReturn(parent);
        when(auditTaskMapper.selectList(any())).thenReturn(List.of(imageTask));

        auditService.handleMediaCheck("trace-3", "review", "image_sec_check:review");

        assertThat(parent.getHumanStatus()).isEqualTo("pending");
        assertThat(parent.getFinishedAt()).isNull();
        verify(mutationMapper).updatePostReviewStatus(11L, "pending");
        verify(mutationMapper).adjustProfileCounters(7L, -1, 0);
    }

    private void stubNewTask()
    {
        when(auditTaskMapper.insert(any(AuditTask.class))).thenAnswer(invocation -> {
            AuditTask task = invocation.getArgument(0);
            task.setId(101L);
            return 1;
        });
    }
}
