package com.ruoyi.api.wechat.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;
import com.ruoyi.api.wechat.model.WechatAccessTokenResponse;
import com.ruoyi.api.wechat.model.WechatPhoneRequest;
import com.ruoyi.api.wechat.model.WechatPhoneResponse;
import com.ruoyi.api.wechat.model.WechatSessionResponse;
import com.ruoyi.api.wechat.model.WechatStableTokenRequest;

/**
 * 微信小程序 HTTP 客户端，仅负责协议映射。
 */
@BaseRequest(baseURL = "${wechat.miniprogram.base-url}", contentType = "application/json")
public interface WechatMiniProgramForestClient
{
    @Get(url = "/sns/jscode2session")
    WechatSessionResponse codeToSession(
            @Query("appid") String appId,
            @Query("secret") String appSecret,
            @Query("js_code") String code,
            @Query("grant_type") String grantType);

    @Post(url = "/cgi-bin/stable_token", contentType = "application/json", logEnabled = false)
    WechatAccessTokenResponse stableToken(@JSONBody WechatStableTokenRequest request);

    @Post(url = "/wxa/business/getuserphonenumber", contentType = "application/json", logEnabled = false)
    WechatPhoneResponse getPhoneNumber(
            @Query("access_token") String accessToken,
            @JSONBody WechatPhoneRequest request);
}
