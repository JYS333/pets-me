package com.ruoyi.pets.service.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.PolicyCommand;
import com.ruoyi.pets.domain.entity.PmPolicy;
import com.ruoyi.pets.domain.result.PolicyResponses.AdminPolicy;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicyDetail;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicySummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmPolicyMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PolicyServiceTest
{
    private PmPolicyMapper policyMapper;
    private PolicyService service;

    @BeforeEach
    void setUp()
    {
        policyMapper = mock(PmPolicyMapper.class);
        service = new PolicyService(policyMapper);
    }

    @Test
    void listPublicMapsEnabledRows()
    {
        when(policyMapper.selectList(any())).thenReturn(List.of(
                policy(1L, "privacy", "隐私协议", true, 0),
                policy(2L, "disclaimer", "免责声明", true, 2)));

        List<PolicySummary> rows = service.listPublic();

        assertThat(rows).extracting(PolicySummary::keyword).containsExactly("privacy", "disclaimer");
        assertThat(rows.get(1).sortOrder()).isEqualTo(2);
    }

    @Test
    void getPublicSanitizesScriptsAndEventHandlers()
    {
        PmPolicy row = policy(1L, "privacy", "隐私协议", true, 0);
        row.setContent("<p onclick=\"steal()\">正文</p><script>alert(1)</script>"
                + "<a href=\"javascript:alert(1)\">点</a>");
        when(policyMapper.selectOne(any())).thenReturn(row);

        PolicyDetail detail = service.getPublic("PRIVACY");

        assertThat(detail.keyword()).isEqualTo("privacy");
        assertThat(detail.content()).contains("<p>正文</p>");
        assertThat(detail.content()).doesNotContain("onclick");
        assertThat(detail.content()).doesNotContain("<script");
        assertThat(detail.content()).doesNotContain("javascript:");
    }

    @Test
    void getPublicTreatsMissingOrDisabledPolicyAsNotFound()
    {
        when(policyMapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.getPublic("privacy"))
                .isInstanceOf(PetsBusinessException.class)
                .extracting(error -> ((PetsBusinessException) error).getCode())
                .isEqualTo(PetsErrorCode.POLICY_NOT_FOUND);

        PmPolicy disabled = policy(3L, "disclaimer", "免责声明", false, 2);
        when(policyMapper.selectOne(any())).thenReturn(disabled);
        assertThatThrownBy(() -> service.getPublic("disclaimer"))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("协议暂未收录");

        assertThatThrownBy(() -> service.getPublic("Not_A_Keyword"))
                .isInstanceOf(PetsBusinessException.class)
                .extracting(error -> ((PetsBusinessException) error).getCode())
                .isEqualTo(PetsErrorCode.POLICY_NOT_FOUND);
    }

    @Test
    void createSanitizesContentAndRejectsDuplicates()
    {
        when(policyMapper.selectOne(any())).thenReturn(null);

        AdminPolicy created = service.create(
                new PolicyCommand("return-refund", "退换货规则",
                        "<p>正文</p><script>alert(1)</script>", true, 5, "运营补充"),
                9L);

        ArgumentCaptor<PmPolicy> captor = ArgumentCaptor.forClass(PmPolicy.class);
        verify(policyMapper).insert(captor.capture());
        PmPolicy stored = captor.getValue();
        assertThat(stored.getKeyword()).isEqualTo("return-refund");
        assertThat(stored.getContent()).doesNotContain("<script");
        assertThat(stored.getCreatedBy()).isEqualTo(9L);
        assertThat(created.enabled()).isTrue();

        when(policyMapper.selectOne(any())).thenReturn(policy(1L, "privacy", "隐私协议", true, 0));
        assertThatThrownBy(() -> service.create(
                new PolicyCommand("privacy", "隐私协议", "<p>重复</p>", true, 0, null), 9L))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("协议关键字已存在");
    }

    @Test
    void createRejectsEmptyContentAndIllegalKeyword()
    {
        assertThatThrownBy(() -> service.create(
                new PolicyCommand("Bad_Keyword", "标题", "<p>正文</p>", true, 0, null), 9L))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("协议关键字只能是");

        assertThatThrownBy(() -> service.create(
                new PolicyCommand("return-refund", "标题", "<p>  </p>", true, 0, null), 9L))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("协议正文不能为空");
        verify(policyMapper, never()).insert(any(PmPolicy.class));
    }

    @Test
    void updateForbidsKeywordChangeAndPrivacyDisable()
    {
        PmPolicy privacy = policy(1L, "privacy", "隐私协议", true, 0);
        when(policyMapper.selectOne(any())).thenReturn(privacy);

        assertThatThrownBy(() -> service.update("privacy",
                new PolicyCommand("privacy-v2", "隐私协议", "<p>正文</p>", true, 0, null), 9L))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("协议关键字不可修改");

        assertThatThrownBy(() -> service.update("privacy",
                new PolicyCommand(null, "隐私协议", "<p>正文</p>", false, 0, null), 9L))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("用户隐私协议必须保持启用");

        AdminPolicy updated = service.update("privacy",
                new PolicyCommand(null, "PetsMe用户隐私协议", "<p>正式正文</p>", true, 0, null), 9L);
        assertThat(updated.title()).isEqualTo("PetsMe用户隐私协议");
        assertThat(updated.content()).isEqualTo("<p>正式正文</p>");
        assertThat(updated.updatedAt()).isNotNull();
    }

    @Test
    void removeProtectsPrivacyPolicy()
    {
        when(policyMapper.selectOne(any())).thenReturn(policy(1L, "privacy", "隐私协议", true, 0));

        assertThatThrownBy(() -> service.remove("privacy"))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("不允许删除");
        verify(policyMapper, never()).deleteById(any(Long.class));

        when(policyMapper.selectOne(any())).thenReturn(policy(2L, "disclaimer", "免责声明", true, 2));
        service.remove("disclaimer");
        verify(policyMapper).deleteById(2L);
    }

    private PmPolicy policy(long id, String keyword, String title, boolean enabled, int sortOrder)
    {
        PmPolicy policy = new PmPolicy();
        policy.setId(id);
        policy.setKeyword(keyword);
        policy.setTitle(title);
        policy.setContent("<p>" + title + "正文</p>");
        policy.setEnabled(enabled);
        policy.setSortOrder(sortOrder);
        policy.setRemark("");
        policy.setCreatedAt(LocalDateTime.now());
        policy.setUpdatedAt(LocalDateTime.now());
        return policy;
    }
}
