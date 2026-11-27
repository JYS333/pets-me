# ECS 入口网关（宿主机 nginx）

ECS：`60.205.106.113`（i-2ze8uhsi4rslbg2g66np / cn-beijing / CentOS 7.9）

## 〇、当前状态（2026-11-26）

| 域名 | 现状 | 备注 |
| --- | --- | --- |
| `pets.zhbhm.cn` | ✅ HTTPS 已上线，HTTP 301 跳转 | Let's Encrypt 证书至 2027-02-24，acme.sh 自动续期 |
| `admin-pets.zhbhm.cn` | ✅ HTTPS 已上线，HTTP 301 跳转 | 同上 |
| `game-mall.zhbhm.cn` | ✅ HTTPS 已上线，HTTP 301 跳转 | 2026-11-26 补 DNS 后签发 |

已知遗留（已修复）：`PET_MEDIA_PUBLIC_BASE_URL` 已于 2026-11-27 改为 `https://pets.zhbhm.cn`，
compose 追加了 `PET_DEFAULT_AVATAR_URL`，存量图片 URL 也用 SQL 刷成了域名，`front`/`admin` 已重建。
详见 `backend/docker/DEPLOYMENT.md` 三·十一·一。要点：**图片 URL 是上传时按 public-base-url 落库的快照**，
换域名必须「改 `.env` + 重建容器 + 刷存量」三步一起做，只改配置只影响新图。

## 一、这套网关干什么

三个域名都只对外暴露 **80/443**，由宿主机 nginx 按 `server_name` 分流到本机不同端口：

| 域名 | 对外端口 | 内部上游 | 是什么 |
| --- | --- | --- | --- |
| `pets.zhbhm.cn` | 80 / 443 | `127.0.0.1:8081` | 微信小程序 API（容器 `petsme-front` / ruoyi-front） |
| `admin-pets.zhbhm.cn` | 80 / 443 | `127.0.0.1:8080` | 管理后台（容器 `petsme-nginx`，内含 SPA + `/prod-api` + `/api` + `/media`） |
| `game-mall.zhbhm.cn` | 80 / 443 | `127.0.0.1:8090` | 游戏厅静态站（容器 `games-hall-nginx`） |
| 其它 Host / 直接访问 IP | 80 | `127.0.0.1:8080` | 兜底：保持改造前「访问 IP 就是管理端」的行为 |

路径全部**原样透传**（`proxy_pass` 不带 URI），网关不做任何 rewrite，
所以 `/api/v1/...`、`/prod-api/...`、`/media/...` 的语义和改造前完全一致。

## 二、服务器上的目录布局

```
/opt/gateway/
├── nginx.conf              # 宿主机主配置，软链到 /etc/nginx/nginx.conf
├── conf.d/                 # 80 端口站点，逐个软链到 /etc/nginx/conf.d/
│   ├── 00-maps.conf        # WebSocket 升级 map
│   ├── 00-upstreams.conf   # 三个 upstream
│   ├── 00-default.conf     # 兜底站点（IP 访问 -> 管理端）
│   ├── pets.zhbhm.cn.conf
│   ├── admin-pets.zhbhm.cn.conf
│   └── game-mall.zhbhm.cn.conf
├── https.d/                # 443 站点模板，证书就位后才软链进 conf.d/https.d/
├── snippets/               # 反代公共头 / ACME 校验 / TLS 参数 / gzip
└── scripts/
    ├── issue-certs.sh      # 签证书（acme.sh，HTTP-01 webroot）
    ├── enable-https.sh     # 启用 HTTPS（挂 443 站点 + 80 强制跳转）
    └── status.sh           # 体检
```

软链关系（改 `/opt/gateway` 里的文件即刻生效，不要直接改 `/etc/nginx` 下的软链目标）：

```
/etc/nginx/nginx.conf -> /opt/gateway/nginx.conf
/etc/nginx/conf.d/<站点>.conf -> /opt/gateway/conf.d/<站点>.conf
/etc/nginx/conf.d/https.d/<域名>.conf -> /opt/gateway/https.d/<域名>.conf   # 仅启用 HTTPS 后存在
```

## 三、80 与 443 的分工

- **80**：`conf.d/*.conf` 里的三个站点，当前是**反代模式**（直接能用）。
- **443**：`https.d/*.conf` 模板，只在证书存在时才被挂上。挂上后 `enable-https.sh`
  会把每个域名的 80 站点块改成 `301 https://$host$request_uri`，
  但 `/.well-known/acme-challenge/` 用 `^~` 前缀匹配，永远走 HTTP，续期不会被跳转打断。
- 因此 443 站点块**不能**提前 include：`ssl_certificate` 指向的文件不存在会让 `nginx -t` 失败，
  进而整个网关起不来。

## 四、常用操作

```bash
/opt/gateway/scripts/status.sh          # 体检：语法、监听、三域名按 Host 验证、安全组自查
nginx -t && systemctl reload nginx      # 改完配置的标准动作
systemctl reload nginx                  # 只 reload 不断连接
journalctl -u nginx -n 50 --no-pager    # 网关自身错误
tail -f /var/log/nginx/admin-pets.zhbhm.cn.error.log
```

日志：每个域名一份，`/var/log/nginx/<域名>.access.log`，格式 `gateway`
（含 `host=`、`up=` 上游地址、`rt/urt` 耗时）。上游 502 时先看 `up=` 指到哪个端口。

## 五、上 HTTPS 的两步

```bash
/opt/gateway/scripts/issue-certs.sh      # 1. 签证书（需要 DNS 已解析 + 安全组放行 80）
/opt/gateway/scripts/enable-https.sh     # 2. 挂 443 站点 + 80 跳转 + reload
```

前置条件（缺一项签不下来）：

1. 域名 A 记录指向 `60.205.106.113`；
2. 阿里云**安全组放行 80/tcp 和 443/tcp**（80 用于签发与续期校验）；
3. 宿主机 nginx 在跑。

`acme.sh` 装好后自带 cron 自动续期，续期成功会按 `--install-cert` 里的 `--reloadcmd` 自动 reload nginx。

### 证书是从哪来的（不是阿里云控制台买的）

三个域名用的是 **Let's Encrypt 免费证书**，由服务器上的 `acme.sh` 通过 HTTP-01 校验自动签发，
整个流程里**没有任何「在控制台绑定证书」的动作**：

```
acme.sh --issue -d <域名> -w /var/www/letsencrypt
        ↓ 在本机写校验文件 /var/www/letsencrypt/.well-known/acme-challenge/<token>
        ↓ Let's Encrypt 主动访问 http://<域名>/.well-known/acme-challenge/<token> 取回文件（要求 80 端口公网可达）
        ↓ 校验通过 → 下载证书 → 落盘到 /etc/nginx/ssl/<域名>/{fullchain,privkey}.pem
        ↓ nginx 的 https.d/<域名>.conf 里 ssl_certificate 指向这两个文件（这一步才是「绑定」）
```

查看现状：

```bash
openssl x509 -in /etc/nginx/ssl/pets.zhbhm.cn/fullchain.pem -noout -subject -issuer -dates
/root/.acme.sh/acme.sh --info -d pets.zhbhm.cn      # 下次续期时间、校验方式
/root/.acme.sh/acme.sh --cron --home /root/.acme.sh # 手动跑一次续期检查（未到期会 Skipping）
```

⚠️ **公网 80 端口的入方向必须一直放行**：续期仍走 HTTP-01，80 被挡 → 续期失败 → 90 天后 HTTPS 过期。
证书有效期 90 天（当前至 2027-02-24），acme.sh 在到期前 ~30 天自动换新并 reload nginx。


## 六、和容器部署的关系

- 宿主 80/443 归网关，容器一律只发布在 8080/8081/8090（`/opt/pets-me/docker-compose.yml` 里
  `petsme-nginx` 的 `80:80` 已改成只留 `8080:80`）。
- 容器重启、换 jar、换前端产物都不影响网关；网关只认端口。
- 网关故障时 8080/8081/8090 仍然可直连，可临时当排障入口。
