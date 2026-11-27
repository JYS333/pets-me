#!/usr/bin/env bash
# 证书就位后启用 HTTPS：
#   1) 把 /opt/gateway/https.d/<域名>.conf 软链进 /etc/nginx/conf.d/https.d/
#   2) 把对应域名的 80 站点块改成 301 跳 https（/.well-known/acme-challenge/ 仍走 HTTP 校验）
#   3) nginx -t 通过才 reload；不通过则自动回滚
set -uo pipefail

GW=/opt/gateway
SSLROOT=/etc/nginx/ssl
CONFD_HTTPS=/etc/nginx/conf.d/https.d
BACKUP=/root/nginx-gateway-backup
STAMP=$(date +%Y%m%d-%H%M%S)

mkdir -p "$CONFD_HTTPS" "$BACKUP"

added=()
touched=()
for f in "$GW"/https.d/*.conf; do
    d=$(basename "$f" .conf)
    if [ -s "$SSLROOT/$d/fullchain.pem" ] && [ -s "$SSLROOT/$d/privkey.pem" ]; then
        ln -sfn "$f" "$CONFD_HTTPS/$d.conf"
        added+=("$CONFD_HTTPS/$d.conf")

        http_conf="$GW/conf.d/$d.conf"
        if [ -f "$http_conf" ]; then
            cp -a "$http_conf" "$BACKUP/$d.conf.$STAMP"
            touched+=("$http_conf")
            perl -0777 -i -pe 's{### HTTP_LOCATION_BEGIN.*?### HTTP_LOCATION_END}{### HTTP_LOCATION_BEGIN
    # HTTPS 已启用：80 端口只做跳转（上面的 ACME 校验路径优先级更高，不受影响）
    location / \{
        return 301 https://\$host\$request_uri;
    \}
    ### HTTP_LOCATION_END}s' "$http_conf"
        fi
        echo "启用 HTTPS：$d"
    else
        rm -f "$CONFD_HTTPS/$d.conf"
        echo "跳过（证书缺失）：$d"
    fi
done

if nginx -t; then
    systemctl reload nginx && echo "nginx 已 reload，HTTPS 生效"
    echo
    echo "提醒：管理端页面改成 HTTPS 后，PET_MEDIA_PUBLIC_BASE_URL 若还是 http:// 会造成混合内容被浏览器拦。"
    echo "      建议改为 https://admin-pets.zhbhm.cn 后 docker compose up -d admin front。"
else
    echo "配置检查失败，回滚本次改动"
    for s in "${added[@]}"; do rm -f "$s"; done
    for c in "${touched[@]}"; do
        b=$(ls -1t "$BACKUP/$(basename "$c")."* 2>/dev/null | head -1)
        if [ -n "$b" ]; then cp -a "$b" "$c"; fi
    done
    nginx -t && echo "已回滚到启用前状态"
    exit 1
fi
