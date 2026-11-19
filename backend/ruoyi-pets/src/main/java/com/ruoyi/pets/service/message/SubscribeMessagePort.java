package com.ruoyi.pets.service.message;

import java.util.Map;

/**
 * 微信订阅消息端口。
 *
 * <p>发送失败不得影响站内消息；未接入时使用 {@link NoopSubscribeMessage}。</p>
 */
public interface SubscribeMessagePort
{
    /**
     * @param userId      接收人
     * @param templateKey 模板键：care-reminder / vote-closed / audit-result
     * @param page        点击跳转页面
     * @param data        模板数据
     * @return 是否发送成功
     */
    boolean send(long userId, String templateKey, String page, Map<String, Object> data);
}
