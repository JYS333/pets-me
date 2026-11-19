package com.ruoyi.front.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 取真实客户端 IP。
 *
 * <p>小程序请求经 nginx 反代到 ruoyi-front，直接读 {@code request.getRemoteAddr()} 只会拿到
 * 容器地址（172.19.0.x），因此按下面的优先级取候选值：</p>
 *
 * <ol>
 *   <li>{@code X-Real-IP}：nginx 用 {@code $remote_addr} <b>覆盖</b>写入，客户端无法伪造；</li>
 *   <li>{@code X-Forwarded-For} 最左段：客户端可伪造（nginx 用 {@code $proxy_add_x_forwarded_for}
 *       追加），只在没有 X-Real-IP（例如直连 8081）时使用；</li>
 *   <li>{@code getRemoteAddr()}：无代理直连时的真实来源。</li>
 * </ol>
 *
 * <p>候选值里优先挑「公网」地址：容器/内网地址解析不出省份，若同时存在公网候选就用公网候选。
 * 另外 {@code server.forward-headers-strategy=framework} 会让 Spring 用 X-Forwarded-For 最左段
 * 重写 {@code getRemoteAddr()}（并把该头隐藏掉），所以这里不能只依赖原始请求头。</p>
 */
public final class ClientIpResolver
{
    private static final String HEADER_REAL_IP = "X-Real-IP";
    private static final String HEADER_FORWARDED_FOR = "X-Forwarded-For";

    private ClientIpResolver()
    {
    }

    /** 当前请求的客户端 IP；不在 Web 线程（定时任务、测试）时返回 null。 */
    public static String currentIp()
    {
        HttpServletRequest request = currentRequest();
        return request == null ? null : resolve(request);
    }

    public static String resolve(HttpServletRequest request)
    {
        String realIp = normalize(request.getHeader(HEADER_REAL_IP));
        String forwarded = firstForwardedFor(request.getHeader(HEADER_FORWARDED_FOR));
        String remoteAddr = normalize(request.getRemoteAddr());

        for (String candidate : new String[] {realIp, forwarded, remoteAddr})
        {
            if (candidate != null && !isPrivate(candidate))
            {
                return candidate;
            }
        }
        // 全是内网/回环地址：说明是本地调试或代理链未透传，返回第一个非空值即可（解析会返回 located=false）
        for (String candidate : new String[] {realIp, forwarded, remoteAddr})
        {
            if (candidate != null)
            {
                return candidate;
            }
        }
        return null;
    }

    private static String firstForwardedFor(String header)
    {
        if (header == null || header.isBlank())
        {
            return null;
        }
        for (String part : header.split(","))
        {
            String candidate = normalize(part);
            if (candidate != null)
            {
                return candidate;
            }
        }
        return null;
    }

    private static String normalize(String value)
    {
        if (value == null)
        {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "unknown".equalsIgnoreCase(trimmed))
        {
            return null;
        }
        // 兼容 IPv4:port（部分代理会带端口）；IPv6 原样返回，交给上层判定不支持
        if (trimmed.startsWith("["))
        {
            return trimmed;
        }
        int colon = trimmed.indexOf(':');
        if (colon > 0 && colon == trimmed.lastIndexOf(':'))
        {
            return trimmed.substring(0, colon);
        }
        return trimmed;
    }

    /**
     * 内网/回环/保留地址：这类 IP 不可能解析出省份。
     */
    static boolean isPrivate(String ip)
    {
        if (ip == null || ip.isBlank())
        {
            return true;
        }
        String value = ip.trim();
        if (value.contains(":"))
        {
            return true;
        }
        String[] parts = value.split("\\.");
        if (parts.length != 4)
        {
            return true;
        }
        int[] octets = new int[4];
        for (int index = 0; index < 4; index++)
        {
            try
            {
                octets[index] = Integer.parseInt(parts[index]);
            }
            catch (NumberFormatException e)
            {
                return true;
            }
        }
        if (octets[0] == 0 || octets[0] == 10 || octets[0] == 127)
        {
            return true;
        }
        if (octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31)
        {
            return true;
        }
        if (octets[0] == 192 && octets[1] == 168)
        {
            return true;
        }
        // 100.64.0.0/10 运营商级 NAT、169.254.0.0/16 链路本地
        if (octets[0] == 100 && octets[1] >= 64 && octets[1] <= 127)
        {
            return true;
        }
        return octets[0] == 169 && octets[1] == 254;
    }

    private static HttpServletRequest currentRequest()
    {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes)
        {
            return servletAttributes.getRequest();
        }
        return null;
    }
}
