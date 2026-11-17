package com.ruoyi.front.message;

import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.front.config.FrontSubscribeProperties;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.pets.service.message.SubscribeMessagePort;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信订阅消息实现：按模板键取模板 ID 并发送，失败只记录日志。
 */
@Component
@ConditionalOnProperty(name = "wechat.subscribe.enabled", havingValue = "true")
public class WechatSubscribeMessageAdapter implements SubscribeMessagePort
{
    private static final Logger LOG = LoggerFactory.getLogger(WechatSubscribeMessageAdapter.class);
    private static final String DEFAULT_PAGE = "";

    private final WechatMiniProgramApi wechatApi;
    private final PmUserMapper userMapper;
    private final FrontSubscribeProperties properties;

    public WechatSubscribeMessageAdapter(
            WechatMiniProgramApi wechatApi,
            PmUserMapper userMapper,
            FrontSubscribeProperties properties)
    {
        this.wechatApi = wechatApi;
        this.userMapper = userMapper;
        this.properties = properties;
    }

    @Override
    public boolean send(long userId, String templateKey, String page, Map<String, Object> data)
    {
        String templateId = properties.getTemplates().get(templateKey);
        if (templateId == null || templateId.isBlank())
        {
            LOG.debug("订阅消息模板未配置，跳过：{}", templateKey);
            return false;
        }
        var user = userMapper.selectById(userId);
        if (user == null || user.getOpenid() == null || user.getOpenid().isBlank())
        {
            return false;
        }
        return wechatApi.sendSubscribeMessage(
                user.getOpenid(),
                templateId,
                page == null ? DEFAULT_PAGE : page,
                data);
    }
}
