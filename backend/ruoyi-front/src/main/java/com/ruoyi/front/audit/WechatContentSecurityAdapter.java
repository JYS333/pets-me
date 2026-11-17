package com.ruoyi.front.audit;

import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.exception.WechatApiException;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.pets.service.audit.ContentSecurityPort;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信内容安全实现：文本同步检查、图片异步检查。
 *
 * <p>由 `wechat.content-security.enabled=true` 启用；未启用时使用领域层的放行实现。</p>
 */
@Component
@ConditionalOnProperty(name = "wechat.content-security.enabled", havingValue = "true")
public class WechatContentSecurityAdapter implements ContentSecurityPort
{
    private static final Logger LOG = LoggerFactory.getLogger(WechatContentSecurityAdapter.class);

    private final WechatMiniProgramApi wechatApi;
    private final PmUserMapper userMapper;

    public WechatContentSecurityAdapter(WechatMiniProgramApi wechatApi, PmUserMapper userMapper)
    {
        this.wechatApi = wechatApi;
        this.userMapper = userMapper;
    }

    @Override
    public Result checkText(long userId, String content)
    {
        try
        {
            String suggest = wechatApi.secCheck(openIdOf(userId), content, 2);
            if ("risky".equalsIgnoreCase(suggest))
            {
                return new Result(Verdict.RISKY, "msg_sec_check:risky", null);
            }
            if ("review".equalsIgnoreCase(suggest))
            {
                return new Result(Verdict.REVIEW, "msg_sec_check:review", null);
            }
            return Result.pass();
        }
        catch (WechatApiException e)
        {
            // 机审不可用时按“需人工复核”处理，避免漏审内容直接发布。
            LOG.warn("文本机审失败，内容转人工复核：{}", e.getMessage());
            return new Result(Verdict.REVIEW, "msg_sec_check:error", null);
        }
    }

    @Override
    public String submitImages(long userId, List<String> imageUrls)
    {
        if (imageUrls == null || imageUrls.isEmpty())
        {
            return null;
        }
        String lastTraceId = null;
        for (String url : imageUrls)
        {
            try
            {
                lastTraceId = wechatApi.mediaCheckAsync(openIdOf(userId), url, 1);
            }
            catch (WechatApiException e)
            {
                LOG.warn("图片机审提交失败，已跳过：{}", e.getMessage());
            }
        }
        return lastTraceId;
    }

    private String openIdOf(long userId)
    {
        var user = userMapper.selectById(userId);
        return user == null ? null : user.getOpenid();
    }
}
