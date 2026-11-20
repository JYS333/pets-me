package com.ruoyi.front.controller.wechat;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruoyi.pets.service.audit.AuditService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class WechatMediaCheckCallbackControllerTest
{
    private static final String TOKEN = "callback-token";
    private static final String TIMESTAMP = "1730000000";
    private static final String NONCE = "nonce-1";

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new WechatMediaCheckCallbackController(auditService, TOKEN)).build();
    }

    @Test
    void verifiesWechatEchoOnlyWithValidSignature() throws Exception
    {
        mockMvc.perform(get("/api/v1/wechat/callback/content-security")
                        .param("signature", signature())
                        .param("timestamp", TIMESTAMP)
                        .param("nonce", NONCE)
                        .param("echostr", "echo-ok"))
                .andExpect(status().isOk())
                .andExpect(content().string("echo-ok"));

        mockMvc.perform(get("/api/v1/wechat/callback/content-security")
                        .param("signature", "bad")
                        .param("timestamp", TIMESTAMP)
                        .param("nonce", NONCE)
                        .param("echostr", "echo-ok"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispatchesMediaCheckCallbackToAuditService() throws Exception
    {
        mockMvc.perform(post("/api/v1/wechat/callback/content-security")
                        .param("signature", signature())
                        .param("timestamp", TIMESTAMP)
                        .param("nonce", NONCE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ToUserName": "gh_test",
                                  "FromUserName": "user",
                                  "CreateTime": 1730000000,
                                  "MsgType": "event",
                                  "Event": "wxa_media_check",
                                  "trace_id": "trace-123",
                                  "result": {"suggest": "pass", "label": 100}
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string("success"));

        verify(auditService).handleMediaCheck("trace-123", "pass", "image_sec_check:100");
    }

    @Test
    void rejectsCallbackWithInvalidSignature() throws Exception
    {
        mockMvc.perform(post("/api/v1/wechat/callback/content-security")
                        .param("signature", "bad")
                        .param("timestamp", TIMESTAMP)
                        .param("nonce", NONCE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"Event":"wxa_media_check","trace_id":"trace-123",
                                 "result":{"suggest":"pass","label":100}}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(auditService);
    }

    private String signature() throws Exception
    {
        String[] values = {TOKEN, TIMESTAMP, NONCE};
        Arrays.sort(values);
        byte[] digest = MessageDigest.getInstance("SHA-1")
                .digest(String.join("", values).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
