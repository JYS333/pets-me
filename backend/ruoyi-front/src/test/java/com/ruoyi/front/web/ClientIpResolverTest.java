package com.ruoyi.front.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * 真实客户端 IP 取值优先级。
 *
 * <p>线上链路：客户端 → nginx（写 X-Real-IP / X-Forwarded-For）→ ruoyi-front。
 * 容器内 remoteAddr 恒为 docker 网关地址，所以这三条规则任何一个被改坏，
 * 结果都是「所有内容都没有省份」，必须由测试锁住。</p>
 */
class ClientIpResolverTest
{
    @Test
    @DisplayName("nginx 写入的 X-Real-IP 优先，客户端伪造的 X-Forwarded-For 不生效")
    void preferRealIpFromNginx()
    {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.19.0.1");
        request.addHeader("X-Real-IP", "114.114.114.114");
        request.addHeader("X-Forwarded-For", "1.1.1.1, 172.19.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("114.114.114.114");
    }

    @Test
    @DisplayName("没有 X-Real-IP（直连 8081）时用 X-Forwarded-For 最左段")
    void fallbackToForwardedFor()
    {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.19.0.1");
        request.addHeader("X-Forwarded-For", "223.5.5.5, 172.19.0.1");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("223.5.5.5");
    }

    @Test
    @DisplayName("没有任何代理头时用 remoteAddr")
    void fallbackToRemoteAddr()
    {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("114.114.114.114");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("114.114.114.114");
    }

    @Test
    @DisplayName("内网地址：公网候选优先，全内网时返回第一个候选（不写省份）")
    void privateAddressesHandling()
    {
        MockHttpServletRequest allPrivate = new MockHttpServletRequest();
        allPrivate.setRemoteAddr("172.19.0.1");
        allPrivate.addHeader("X-Real-IP", "192.168.31.20");
        assertThat(ClientIpResolver.isPrivate(ClientIpResolver.resolve(allPrivate))).isTrue();

        MockHttpServletRequest mixed = new MockHttpServletRequest();
        mixed.setRemoteAddr("10.0.0.5");
        mixed.addHeader("X-Real-IP", "10.1.1.1");
        mixed.addHeader("X-Forwarded-For", "60.205.106.113, 10.0.0.5");
        assertThat(ClientIpResolver.resolve(mixed)).isEqualTo("60.205.106.113");
    }

    @Test
    @DisplayName("带端口与 unknown 的脏值要能清洗")
    void sanitizeDirtyValues()
    {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.19.0.1");
        request.addHeader("X-Forwarded-For", "unknown, 114.114.114.114:4430");

        assertThat(ClientIpResolver.resolve(request)).isEqualTo("114.114.114.114");
    }

    @Test
    @DisplayName("内网判定：IPv6、非法值、保留段都算内网")
    void privateRangeDetection()
    {
        assertThat(ClientIpResolver.isPrivate("10.1.2.3")).isTrue();
        assertThat(ClientIpResolver.isPrivate("172.16.0.1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("172.32.0.1")).isFalse();
        assertThat(ClientIpResolver.isPrivate("192.168.0.1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("127.0.0.1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("100.64.0.1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("169.254.1.1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("2400:3200::1")).isTrue();
        assertThat(ClientIpResolver.isPrivate("not-an-ip")).isTrue();
        assertThat(ClientIpResolver.isPrivate("114.114.114.114")).isFalse();
        assertThat(ClientIpResolver.isPrivate("60.205.106.113")).isFalse();
    }
}
