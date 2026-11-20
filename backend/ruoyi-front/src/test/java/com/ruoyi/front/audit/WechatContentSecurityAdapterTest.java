package com.ruoyi.front.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.exception.WechatApiException;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.pets.service.audit.ContentSecurityPort.ImageAsset;
import com.ruoyi.pets.service.audit.ContentSecurityPort.ImageCheckResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WechatContentSecurityAdapterTest
{
    @Mock
    private WechatMiniProgramApi wechatApi;
    @Mock
    private PmUserMapper userMapper;
    @InjectMocks
    private WechatContentSecurityAdapter adapter;

    @Test
    void submitsEveryImageAndKeepsFailuresAsManualReview()
    {
        PmUser user = new PmUser();
        user.setOpenid("openid-1");
        when(userMapper.selectById(7L)).thenReturn(user);
        when(wechatApi.mediaCheckAsync("openid-1", "https://cdn/1.jpg", 1))
                .thenReturn("trace-1");
        when(wechatApi.mediaCheckAsync("openid-1", "https://cdn/2.jpg", 1))
                .thenThrow(new WechatApiException(45009, "quota"));

        List<ImageCheckResult> results = adapter.submitImages(7L, List.of(
                new ImageAsset(21L, "https://cdn/1.jpg"),
                new ImageAsset(22L, "https://cdn/2.jpg")));

        assertThat(results).containsExactly(
                new ImageCheckResult(21L, "trace-1", null),
                new ImageCheckResult(22L, null, "media_check_async:submit_failed"));
    }
}
