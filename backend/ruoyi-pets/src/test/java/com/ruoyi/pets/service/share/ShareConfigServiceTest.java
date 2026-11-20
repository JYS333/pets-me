package com.ruoyi.pets.service.share;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.command.ShareConfigCommand;
import com.ruoyi.pets.domain.entity.PmShareConfig;
import com.ruoyi.pets.domain.result.ShareConfigView;
import com.ruoyi.pets.mapper.PmShareConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShareConfigServiceTest
{
    private PmShareConfigMapper mapper;
    private ShareConfigService service;

    @BeforeEach
    void setUp()
    {
        mapper = mock(PmShareConfigMapper.class);
        service = new ShareConfigService(mapper);
    }

    @Test
    void publicConfigReturnsDisabledStateSoClientCanCloseShareMenu()
    {
        PmShareConfig entity = entity("community_home", false);
        when(mapper.selectOne(any())).thenReturn(entity);

        ShareConfigView view = service.getPublic("community_home");

        assertThat(view.configKey()).isEqualTo("community_home");
        assertThat(view.enabled()).isFalse();
        assertThat(view.title()).isEqualTo("Pets Me｜小世界，大陪伴。");
        assertThat(view.link()).isEqualTo("/pages/community/index");
    }

    @Test
    void missingConfigReturnsNullForLocalFallback()
    {
        when(mapper.selectOne(any())).thenReturn(null);

        assertThat(service.getPublic("mine_home")).isNull();
    }

    @Test
    void createNormalizesContentAndTracksOperator()
    {
        ShareConfigCommand command = new ShareConfigCommand(
                "community_home",
                " 社区首页 ",
                true,
                " 分享标题 ",
                " /static/images/share-default.jpg ",
                " /pages/community/index ",
                " 首页配置 ");

        PmShareConfig result = service.create(command, 9L);

        assertThat(result.getConfigKey()).isEqualTo("community_home");
        assertThat(result.getPageName()).isEqualTo("社区首页");
        assertThat(result.getTitle()).isEqualTo("分享标题");
        assertThat(result.getLinkPath()).isEqualTo("/pages/community/index");
        assertThat(result.getCreatedBy()).isEqualTo(9L);
        assertThat(result.getUpdatedBy()).isEqualTo(9L);
        verify(mapper).insert(result);
    }

    @Test
    void enabledConfigRequiresTitleAndInternalLink()
    {
        ShareConfigCommand command = new ShareConfigCommand(
                "community_home",
                "社区首页",
                true,
                "",
                "",
                "https://example.com",
                "");

        assertThatThrownBy(() -> service.create(command, 9L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("启用分享时，分享标题不能为空");
        verify(mapper, never()).insert(any(PmShareConfig.class));
    }

    @Test
    void configKeyCannotChangeDuringEdit()
    {
        PmShareConfig existing = entity("community_home", true);
        existing.setId(1L);
        when(mapper.selectById(1L)).thenReturn(existing);
        ShareConfigCommand command = new ShareConfigCommand(
                "mine_home",
                "社区首页",
                true,
                "标题",
                "",
                "/pages/community/index",
                "");

        assertThatThrownBy(() -> service.update(1L, command, 9L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("分享配置键不可修改");
    }

    private PmShareConfig entity(String key, boolean enabled)
    {
        PmShareConfig entity = new PmShareConfig();
        entity.setConfigKey(key);
        entity.setPageName("社区首页");
        entity.setEnabled(enabled);
        entity.setTitle("Pets Me｜小世界，大陪伴。");
        entity.setImageUrl("/static/images/share-default.jpg");
        entity.setLinkPath("/pages/community/index");
        entity.setRemark("");
        return entity;
    }
}
