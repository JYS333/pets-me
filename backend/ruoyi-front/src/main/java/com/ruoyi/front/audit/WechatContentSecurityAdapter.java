package com.ruoyi.front.audit;

import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.exception.WechatApiException;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.pets.service.audit.ContentSecurityPort;
import java.util.ArrayList;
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
            // 3=论坛，适配社区帖子、投票问题和选项文字。
            String suggest = wechatApi.secCheck(openIdOf(userId), content, 3);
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
    public List<ImageCheckResult> submitImages(long userId, List<ImageAsset> images)
    {
        if (images == null || images.isEmpty())
        {
            return List.of();
        }
        List<ImageCheckResult> results = new ArrayList<>(images.size());
        String openId = openIdOf(userId);
        if (openId == null || openId.isBlank())
        {
            images.forEach(image -> results.add(new ImageCheckResult(
                    image.fileId(), null, "media_check_async:missing_openid")));
            return results;
        }
        for (ImageAsset image : images)
        {
            try
            {
                String traceId = wechatApi.mediaCheckAsync(openId, image.url(), 1);
                if (traceId == null || traceId.isBlank())
                {
                    results.add(new ImageCheckResult(
                            image.fileId(), null, "media_check_async:empty_trace_id"));
                }
                else
                {
                    results.add(new ImageCheckResult(image.fileId(), traceId, null));
                }
            }
            catch (WechatApiException e)
            {
                // 提交失败不能视为通过，主任务保持待人工复核。
                LOG.warn("图片机审提交失败，转人工复核：{}", e.getMessage());
                results.add(new ImageCheckResult(
                        image.fileId(), null, "media_check_async:submit_failed"));
            }
        }
        return results;
    }

    private String openIdOf(long userId)
    {
        var user = userMapper.selectById(userId);
        return user == null ? null : user.getOpenid();
    }
}
