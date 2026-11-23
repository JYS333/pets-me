package com.ruoyi.pets.service.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.PageAsset;
import com.ruoyi.pets.domain.result.PageAssetResponses.AdminPageAsset;
import com.ruoyi.pets.domain.result.PageAssetResponses.PageAssetGroup;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PageAssetMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PageAssetServiceTest
{
    private PageAssetMapper pageAssetMapper;
    private MediaFileMapper mediaFileMapper;
    private MediaStorageService mediaStorageService;
    private PageAssetService service;

    @BeforeEach
    void setUp()
    {
        pageAssetMapper = mock(PageAssetMapper.class);
        mediaFileMapper = mock(MediaFileMapper.class);
        mediaStorageService = mock(MediaStorageService.class);
        service = new PageAssetService(pageAssetMapper, mediaFileMapper, mediaStorageService);
    }

    @Test
    void resolveGroupsImagesByKeyAndKeepsRequestedOrder()
    {
        when(pageAssetMapper.selectList(any())).thenReturn(List.of(
                asset(1L, "share-home", 11L, 0),
                asset(2L, "share-home", 12L, 1),
                asset(3L, "home-banner", 13L, 0)));

        List<PageAssetGroup> groups = service.resolve(List.of("home-banner", "share-home", "share-unknown"));

        assertThat(groups).extracting(PageAssetGroup::key)
                .containsExactly("home-banner", "share-home", "share-unknown");
        assertThat(groups.get(0).images()).hasSize(1);
        assertThat(groups.get(1).images()).extracting(image -> image.fileId())
                .containsExactly("11", "12");
        // 没有配置的 key 也要返回空数组，前端可以直接取值不必判空。
        assertThat(groups.get(2).images()).isEmpty();
    }

    @Test
    void resolveRejectsMissingAndIllegalKeys()
    {
        assertThatThrownBy(() -> service.resolve(List.of()))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("至少需要一个页面配置 key");

        assertThatThrownBy(() -> service.resolve(List.of("Share_Home")))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("key 只能是小写字母、数字或短横线");

        assertThatThrownBy(() -> service.resolve(
                List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j",
                        "k", "l", "m", "n", "o", "p", "q", "r", "s", "t", "u")))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("单次最多查询 20 个 key");
    }

    @Test
    void addPublishesMediaAndUsesServerSideSize()
    {
        MediaFile file = new MediaFile();
        file.setId(11L);
        file.setUrl("http://media/11.png");
        file.setWidth(750);
        file.setHeight(400);
        when(mediaFileMapper.selectById(11L)).thenReturn(file);
        when(pageAssetMapper.selectCount(any())).thenReturn(0L);

        AdminPageAsset created = service.add(7L, "home-banner", "11", "春节活动头图", 3, true,
                PageAssetService.JUMP_PAGE, "/packages/community/pages/ranking/index?period=week", "运营配置");

        ArgumentCaptor<PageAsset> captor = ArgumentCaptor.forClass(PageAsset.class);
        verify(pageAssetMapper).insert(captor.capture());
        PageAsset stored = captor.getValue();
        assertThat(stored.getAssetKey()).isEqualTo("home-banner");
        assertThat(stored.getMediaFileId()).isEqualTo(11L);
        assertThat(stored.getUrl()).isEqualTo("http://media/11.png");
        assertThat(stored.getWidth()).isEqualTo(750);
        assertThat(stored.getHeight()).isEqualTo(400);
        assertThat(stored.getSortOrder()).isEqualTo(3);
        assertThat(stored.getJumpType()).isEqualTo(PageAssetService.JUMP_PAGE);
        assertThat(stored.getJumpPath()).isEqualTo("/packages/community/pages/ranking/index?period=week");
        assertThat(stored.getCreatedBy()).isEqualTo(7L);
        verify(mediaStorageService).publish(11L);
        assertThat(created.assetKey()).isEqualTo("home-banner");
        assertThat(created.jumpType()).isEqualTo(PageAssetService.JUMP_PAGE);
    }

    @Test
    void addRejectsUnknownMediaAndDuplicateConfiguration()
    {
        when(mediaFileMapper.selectById(11L)).thenReturn(null);
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true, null, null, null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("图片不存在");
        verify(pageAssetMapper, never()).insert(any(PageAsset.class));

        when(mediaFileMapper.selectById(12L)).thenReturn(new MediaFile());
        when(pageAssetMapper.selectCount(any())).thenReturn(1L);
        assertThatThrownBy(() -> service.add(7L, "home-banner", "12", null, 0, true, null, null, null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("已配置在这个 key 下");
    }

    @Test
    void deleteReleasesMediaReference()
    {
        when(pageAssetMapper.selectById(5L)).thenReturn(asset(5L, "share-mine", 21L, 0));

        int removed = service.delete(List.of(5L, 404L));

        assertThat(removed).isEqualTo(1);
        verify(pageAssetMapper).deleteById(5L);
        verify(mediaStorageService).releaseIfUnreferenced(21L);
        verify(mediaStorageService, never()).releaseIfUnreferenced(0L);
    }

    @Test
    void invalidKeyIsRejectedWithBusinessError()
    {
        assertThatThrownBy(() -> service.list("Share_Mine", null, null, 1, 10))
                .isInstanceOf(PetsBusinessException.class)
                .extracting(error -> ((PetsBusinessException) error).getCode())
                .isEqualTo(PetsErrorCode.INVALID_ARGUMENT);
    }

    @Test
    void addStoresJumpConfigurationAndClearsPathForNone()
    {
        MediaFile file = new MediaFile();
        file.setId(11L);
        file.setUrl("http://media/11.png");
        file.setWidth(750);
        file.setHeight(400);
        when(mediaFileMapper.selectById(11L)).thenReturn(file);
        when(mediaFileMapper.selectById(12L)).thenReturn(file);
        when(pageAssetMapper.selectCount(any())).thenReturn(0L);

        AdminPageAsset banner = service.add(7L, "home-banner", "11", "跳详情", 0, true,
                PageAssetService.JUMP_PAGE, "/packages/community/pages/post-detail/index?id=9", null);
        assertThat(banner.jumpType()).isEqualTo(PageAssetService.JUMP_PAGE);
        assertThat(banner.jumpPath()).isEqualTo("/packages/community/pages/post-detail/index?id=9");

        AdminPageAsset plain = service.add(7L, "home-banner", "12", "纯展示", 1, true,
                PageAssetService.JUMP_NONE, "/pages/community/index", null);
        assertThat(plain.jumpType()).isEqualTo(PageAssetService.JUMP_NONE);
        // none 必须把路径清空，避免运营以为还挂着旧地址。
        assertThat(plain.jumpPath()).isEmpty();
    }

    @Test
    void addRejectsIllegalJumpConfiguration()
    {
        MediaFile file = new MediaFile();
        file.setId(11L);
        file.setUrl("http://media/11.png");
        when(mediaFileMapper.selectById(11L)).thenReturn(file);

        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true, "weapp", "/a", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("跳转方式只能是");
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true,
                PageAssetService.JUMP_PAGE, "pages/community/index", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("必须以单个 / 开头");
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true,
                PageAssetService.JUMP_PAGE, "//evil.example.com", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("必须以单个 / 开头");
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true,
                PageAssetService.JUMP_TAB, "/pages/community/index?tab=1", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("不支持带参数");
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true,
                PageAssetService.JUMP_WEBVIEW, "javascript:alert(1)", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("http:// 或 https://");
        assertThatThrownBy(() -> service.add(7L, "home-banner", "11", null, 0, true,
                PageAssetService.JUMP_COPY, "   ", null))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("跳转路径不能为空");
        verify(pageAssetMapper, never()).insert(any(PageAsset.class));
    }

    @Test
    void updateOnlyTouchesJumpFieldsWhenProvided()
    {
        PageAsset existing = asset(5L, "home-banner", 21L, 0);
        existing.setJumpType(PageAssetService.JUMP_WEBVIEW);
        existing.setJumpPath("https://example.com/act");
        when(pageAssetMapper.selectById(5L)).thenReturn(existing);

        // 不传跳转字段：原值保留。
        service.update(7L, 5L, null, "新标题", null, null, null, null, null);
        assertThat(existing.getJumpType()).isEqualTo(PageAssetService.JUMP_WEBVIEW);
        assertThat(existing.getJumpPath()).isEqualTo("https://example.com/act");

        // 只改方式为 none：路径一并清空。
        service.update(7L, 5L, null, null, null, null, PageAssetService.JUMP_NONE, null, null);
        assertThat(existing.getJumpType()).isEqualTo(PageAssetService.JUMP_NONE);
        assertThat(existing.getJumpPath()).isEmpty();
    }

    private PageAsset asset(long id, String key, long mediaFileId, int sortOrder)
    {
        PageAsset asset = new PageAsset();
        asset.setId(id);
        asset.setAssetKey(key);
        asset.setMediaFileId(mediaFileId);
        asset.setUrl("http://media/" + mediaFileId + ".png");
        asset.setWidth(750);
        asset.setHeight(400);
        asset.setTitle("");
        asset.setSortOrder(sortOrder);
        asset.setEnabled(true);
        asset.setJumpType(PageAssetService.JUMP_NONE);
        asset.setJumpPath("");
        asset.setRemark("");
        asset.setCreatedAt(LocalDateTime.now());
        asset.setUpdatedAt(LocalDateTime.now());
        return asset;
    }
}
