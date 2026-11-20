package com.ruoyi.front.controller.wechat;

import com.ruoyi.front.domain.wechat.WechatMediaCheckCallback;
import com.ruoyi.pets.service.audit.AuditService;
import io.swagger.v3.oas.annotations.Hidden;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信图片异步审核回调。
 *
 * <p>微信后台需配置明文模式；地址填写 {@code /api/v1/wechat/callback/content-security}，
 * Token 与 {@code wechat.content-security.callback-token} 保持一致。</p>
 */
@Hidden
@RestController
@RequestMapping("/api/v1/wechat/callback/content-security")
public class WechatMediaCheckCallbackController
{
    private static final Logger LOG = LoggerFactory.getLogger(WechatMediaCheckCallbackController.class);

    private final AuditService auditService;
    private final String callbackToken;

    public WechatMediaCheckCallbackController(
            AuditService auditService,
            @Value("${wechat.content-security.callback-token:}") String callbackToken)
    {
        this.auditService = auditService;
        this.callbackToken = callbackToken;
    }

    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> verify(
            @RequestParam(required = false) String signature,
            @RequestParam(required = false) String timestamp,
            @RequestParam(required = false) String nonce,
            @RequestParam(required = false) String echostr)
    {
        if (!validSignature(signature, timestamp, nonce))
        {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invalid signature");
        }
        return ResponseEntity.ok(echostr == null ? "" : echostr);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> receive(
            @RequestParam(required = false) String signature,
            @RequestParam(required = false) String timestamp,
            @RequestParam(required = false) String nonce,
            @RequestBody WechatMediaCheckCallback callback)
    {
        if (!validSignature(signature, timestamp, nonce))
        {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invalid signature");
        }
        if (callback == null || callback.traceId() == null || callback.traceId().isBlank())
        {
            LOG.warn("微信图片审核回调缺少 trace_id");
            return ResponseEntity.ok("success");
        }
        if (!"wxa_media_check".equalsIgnoreCase(callback.event()))
        {
            return ResponseEntity.ok("success");
        }

        String suggest;
        String detail;
        if (callback.errcode() != null && callback.errcode() != 0)
        {
            suggest = "review";
            detail = "media_check_async:" + callback.errcode() + ":" + callback.errmsg();
        }
        else
        {
            suggest = callback.result() == null ? "review" : callback.result().suggest();
            detail = callback.result() == null || callback.result().label() == null
                    ? "image_sec_check"
                    : "image_sec_check:" + callback.result().label();
        }
        auditService.handleMediaCheck(callback.traceId(), suggest, detail);
        return ResponseEntity.ok("success");
    }

    private boolean validSignature(String signature, String timestamp, String nonce)
    {
        if (callbackToken == null || callbackToken.isBlank()
                || signature == null || timestamp == null || nonce == null)
        {
            return false;
        }
        String[] values = {callbackToken, timestamp, nonce};
        Arrays.sort(values);
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest(String.join("", values).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(
                    HexFormat.of().formatHex(digest).getBytes(StandardCharsets.US_ASCII),
                    signature.toLowerCase().getBytes(StandardCharsets.US_ASCII));
        }
        catch (Exception e)
        {
            LOG.warn("微信审核回调签名校验失败", e);
            return false;
        }
    }
}
