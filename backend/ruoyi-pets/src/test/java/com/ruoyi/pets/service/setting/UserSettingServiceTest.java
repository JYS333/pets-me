package com.ruoyi.pets.service.setting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.PmUserSetting;
import com.ruoyi.pets.domain.result.UserSettingView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmUserSettingMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class UserSettingServiceTest
{
    private PmUserSettingMapper userSettingMapper;
    private UserSettingService service;

    @BeforeEach
    void setUp()
    {
        userSettingMapper = mock(PmUserSettingMapper.class);
        service = new UserSettingService(userSettingMapper);
    }

    @Test
    void getReturnsEmptyViewWhenUserHasNoRow()
    {
        when(userSettingMapper.selectById(7L)).thenReturn(null);

        UserSettingView view = service.get(7L);

        assertThat(view.themeKey()).isNull();
    }

    @Test
    void updateInsertsFirstThemeChoice()
    {
        when(userSettingMapper.selectById(7L)).thenReturn(null);

        UserSettingView view = service.update(7L, "theme-03");

        ArgumentCaptor<PmUserSetting> captor = ArgumentCaptor.forClass(PmUserSetting.class);
        verify(userSettingMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getThemeKey()).isEqualTo("theme-03");
        assertThat(view.themeKey()).isEqualTo("theme-03");
    }

    @Test
    void updateKeepsThemeWhenFieldAbsentAndClearsOnEmptyString()
    {
        PmUserSetting stored = new PmUserSetting();
        stored.setUserId(7L);
        stored.setThemeKey("theme-01");
        when(userSettingMapper.selectById(7L)).thenReturn(stored);

        // 字段缺省：不写库，保持原值
        assertThat(service.update(7L, null).themeKey()).isEqualTo("theme-01");
        verify(userSettingMapper, never()).updateTheme(anyLong(), any(), any());

        // 空串：必须真的把 theme_key 写成 NULL（updateById 会忽略 null 字段）
        assertThat(service.update(7L, "").themeKey()).isNull();
        verify(userSettingMapper).updateTheme(eq(7L), isNull(), any());
    }

    @Test
    void updatePersistsThemeViaExplicitSetWrapper()
    {
        PmUserSetting stored = new PmUserSetting();
        stored.setUserId(7L);
        stored.setThemeKey(null);
        when(userSettingMapper.selectById(7L)).thenReturn(stored);

        assertThat(service.update(7L, "theme-09").themeKey()).isEqualTo("theme-09");
        verify(userSettingMapper).updateTheme(eq(7L), eq("theme-09"), any());
        verify(userSettingMapper, never()).insert(any(PmUserSetting.class));
    }

    @Test
    void updateRejectsUnknownAndReservedThemeKeys()
    {
        when(userSettingMapper.selectById(7L)).thenReturn(null);

        assertThatThrownBy(() -> service.update(7L, "theme-99"))
                .isInstanceOf(PetsBusinessException.class)
                .extracting(error -> ((PetsBusinessException) error).getCode())
                .isEqualTo(PetsErrorCode.INVALID_THEME_PRESET);

        // 预留键已登记但尚未开放，必须拒绝而不是静默保存。
        assertThatThrownBy(() -> service.update(7L, "theme-04"))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("主题暂未开放");
        verify(userSettingMapper, never()).insert(any(PmUserSetting.class));
    }
}
