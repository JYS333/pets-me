package com.ruoyi.api.wechat;

import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.api.wechat.model.WechatPhoneInfo;

/**
 * 微信小程序外部接口契约。
 *
 * <p>本接口只描述外部能力边界，不包含 HTTP 实现。实现类负责超时、Access Token
 * 缓存、微信错误码转换和敏感信息脱敏。</p>
 */
public interface WechatMiniProgramApi
{
    /**
     * 使用 wx.login 返回的一次性 code 换取微信会话身份。
     *
     * @param code 一次性登录 code
     * @return openid 和可选的 unionid；不得暴露 session_key
     */
    WechatCodeSession codeToSession(String code);

    /**
     * 使用手机号授权按钮返回的一次性 code 获取手机号。
     *
     * @param code 一次性手机号授权 code
     * @return 微信返回的手机号信息
     */
    WechatPhoneInfo getPhoneNumber(String code);

    /**
     * 文本内容安全检查（msg_sec_check）。
     *
     * @param openId  用户 openid，可为空
     * @param content 待检查文本
     * @param scene   场景值，见微信文档
     * @return 检查结论：pass/review/risky
     */
    String secCheck(String openId, String content, int scene);

    /**
     * 图片异步安全检查（media_check_async）。
     *
     * @param openId   用户 openid，可为空
     * @param mediaUrl 图片公网地址
     * @param mediaType 1 图片、2 音频、3 视频
     * @return 微信 trace_id，用于后续回调核对
     */
    String mediaCheckAsync(String openId, String mediaUrl, int mediaType);

    /**
     * 发送订阅消息。
     *
     * @param openId     接收者 openid
     * @param templateId 模板 ID
     * @param page       点击跳转页面
     * @param data       模板数据
     * @return 是否发送成功
     */
    boolean sendSubscribeMessage(String openId, String templateId, String page, java.util.Map<String, Object> data);
}
