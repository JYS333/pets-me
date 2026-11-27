#!/usr/bin/env bash
# 为网关域名签发 Let's Encrypt 证书（HTTP-01 / webroot 方式），
# 签完自动安装到 /etc/nginx/ssl/<域名>/{fullchain,privkey}.pem 并 reload nginx。
#
# 前置条件（缺一项都会失败）：
#   1) 域名 A 记录指向本机公网 IP 60.205.106.113
#   2) 阿里云安全组放行 80/tcp —— Let's Encrypt 从公网访问 /.well-known/acme-challenge/
#   3) 宿主机 nginx 正在运行（校验文件由它有 nginx 吐出）
#
# 用法：
#   /opt/gateway/scripts/issue-certs.sh                    # 三个域名全签
#   /opt/gateway/scripts/issue-certs.sh pets.zhbhm.cn      # 只签指定域名
#   ACME_EMAIL=you@example.com /opt/gateway/scripts/issue-certs.sh
set -uo pipefail

ACME=${ACME:-/root/.acme.sh/acme.sh}
WEBROOT=/var/www/letsencrypt
SSLROOT=/etc/nginx/ssl
PUBLIC_IP=60.205.106.113
ACME_EMAIL="${ACME_EMAIL:-}"

domains=("$@")
if [ ${#domains[@]} -eq 0 ]; then
    domains=(pets.zhbhm.cn admin-pets.zhbhm.cn game-mall.zhbhm.cn)
fi

mkdir -p "$WEBROOT/.well-known/acme-challenge"

if [ ! -x "$ACME" ]; then
    echo ">>> 安装 acme.sh"
    if [ -n "$ACME_EMAIL" ]; then
        curl -sL https://get.acme.sh | sh -s "email=$ACME_EMAIL" || exit 1
    else
        curl -sL https://get.acme.sh | sh || exit 1
    fi
fi

ok=()
bad=()
for d in "${domains[@]}"; do
    echo
    echo "==== $d ===="

    ip=$(getent hosts "$d" | awk 'NR==1{print $1}')
    if [ -z "${ip:-}" ]; then
        echo "  跳过：$d 没有 DNS A 记录（先加 A 记录 -> $PUBLIC_IP）"
        bad+=("$d(NO-DNS)")
        continue
    fi
    echo "  DNS  A -> $ip"
    if [ "$ip" != "$PUBLIC_IP" ]; then
        echo "  警告：$d 指向 $ip，不是本机 $PUBLIC_IP，HTTP-01 校验几乎必然失败"
    fi

    mkdir -p "$SSLROOT/$d"
    rc=0
    "$ACME" --issue -d "$d" -w "$WEBROOT" --keylength ec-256 --server letsencrypt || rc=$?
    # acme.sh 返回 2 表示已有证书且未到续期时间，属于正常情况
    if [ "$rc" -ne 0 ] && [ "$rc" -ne 2 ]; then
        echo "  失败：签发失败（rc=$rc）。常见原因：安全组没放行 80/tcp、80 未监听、域名解析不对"
        bad+=("$d(ISSUE)")
        continue
    fi

    if "$ACME" --install-cert -d "$d" --ecc \
            --key-file       "$SSLROOT/$d/privkey.pem" \
            --fullchain-file "$SSLROOT/$d/fullchain.pem" \
            --reloadcmd      "nginx -t && systemctl reload nginx"; then
        chmod 600 "$SSLROOT/$d/privkey.pem"
        echo "  OK：证书已安装到 $SSLROOT/$d/"
        ok+=("$d")
    else
        echo "  失败：证书安装失败"
        bad+=("$d(INSTALL)")
    fi
done

echo
echo "=== 结果 ==="
if [ ${#ok[@]} -gt 0 ]; then printf '  成功：%s\n' "${ok[*]}"; fi
if [ ${#bad[@]} -gt 0 ]; then printf '  失败：%s\n' "${bad[*]}"; fi
if [ ${#bad[@]} -eq 0 ]; then
    echo '  全部就位，接着跑：/opt/gateway/scripts/enable-https.sh'
fi
exit 0
