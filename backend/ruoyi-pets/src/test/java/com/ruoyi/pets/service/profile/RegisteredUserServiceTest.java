package com.ruoyi.pets.service.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.PmUserStatusLog;
import com.ruoyi.pets.domain.query.RegisteredUserRow;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.domain.result.UserStatusLogView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmUserStatusLogMapper;
import com.ruoyi.pets.mapper.RegisteredUserQueryMapper;
import com.ruoyi.pets.security.PhoneCryptoService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RegisteredUserServiceTest
{
    private RegisteredUserQueryMapper queryMapper;
    private PmUserStatusLogMapper statusLogMapper;
    private RegisteredUserService service;

    @BeforeEach
    void setUp()
    {
        queryMapper = mock(RegisteredUserQueryMapper.class);
        statusLogMapper = mock(PmUserStatusLogMapper.class);
        service = new RegisteredUserService(queryMapper, statusLogMapper, mock(PhoneCryptoService.class));
    }

    @Test
    void disableWritesStatusAndAuditInOneServiceCall()
    {
        when(queryMapper.selectUserStatusForUpdate(9L)).thenReturn(0);
        when(queryMapper.updateUserStatus(9L, 1, 77L)).thenReturn(1);
        when(queryMapper.selectRegisteredUser(9L)).thenReturn(userRow(9L, 1));

        RegisteredUserView view = service.updateStatus(9L, "disabled", "  多次发布违规内容  ", 77L, "operator");

        assertThat(view.accountStatus()).isEqualTo("disabled");
        ArgumentCaptor<PmUserStatusLog> log = ArgumentCaptor.forClass(PmUserStatusLog.class);
        verify(statusLogMapper).insert(log.capture());
        assertThat(log.getValue().getBeforeStatus()).isEqualTo("active");
        assertThat(log.getValue().getAfterStatus()).isEqualTo("disabled");
        assertThat(log.getValue().getReason()).isEqualTo("多次发布违规内容");
        assertThat(log.getValue().getOperatorId()).isEqualTo(77L);
        assertThat(log.getValue().getOperatorName()).isEqualTo("operator");
    }

    @Test
    void sameStatusIsRejectedWithoutWritingAudit()
    {
        when(queryMapper.selectUserStatusForUpdate(9L)).thenReturn(0);

        assertThatThrownBy(() -> service.updateStatus(9L, "active", "无需变更", 77L, "operator"))
                .isInstanceOfSatisfying(PetsBusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(PetsErrorCode.INVALID_ARGUMENT);
                    assertThat(ex.getMessage()).isEqualTo("账号状态未变化");
                });

        verify(statusLogMapper, never()).insert(any(PmUserStatusLog.class));
    }

    @Test
    void blankReasonIsRejectedBeforeUpdatingUser()
    {
        assertThatThrownBy(() -> service.updateStatus(9L, "disabled", "   ", 77L, "operator"))
                .isInstanceOfSatisfying(PetsBusinessException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(PetsErrorCode.INVALID_ARGUMENT);
                    assertThat(ex.getMessage()).isEqualTo("封禁或解封原因不能为空");
                });

        verify(queryMapper, never()).updateUserStatus(anyLong(), anyInt(), anyLong());
    }

    @Test
    void statusLogsAreReturnedNewestFirstByMapperAndMappedSafely()
    {
        PmUserStatusLog log = new PmUserStatusLog();
        log.setId(3L);
        log.setUserId(9L);
        log.setBeforeStatus("disabled");
        log.setAfterStatus("active");
        log.setReason("申诉通过");
        log.setOperatorId(77L);
        log.setOperatorName("operator");
        log.setCreatedAt(LocalDateTime.of(2026, 11, 20, 10, 30));
        when(statusLogMapper.selectList(any())).thenReturn(List.of(log));
        when(statusLogMapper.selectCount(any())).thenReturn(1L);

        PageResult<UserStatusLogView> page = service.statusLogs(9L, 1, 10);

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.list()).containsExactly(new UserStatusLogView(
                "3", "9", "disabled", "active", "申诉通过", "77", "operator",
                "2026-11-20T10:30"));
    }

    private RegisteredUserRow userRow(long userId, int status)
    {
        RegisteredUserRow row = new RegisteredUserRow();
        row.setUserId(userId);
        row.setUserStatus(status);
        row.setNickname("测试用户");
        row.setPublicUserNo("PM000009");
        return row;
    }
}
