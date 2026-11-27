#!/usr/bin/env bash
# 网关体检：配置语法 + 80/443 监听 + 三个域名按 Host 头逐个验证到真实上游。
# 注意这是从服务器内部测的，测不出阿里云安全组是否放行 —— 外网可达性用 status-sh 最后一段的提示。
set -uo pipefail

GATEWAY=/opt/gateway
PUBLIC_IP=60.205.106.113

echo "=== nginx 语法 ==="
nginx -t

echo
echo "=== nginx 进程 / 监听 ==="
systemctl is-active nginx
ss -lntp | grep -E ':(80|443)\b' || echo "  80/443 没有监听！"

echo
echo "=== 站点配置（80） ==="
ls -1 /etc/nginx/conf.d/*.conf 2>/dev/null
echo "=== HTTPS 站点（有证书才启用） ==="
ls -1 /etc/nginx/conf.d/https.d/ 2>/dev/null || echo "  （尚未启用）"
echo "=== 证书 ==="
for d in pets.zhbhm.cn admin-pets.zhbhm.cn game-mall.zhbhm.cn; do
    if [ -s "/etc/nginx/ssl/$d/fullchain.pem" ]; then
        end=$(openssl x509 -in "/etc/nginx/ssl/$d/fullchain.pem" -noout -enddate | cut -d= -f2)
        printf '  %-24s 有效期至 %s\n' "$d" "$end"
    else
        printf '  %-24s 无证书\n' "$d"
    fi
done

echo
echo "=== 按 Host 头逐域名验证（HTTP） ==="
probe() {  # $1=域名 $2=期望特征说明
    printf '  %-24s ' "$1"
    curl -s -o /dev/null -m 8 -H "Host: $1" \
         -w 'HTTP %{http_code}  %{size_download}B  %{time_total}s\n' http://127.0.0.1/ || echo '请求失败'
}
probe pets.zhbhm.cn
probe admin-pets.zhbhm.cn
probe game-mall.zhbhm.cn

echo
echo "=== 对照：直连内部端口 ==="
for p in 8081 8080 8090; do
    printf '  127.0.0.1:%-6s ' "$p"
    curl -s -o /dev/null -m 8 -w 'HTTP %{http_code}\n' "http://127.0.0.1:$p/" || echo '失败'
done

echo
echo "=== 外网可达性自查（安全组） ==="
echo "  从本机发起，若全部超时说明安全组没放行对应端口："
for p in 80 443; do
    printf '  60.205.106.113:%-4s ' "$p"
    code=$(curl -s -o /dev/null -m 6 -w '%{http_code}' "http://$PUBLIC_IP:$p/" 2>/dev/null)
    if [ "$code" = "000" ]; then echo '不通（安全组？）'; else echo "HTTP $code"; fi
done
