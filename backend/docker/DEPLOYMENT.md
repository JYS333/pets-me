# Pets Me 部署环境登记

> 文档范围：backend 部署记录（非共享契约，不参与根目录契约状态流转）
>
> 更新日期：2026-12-01
>
> 负责人：后端
>
> 密钥说明：本文**不记录任何口令与密钥**，实际值只存在于服务器 `/opt/pets-me/.env`（权限 600，不入库）

## 一、环境清单

| 项 | 值 |
| --- | --- |
| 环境代号 | `aliyun-beijing-prod` |
| 云厂商 | 阿里云 ECS（华北 2 / cn-beijing） |
| 实例 ID | `i-2ze8uhsi4rslbg2g66np` |
| 实例规格 | `ecs.e-c1m2.large`（2 vCPU / 3.6 GB），系统盘 40 GB |
| 操作系统 | CentOS Linux 7.9.2009 (Core)，内核 3.10 |
| **公网 IP** | **`60.205.106.113`** |
| 内网 IP | `172.29.190.0` |
| 安全组 | `sg-2ze8uhsi4rslbg2hp36t`（入方向已放行：22 / 3389 / 8080 / 8081） |
| 连接方式 | 阿里云 Workbench CLI（免公网 IP SSH）：`workbench exec -i i-2ze8uhsi4rslbg2g66np -r cn-beijing -c "<cmd>"` |
| 部署根目录 | `/opt/pets-me` |
| 运维手册 | 服务器同目录 `/opt/pets-me/DEPLOY.md` |

## 二、访问地址

| 用途 | 地址 |
| --- | --- |
| 管理端页面（ruoyi-ui） | http://60.205.106.113:8080/ |
| 管理端 API（nginx 反代 `/prod-api/`） | http://60.205.106.113:8080/prod-api/ |
| 小程序 API（ruoyi-front） | http://60.205.106.113:8081/api/v1/ |
| 小程序 API（经 nginx） | http://60.205.106.113:8080/api/v1/ |
| 健康检查 | http://60.205.106.113:8080/healthz |
| **游戏厅（TIC-80 + Godot）** | **http://60.205.106.113:8080/games/** |
| Starflip（TIC-80 主机游戏） | http://60.205.106.113:8080/games/starflip/ |
| 霓虹突围 Neon Rush（Godot 4） | http://60.205.106.113:8080/games/neon-rush/ |

> **端口 80 待放行**：容器内 nginx 同时监听 80 与 8080（宿主机映射 `80:80` 与 `8080:80`），
> 但安全组未开放 TCP 80。控制台补一条 TCP 80 入方向规则后，可用 `http://60.205.106.113/`。

## 三、运行形态

服务器仅承担运行时，**不在服务器上编译**（4 GB 内存跑 Maven/Node 构建风险高）。
产物在本地构建后经 Workbench CLI（走 OSS 中转）上传。

```
/opt/pets-me
├── docker-compose.yml       # mysql / redis / admin / front / nginx 五服务
├── .env                     # 全部口令与密钥（600，禁止入库）
├── jars/ruoyi-admin.jar     # 本地 JDK21 构建
├── jars/ruoyi-front.jar     # 本地 JDK21 构建
├── web/                     # ruoyi-ui 生产构建产物
├── sql/                     # 初始化 SQL（12 个，按序导入；含省市区与固定页面分享配置）
├── mysql-init.sh            # 初始化顺序脚本
├── nginx/default.conf       # 站点配置
└── DEPLOY.md                # 运维手册
```

| 服务 | 镜像 | 端口 | 说明 |
| --- | --- | --- | --- |
| mysql | `mysql:8.0` | 3306（仅容器内网） | `pets_me` 库，64 张表 |
| redis | `redis:7-alpine` | 6379（仅容器内网） | 128 MB 上限，`allkeys-lru` |
| admin | `eclipse-temurin:21-jre` | 8080 | 挂载预构建 jar，`-Xmx512m` |
| front | `eclipse-temurin:21-jre` | 8081 | 挂载预构建 jar，`-Xmx512m` |
| nginx | `nginx:1.29-alpine` | 80 / 8080 | 托管 SPA + 反代两套 API |

宿主机已加 4 GB swap；docker 已 `systemctl enable` 开机自启；各服务 `restart: unless-stopped`。

## 三·五、2026-11-19 省市区与 IP 归属地部署记录

| 项 | 内容 |
| --- | --- |
| 新表 | `pm_region`（省 34 / 市 366 / 县 3439），脚本 `sql/pets-me-region.sql` |
| 补列 | `posts.province_id`、`posts.province_name` + `idx_posts_province`（脚本内幂等补列） |
| 菜单 | `sql/pets-me-community-menus.sql`（21031 省市区维护 + 21032–21034 按钮） |
| 新增接口 | `GET /api/v1/regions/tree`、`GET /api/v1/regions/locate`（匿名）、`/pet-admin/region/*` |
| 数据文件 | `ip2region_v4.xdb`（约 11 MB）打进两个 jar，部署后 front/admin 各占约 11 MB 堆 |

执行顺序（已在生产执行，均为幂等脚本）：

```bash
docker cp sql/pets-me-region.sql petsme-mysql:/tmp/
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-region.sql"
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
docker compose restart admin front
docker exec petsme-nginx nginx -s reload      # 重建/重启容器后必须做，否则 /prod-api/ 502
```

验证记录（2026-11-19）：

- `GET /api/v1/regions/locate?ip=60.205.106.113` → 北京市；`?ip=183.3.226.35` → 广东省深圳市；
  `?ip=8.8.8.8` → `located=false`。
- `GET /api/v1/regions/tree` → 34 省 / 366 市 / 3439 区县，`上海市` 下 `310114 嘉定区` 编码正确。
- `GET /prod-api/pet-admin/region/list?level=1` → 34 条；`?keyword=嘉定` → 唯一一条区县。

> **静态产物必须拷进原目录，不要 `mv` 目录**：nginx 的 `./web:/usr/share/nginx/html:ro` 在容器启动时
> 绑定到那个目录实例，`mv web web.bak && mv web.new web` 之后容器仍读旧目录（新 `app.*.js` 全 404，
> 但 `curl /` 依旧 200）。正确做法：
>
> ```bash
> tar xzf pets-web.tgz -C /tmp/web.new
> find /opt/pets-me/web -mindepth 1 -delete
> cp -a /tmp/web.new/. /opt/pets-me/web/
> # 或者 docker compose up -d --force-recreate nginx
> ```
>
> 验收：`grep -o 'app\.[a-z0-9]*\.js' web/index.html` 与
> `docker exec petsme-nginx sh -c "grep -o 'app\.[a-z0-9]*\.js' /usr/share/nginx/html/index.html"`
> 的 hash 必须一致。

> 注意：`docker compose up -d` 重建容器会换容器 IP，而 nginx 的 `proxy_pass http://admin:8080/`
> 只在配置加载时解析一次，必须 `nginx -s reload`，否则 `/prod-api/` 全部 502（2026-11-19 实际踩到）。

## 三·六、2026-11-19 二次升级：契约缺口补齐

| 项 | 内容 |
| --- | --- |
| 新表 | `post_pets`（帖子关联宠物，联合主键 `(post_id, pet_id)` + `sort_order`），由 `sql/pets-me-community.sql` 创建（全部 `IF NOT EXISTS`，可整文件重放） |
| 新增接口 | `GET /api/v1/community/votes/participated`；发帖 `petIds`/`petCategoryL1Ids`；`PostView.petIds/linkedPets`；`TimelineEventView.photoFiles` |
| 前端 | 管理端内容页新增「IP 属地」列；小程序关闭最后两个 Mock（参与投票、时间线编辑） |

执行步骤（已执行）：

```bash
docker cp sql/pets-me-community.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community.sql"
# 注意：静态产物必须拷进原目录（见下方 bind mount 说明）
tar xzf pets-web2.tgz -C /tmp/web.build
find web -mindepth 1 -delete && cp -a /tmp/web.build/. web/
docker compose restart admin front
docker exec petsme-nginx nginx -s reload
```

验证记录（2026-11-19）：

- `/api/v1/community/votes/participated` 匿名 401、登录可分页返回；`/v3/api-docs` 路径数 54。
- `/pet-admin/posts/list` 返回 `provinceId`/`provinceName`（插入临时行验证后已清理）。
- 表数量 68，`post_pets` 存在；前端 `index.html` 的 chunk hash 与本地新构建一致。

## 三·七、2026-11-20 管理端查看与导出补全

| 项 | 内容 |
| --- | --- |
| 新增接口 | `/pet-admin/content/{posts,posts/{id},pets,pets/{id},media}` 聚合查询；`/pet-admin/content/{posts,pets,votes,media,audit-tasks,reports,regions,phone-whitelist,registered-users}/export` 共 9 个 Excel 导出 |
| 新增页面能力 | 内容页四页签（帖子/宠物/投票/媒体）：缩略图与放大预览、帖子详情与编辑/下架/删除、宠物详情（相册/健康/时间线/共养）、筛选、导出；审核/举报/注册用户/省市区/白名单补导出；「数据总览」菜单开放并支持 CSV/JSON 导出 |
| 数据变更 | 仅菜单：`sql/pets-me-community-menus.sql`（21019 数据总览 visible=0） |

执行步骤（已执行）：

```bash
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
# web 产物拷进原目录（bind mount，不能 mv）
tar xzf pets-web3.tgz -C /tmp/web.build && find web -mindepth 1 -delete && cp -a /tmp/web.build/. web/
docker compose restart admin
docker exec petsme-nginx nginx -s reload
```

验证记录（2026-11-20）：

- `/pet-admin/content/posts` 返回真实数据：帖子 #2（照片 1 张、IP 属地「北京市」、作者昵称、状态 pending）。
- `/pet-admin/content/media` 返回带可访问地址与上传人的媒体行。
- 9 个导出接口均返回 `Microsoft OOXML`（xlsx），帖子导出行含 IP 属地与图片数。
- 菜单 21019 已变为可见（数据总览）。

## 三·八、2026-11-20 用户管理：封禁/解封与登录态复核

| 项 | 内容 |
| --- | --- |
| 新表 | `pm_user_status_logs`（小程序用户封禁/解封审计：前后状态、原因、操作人快照），脚本 `sql/pets-me-front-auth.sql`（全部 `CREATE TABLE IF NOT EXISTS`，可整文件重放） |
| 新增接口 | `POST /pet-admin/users/{userId}/status`（封禁/解封，`pets:user:edit`）、`GET /pet-admin/users/{userId}/status-logs`、`GET /pet-admin/users/{userId}/content?type=posts|pets` |
| 登录态变更 | `ruoyi-front` 校验 Token 时回库复核 `pm_user.status` 与「登录时间之后是否有封禁/解封」，命中即删 Redis 登录态并返回 401/`1002` |
| 菜单 | `sql/pets-me-community-menus.sql`：21030 改名「用户管理」，新增按钮 21035「用户封禁/解封」（`pets:user:edit`） |
| 产物 | `jars/ruoyi-admin.jar`、`jars/ruoyi-front.jar`（同版本重建）、`web/`（`app.3fd17a50.js`） |

执行步骤（已执行）：

```bash
# 1) 建表 + 菜单（两个脚本都幂等）
docker cp sql/pets-me-front-auth.sql petsme-mysql:/tmp/
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-front-auth.sql"
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
# 2) 换 jar（旧件留 .bak3）
cd jars && cp ruoyi-admin.jar ruoyi-admin.jar.bak3 && cp ruoyi-front.jar ruoyi-front.jar.bak3
mv ruoyi-admin.jar.new ruoyi-admin.jar && mv ruoyi-front.jar.new ruoyi-front.jar
# 3) 静态产物拷进原目录（bind mount，不能 mv）
tar xzf /tmp/pets-web4.tgz -C /tmp/web.build && find web -mindepth 1 -delete && cp -a /tmp/web.build/. web/
# 4) 重启 + reload（两个服务各需约 60–70 秒；未启动完就 reload 会得到 502）
docker compose restart admin front && sleep 60
docker exec petsme-nginx nginx -s reload
```

验证记录（2026-11-20，生产实测）：

- 表数量 68 → 69，`pm_user_status_logs` 的 CHECK 约束生效；菜单 21030/21035 权限分别为 `pets:user:list`/`pets:user:edit`。
- `/pet-admin/users/list` 返回真实用户（脱敏手机号）；`/pet-admin/users/1/content?type=posts` 返回 2 条（含 pending 投票），`type=pets` 返回 1 条。
- 封禁（原因必填）：`POST /pet-admin/users/1/status {"status":"disabled","reason":"…"}` → `code=200`、返回 `accountStatus=disabled`、`pm_user_status_logs` 落 1 条（操作人 `admin`）。
- 封禁即时生效：同一登录态立刻请求 `GET /api/v1/users/me` → HTTP 401 + `code=1002`，Redis `ruoyi:front:login_tokens:{jti}` 被删除（`EXISTS` = 0）。
- 解封后用**新签发**登录态访问 `GET /api/v1/users/me` → HTTP 200、`accountStatus=active`；**旧登录态仍 401**（已删除，需重新登录），符合「解封不恢复旧 token」。
- 边界：重复封禁、原因为空白、目标用户不存在均被拒绝（RuoYi `AjaxResult`：HTTP 200 + `code=500` + 可展示 `msg`，业务码在管理端信封中不体现，已登记到 `docs/code-registry/changelog.md` 待整理清单）。
- 审计留痕：本轮验收在用户 #1 上留下 2 条 `pm_user_status_logs`（封禁 + 解封，原因前缀「部署验收」），用于证明留痕真实有效，未删除。

> **踩坑**：`cp /tmp/pets-front-auth.sql sql/` 会把文件落到 `sql/pets-front-auth.sql`（少了 `me-`），
> 随后 `docker cp sql/pets-me-front-auth.sql` 复制的仍是旧文件，导入「成功」但表不存在。
> 覆盖 SQL 时必须写全目标文件名，并在导入后立刻 `SHOW TABLES LIKE` 复核。

## 三·九、2026-11-20 审核重提、档案隐私与站内信

| 项 | 内容 |
| --- | --- |
| 数据变更 | `sql/pets-me-content-review-2026-11-20.sql`：`messages.target_type` CHECK 扩到 `post_review`/`vote_review`，`audit_tasks` 增加 `parent_audit_id` + `idx_audit_parent`/`idx_audit_trace`；`sql/pets-me-pet-profile-2026-11-20.sql`：`pets.neutered_visible`（默认 0）/`wall_public`（默认 1） |
| 新增接口 | `PUT /api/v1/community/posts/{postId}/resubmit`、`PUT /api/v1/community/votes/{voteId}/resubmit`；`GET /pet-admin/messages/list`、`GET /pet-admin/messages/stats`、`POST /pet-admin/messages/send` |
| 字段变更 | `PetSummary` 增加 `isNeuteredVisible`/`wallPublic`，`neutered` 改为可空；`PetPopularity` 增加 `weekEnd`/`updatedAt`；图片机审子任务落 `audit_tasks.target_type=image` + `parent_audit_id` |
| 修复 | `CONTENT_REVIEW_STATE_INVALID` 未映射到 409（重提非驳回内容返回 500）；已并入冲突分支 |
| 菜单 | `sql/pets-me-community-menus.sql`：新增 21036「站内信」（`pets:message:list`）与 21037「发送站内信」（`pets:message:send`） |
| 前端 | 29 个 Mock 全部关闭（含 `community.review-detail`/`community.resubmit-post`/`vote.review-detail`/`vote.resubmit-vote`）；管理端新增站内信页面、内容页宠物隐私列、审核队列父任务列 |

执行步骤（已执行）：

```bash
# 1) 两个结构升级脚本（各执行一次，不做重复重放）
docker cp sql/pets-me-content-review-2026-11-20.sql petsme-mysql:/tmp/
docker cp sql/pets-me-pet-profile-2026-11-20.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-content-review-2026-11-20.sql"
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-pet-profile-2026-11-20.sql"
# 2) 菜单（幂等）
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
# 3) 换 jar（旧件 .bak4）
cd jars && cp ruoyi-admin.jar ruoyi-admin.jar.bak4 && cp ruoyi-front.jar ruoyi-front.jar.bak4
mv ruoyi-admin.jar.new ruoyi-admin.jar && mv ruoyi-front.jar.new ruoyi-front.jar
# 4) 静态产物拷进原目录（bind mount，不能 mv）
tar xzf /tmp/pets-web5.tgz -C /tmp/web.build && find web -mindepth 1 -delete && cp -a /tmp/web.build/. web/
# 5) 重启并 reload（两个服务各需 60-70 秒，未启动完 reload 会 502）
docker compose restart admin front && sleep 65
docker exec petsme-nginx nginx -s reload
```

环境变量：`wechat.content-security.callback-token` 使用 `WECHAT_CALLBACK_TOKEN`（默认空）。生产
`WECHAT_CONTENT_SECURITY_ENABLED=false`，回调地址 `POST /api/v1/wechat/callback/content-security` 仅在开启机审后生效；
开启前必须在微信后台填同一 Token，否则回调签名校验不通过。

验证记录（2026-11-20，生产实测，数据已清理）：

- 表结构：`pets.wall_public`（默认 1）/`neutered_visible`（默认 0）、`audit_tasks.parent_audit_id`+`provider_trace_id` 索引、
  `ck_messages_target_type` 含 `post_review`/`vote_review`；菜单 21036/21037 入库。
- 档案隐私：作者创建 `isNeuteredVisible=false, wallPublic=false` 的宠物后，作者视角 `neutered=true`、`photos=1`、`wall=1-a`；
  匿名访客 `neutered=null`、`photos=[]`、`wall=null`，封面 `avatarUrl` 仍可读；`/pets/{id}/popularity` 返回
  `weekStart=2026-11-16`、`weekEnd=2026-11-22`、`updatedAt=2026-11-20T16:50:18+08:00`。
- 审核重提：生产 `PET_AUDIT_AUTO_APPROVE=false`，发帖落 `pending`（audit #3）；管理端驳回（原因「验收：图片含敏感信息」）后
  作者读到 `reviewStatus=rejected` + 原因 + `reviewedAt`，匿名 Feed 不含该帖；`PUT /community/posts/{id}/resubmit` 同 ID 回到
  `pending`、正文被替换、`audit_tasks` 由 1 条变 2 条（旧驳回任务保留），`messages` 生成 `target_type=post_review` 审核消息。
- 站内信：`GET /pet-admin/messages/stats` 返回 `{total,unread,interaction,service,system}`；`POST /pet-admin/messages/send`
  向用户 #1 发送系统通知后，`/pet-admin/messages/list` 带昵称回显，小程序 `GET /api/v1/messages` 立即收到该消息。
- 清理：验收帖/宠物/站内信与孤儿审核任务已删除，生产恢复为 posts 2 / pets 1 / messages 0 / audit_tasks 2。
- 踩坑：`selectStats` 里 `AS system`/`AS service` 在 MySQL 8 触发语法错误（`system` 为保留字），已改为
  `AS interactionCount/serviceCount/systemCount` 后正常。

## 三·十、2026-11-20 页面图片配置与健康记录 8 类

| 项 | 内容 |
| --- | --- |
| 数据变更 | `sql/pets-me-page-assets-2026-11-20.sql` 建 `pm_page_assets`（按 key 配置一张或多张图片，唯一键 `(asset_key, media_file_id)`）；健康记录 8 类沿用 `sql/pets-me-care-types-2026-11-20.sql`（扩展两个 CHECK + `pets_care_type` 字典） |
| 新增接口 | 小程序匿名 `GET /api/v1/page-assets?key=&keys=`；管理端 `/pet-admin/page-assets`（list/keys/{id}/add/edit/remove/upload） |
| 前端 | 管理端新增「页面配置」页面（菜单 21038-21042），支持多图上传、排序、启停、删除与缩略图预览 |
| 修复 | 健康记录到期提醒的类型展示名改为 `PetCareTypes.labelOf`（原来非驱虫类型会写成「疫苗」） |
| 图片上传 | 走 `MediaStorageService`（类型/像素校验 + 服务端重编码 + `media_files` 落库），上传后返回 `fileId`，建配置时服务端再 `publish` |
| 管理端媒体配置 | `admin` 服务必须与 `front` 共用媒体目录与公开地址：compose 增加 `PET_MEDIA_LOCAL_ROOT=/data/media`、`PET_MEDIA_PUBLIC_BASE_URL`（取 `.env`）与卷 `media-data:/data/media`；`ruoyi-admin` 的 `application.yml` 补 `pets.media.*`。否则管理端上传的图片会落在容器内临时目录、URL 变成 `127.0.0.1:8081`，重启即丢 |

执行步骤（已执行）：

```bash
# 1) 页面图片配置表（可重复执行）
docker cp sql/pets-me-page-assets-2026-11-20.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-page-assets-2026-11-20.sql"
# 2) 健康记录 8 类（他人提交，本次一并上线；两个 CHECK + 字典，可重复执行）
docker cp sql/pets-me-care-types-2026-11-20.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-care-types-2026-11-20.sql"
# 3) 菜单（幂等）
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
# 4) 换 jar（旧件 .bak5）
cd jars && cp ruoyi-admin.jar ruoyi-admin.jar.bak5 && cp ruoyi-front.jar ruoyi-front.jar.bak5
mv ruoyi-admin.jar.new ruoyi-admin.jar && mv ruoyi-front.jar.new ruoyi-front.jar
# 5) 静态产物拷进原目录（bind mount，不能 mv）
tar xzf /tmp/pets-web6.tgz -C /tmp/web.build && find web -mindepth 1 -delete && cp -a /tmp/web.build/. web/
# 6) 重启 + reload
docker compose restart admin front && sleep 65
docker exec petsme-nginx nginx -s reload
```

> **踩坑**：管理端此前从不上传媒体，`pets.media.*` 只在 `ruoyi-front` 的配置里；页面配置接上传后，
> 管理端按 `PetsProperties.Media` 默认值写文件到容器内 `./data/media`，并把 URL 拼成 `http://127.0.0.1:8081`。
> 修法三件套：admin `application.yml` 补 `pets.media` 段、compose 给 admin 注入 `PET_MEDIA_*` 与共享卷、`.env` 的
> `PET_MEDIA_PUBLIC_BASE_URL` 指向对外可访问地址（2026-11-27 起为 `https://pets.zhbhm.cn`，见三·十一·一）。

验证要点：

- `GET /api/v1/page-assets?key=share-home` 匿名可读，未配置时 `images=[]`；配置后立即返回；停用后立即消失。
- 管理端上传 → 返回 `fileId/url/width/height`；同 key 重复配置同一张图被拒绝（唯一键）。
- 删除配置后图片按引用计数回收（`media_files` 未被其他业务引用时物理删除）。
- 健康记录 8 类可写入并同步 `careType` 时间线投影；到期提醒文案按类型展示（洗护不会再写成疫苗）。

## 三·十一、媒体文件实际存放位置与备份

页面配置、帖子图片、宠物照片、头像都走同一条媒体管线，落盘位置是**宿主机本地磁盘上的 Docker 命名卷**，
不在容器可写层，容器重建/重新拉镜像都不会丢图：

| 项 | 值 |
| --- | --- |
| 卷名 | `pets-me_media-data`（`docker volume inspect pets-me_media-data` 可查） |
| 宿主机路径 | `/var/lib/docker/volumes/pets-me_media-data/_data`（即 `/dev/vda1` 40G 系统盘） |
| 容器内路径 | `/data/media`，`front` 与 `admin` 挂载同一个卷 |
| 谁读谁写 | `front` 对外提供 `/media/**`（nginx `location /media/` 反代到 front）；`admin` 只写（页面配置上传） |
| 数据库 | 只存 `media_files.object_key` 与 URL 快照，文件本体在卷里 |

核对命令：

```bash
docker volume inspect pets-me_media-data --format '{{.Mountpoint}}'
docker inspect petsme-front  --format '{{json .Mounts}}' | python3 -m json.tool   # front/admin 都应看到 media-data
ls -la /var/lib/docker/volumes/pets-me_media-data/_data/2026/11 | tail
docker diff petsme-front | head        # 不应出现 /data/media/**.png，说明文件不在容器层
```

备份与恢复：

```bash
# 备份（可与每日数据库备份放一起）
tar czf /data/backup/media-$(date +%F).tgz -C /var/lib/docker/volumes/pets-me_media-data/_data .
# 恢复
tar xzf /data/backup/media-YYYY-MM-DD.tgz -C /var/lib/docker/volumes/pets-me_media-data/_data
```

> **注意**：`docker compose down -v`、`docker volume rm pets-me_media-data` 会直接删掉全部媒体文件；
> 如需改成普通目录（例如 `/opt/pets-me/media` 便于 rsync），把 compose 的 `media-data:/data/media` 换成
> `./media:/data/media`，先停 `front`/`admin`、把卷数据拷进 `./media`，再 `docker compose up -d`。

### 三·十一·一、图片地址一律存域名（2026-11-27）

图片 URL 是**上传时按 `pets.media.public-base-url` 拼好、以快照形式落库**的（`media_files.url` 及
`posts.cover_url`/`post_images.image_url`/`pet_photos.url`/`pets.avatar_url`/`pm_user_profile.avatar_url`/
`pm_page_assets.url`/`vote_images.url` 等），所以换域名必须「改配置 + 刷存量」两步都做，只改配置只影响新图。

| 项 | 值 |
| --- | --- |
| 旧值 | `http://60.205.106.113:8080`（公网 IP，小程序要求 HTTPS 合法域名，加载会失败） |
| 新值 | `https://pets.zhbhm.cn`（小程序 API 域名，网关原样透传到 `petsme_front:8081`，`/media/**` 免鉴权） |
| 环境变量 | `.env` 的 `PET_MEDIA_PUBLIC_BASE_URL`、`PET_DEFAULT_AVATAR_URL`（后者原来没注入 compose，用的是代码默认值 `http://127.0.0.1:8081/media/default-avatar.png`，客户端根本连不上） |
| 默认头像 | `/data/media/default-avatar.png`（240×240，主色浅底 `#f4e2d9` + 爪印 `#9f3e2d`，与 `pm-avatar` 的兜底样式一致）；仓库留档 `deploy/media/default-avatar.png`，服务器留档 `/opt/pets-me/default-avatar.png`，卷被重建后用 `docker compose cp default-avatar.png front:/data/media/` 放回 |

compose 的 `front` 与 `admin` 两段都必须有这两个变量（admin 负责页面配置上传，落库的 URL 同样要域名）。
仓库的 `backend/docker/docker-compose.yml` 与服务器 `/opt/pets-me/docker-compose.yml` 都已补齐；漏了任一段，
从仓库重新部署时这个 bug 会原样重现。

存量刷新（幂等，可重跑）：

```bash
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me' <<'SQL'
START TRANSACTION;
UPDATE media_files       SET url       = REPLACE(REPLACE(url,'http://60.205.106.113:8080','https://pets.zhbhm.cn'),'http://60.205.106.113:8081','https://pets.zhbhm.cn') WHERE url LIKE '%60.205.106.113%';
UPDATE posts             SET cover_url = REPLACE(REPLACE(cover_url,'http://60.205.106.113:8080','https://pets.zhbhm.cn'),'http://60.205.106.113:8081','https://pets.zhbhm.cn') WHERE cover_url LIKE '%60.205.106.113%';
UPDATE post_images       SET image_url = REPLACE(REPLACE(image_url,'http://60.205.106.113:8080','https://pets.zhbhm.cn'),'http://60.205.106.113:8081','https://pets.zhbhm.cn') WHERE image_url LIKE '%60.205.106.113%';
UPDATE pet_photos        SET url       = REPLACE(url,'http://60.205.106.113:8080','https://pets.zhbhm.cn') WHERE url LIKE '%60.205.106.113%';
UPDATE pets              SET avatar_url= REPLACE(avatar_url,'http://60.205.106.113:8080','https://pets.zhbhm.cn') WHERE avatar_url LIKE '%60.205.106.113%';
UPDATE pm_page_assets    SET url       = REPLACE(url,'http://60.205.106.113:8080','https://pets.zhbhm.cn') WHERE url LIKE '%60.205.106.113%';
UPDATE vote_images       SET url       = REPLACE(url,'http://60.205.106.113:8080','https://pets.zhbhm.cn') WHERE url LIKE '%60.205.106.113%';
UPDATE pm_user_profile   SET avatar_url= REPLACE(REPLACE(avatar_url,'http://127.0.0.1:8081','https://pets.zhbhm.cn'),'http://60.205.106.113:8080','https://pets.zhbhm.cn') WHERE avatar_url LIKE '%127.0.0.1:8081%' OR avatar_url LIKE '%60.205.106.113%';
COMMIT;
SQL
# 生效：改 .env 后必须重建容器（restart 不会重新读 .env）
docker compose up -d front admin
```

查找「还有哪些列存了旧地址」的通用办法（遍历全库文本列；`sys_oper_log.json_result` 是历史审计，不要改）：

```bash
docker compose exec -T mysql sh -c 'mysql -N -B -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT table_name, column_name FROM information_schema.columns WHERE table_schema=\"pets_me\" AND data_type IN (\"char\",\"varchar\",\"text\",\"mediumtext\",\"longtext\",\"json\")"' 2>/dev/null \
| python3 -c '
import sys
parts=[]
for line in sys.stdin:
    t,c=line.rstrip("\n").split("\t")
    parts.append(f"SELECT \x27{t}.{c}\x27 AS col, COUNT(*) AS n FROM `{t}` WHERE `{c}` LIKE \x27%60.205.106.113%\x27 OR `{c}` LIKE \x27%127.0.0.1:8081%\x27 HAVING n > 0")
print(" UNION ALL ".join(parts)+";")' > /tmp/q.sql
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me -t' < /tmp/q.sql 2>/dev/null
```

本次实跑命中 8 张业务表（另有 `sys_oper_log` 未动），刷新后再查一次应全为 0。

验证要点：

- `POST /api/v1/media/images` 返回 `url` 形如 `https://pets.zhbhm.cn/media/2026/11/<uuid>.png`，且该 URL 直接 `curl` 得 200。
- `GET /api/v1/users/me` 的 `avatarUrl`、`GET /api/v1/community/feed` 的 `coverUrl` 均为域名。
- `https://pets.zhbhm.cn/media/default-avatar.png` 返回 200。

## 三·十二、2026-11-23 分享配置契约收口、用户统计四口径与联调登录

| 项 | 内容 |
| --- | --- |
| 数据变更 | `sql/pets-me-share-config-2026-11-20.sql`（建 `pm_share_config` + 旧 key 幂等迁移 + 种子）、`sql/pets-me-user-content-stats-2026-11-23.sql`（回填 `pm_user_profile.post_count/like_count/created_vote_count`）、`sql/pets-me-community-menus.sql`（菜单 21043-21046） |
| 接口变更 | `GET /api/v1/share-configs?key=` 上线（匿名，key 为 `share-home`/`share-mine`；缺参数或非法 key 返回 400/`1001`，未配置返回 `code=0` 且无 `data` 字段）；`POST /api/v1/auth/dev/login` 上线（默认关闭，`X-Dev-Login-Secret` 校验，错误码 `1206`） |
| 字段变更 | `/users/me` 与公开主页 `stats` 增加 `participatedVoteCount`、`petLikeCount`，`postCount` 仅统计图片帖子；`/pet-admin/users/*` 增加 `appId/openid/unionid` |
| 管理端 | 页面配置上传弹窗的配置 key 改为文本框直填（无 key 字典）；用户管理列表/详情展示小程序身份 |
| 环境变量 | front 新增 `RUOYI_FRONT_DEV_LOGIN_ENABLED`（本次 `true`）、`RUOYI_FRONT_DEV_LOGIN_SECRET`（本次已生成，仅存服务器 `.env`）、`RUOYI_FRONT_DEV_LOGIN_ALLOW_CREATE`（`true`）；compose 的 `front` 段同步 |
| 产物 | `jars/ruoyi-admin.jar`、`jars/ruoyi-front.jar`（本地 JDK 21 构建）、`web/`（`app.deff7012.js`） |

执行步骤（已执行）：

```bash
# 1) 三个 SQL（幂等）
for f in pets-me-share-config-2026-11-20.sql pets-me-user-content-stats-2026-11-23.sql pets-me-community-menus.sql; do
  docker cp sql/$f petsme-mysql:/tmp/
  docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/$f"
done
# 2) 静态产物拷进原目录（bind mount，不能 mv）
rm -rf /tmp/web.new && mkdir -p /tmp/web.new && tar xzf /tmp/pets-web-20261123.tgz -C /tmp/web.new
find web -mindepth 1 -delete && cp -a /tmp/web.new/. web/
# 3) 换 jar（本次直接覆盖，未留 .bak）
# 4) 重启 + reload（两服务各约 60-70 秒）
docker compose restart admin front && sleep 75
docker exec petsme-nginx nginx -s reload
```

> **本次踩坑（务必记住）**：`docker compose restart` **不会**重新读取 `.env`/compose 的 `environment`——
> 容器沿用创建时的环境变量。新增环境变量的正确做法是 `docker compose up -d --force-recreate front`；
> 重建后容器 IP 变化，必须再 `docker exec petsme-nginx nginx -s reload`，否则 `/api/v1/` 与 `/media/` 502。
> 另外：`ecs_upload` 直传 `jars/ruoyi-*.jar` 会**原地覆盖**正在运行的 jar 文件（本次运行中进程未崩，
> 但下次应先传 `*.jar.new` 再 `mv`）。

验证记录（2026-11-23，生产实测）：

- `GET /api/v1/share-configs?key=share-home` → `{"configKey":"share-home","enabled":true,"title":"Pets Me｜小世界，大陪伴。","imageUrl":"/static/images/share-default.jpg","link":"/pages/community/index"}`，HTTP 200，无需 Token。
- 同一接口：未配置 key → `{"code":0,"msg":"success"}`（无 `data`）；缺参数 / `Share_Home` → HTTP 400 + `1001`。
- 计数回填：用户 #1 由 `post_count=0, like_count=0` 修正为 `post_count=1, like_count=1`（1 条已发布图片帖、1 个赞）；
  `GET /api/v1/users/1/profile` 的 `stats` 返回 `postCount=1, likeCount=1, petLikeCount=0, followerCount=0`。
- `POST /api/v1/auth/dev/login`（带 `X-Dev-Login-Secret`）→ `code=0`，返回 Token（297 字符）与 `userId/appId/openid/unionid/created=true`；
  落库 `pm_user(openid=devlogin-openid-0001, unionid=devlogin-unionid-0001)`；重复调用 `created=false` 且 `unionid` 未被覆盖；
  不带密钥 / 错密钥 → HTTP 403 + `1206`。
- `GET /api/v1/users/me`（联调 Token）→ `stats` 七字段齐全（含 `participatedVoteCount`、`petLikeCount`）。
- 管理端 `/prod-api/pet-admin/users/list` 返回 `appId/openid/unionid`；`/pet-admin/share-configs/list` 返回 2 条（share-home/share-mine）；
  菜单 21043-21046 权限正确；`web/index.html` 与容器内 `app.deff7012.js` 一致。
- 联调账号保留：`pm_user.id=999999913`（openid `devlogin-openid-0001`，未注册状态）；
  若要联调需注册接口，用白名单手机号 `185****2730` / `185****0081` 之一调用 `POST /auth/register`。

## 三·十三、2026-11-23 页面配置跳转、协议配置与用户设置

| 项 | 内容 |
| --- | --- |
| 数据变更 | `sql/pets-me-page-assets-jump-2026-11-23.sql`（`pm_page_assets` 加 `jump_type`/`jump_path` + CHECK，一次性）、`sql/pets-me-policy-2026-11-23.sql`（建 `pm_policy` + 3 条首期协议 + 菜单 21047-21050，可重复执行）、`sql/pets-me-user-setting-2026-11-23.sql`（建 `pm_user_setting`，可重复执行） |
| 接口变更 | 页面配置新增 `jumpType`（`none/page/tab/webview/copy`）/`jumpPath`（小程序 `GET /api/v1/page-assets` 与管理端 list/详情同步返回）；新增匿名 `GET /api/v1/policies`、`GET /api/v1/policies/{keyword}`（未找到/停用 404 + `2008`）；新增 `GET/PATCH /api/v1/users/me/settings`（`themeKey` 缺省不改、空串清空、未开放键 400 + `1005`）；管理端新增 `/pet-admin/policies/*`（`pets:policy:*`） |
| 管理端 | 「页面配置」页增加跳转方式/路径表单与列表列；新增「协议配置」页（菜单 21047-21050，含富文本编辑与预览）；「数据总览」新增 `policies`（可写）与 `user-settings`（只读）两个资源 |
| 依赖 | `ruoyi-pets` 新增 jsoup 1.16.1，`support/HtmlSanitizer` 统一做协议正文白名单过滤 |
| 产物 | `jars/ruoyi-admin.jar`、`jars/ruoyi-front.jar`（本地 JDK 21 构建）、`web/`（含 `chunk-83a83b64`（协议配置）、`chunk-d2163e56`（页面配置）），旧 web 备份 `web.bak.1795431725` |

执行步骤（已执行）：

```bash
cd /opt/pets-me
PW=$(grep '^MYSQL_ROOT_PASSWORD' .env | cut -d= -f2)
# 1) 三个 SQL（前两个分别是一次性 ALTER 与幂等建表/种子/菜单）
docker exec -i petsme-mysql mysql -uroot -p"$PW" --default-character-set=utf8mb4 pets_me < sql/pets-me-page-assets-jump-2026-11-23.sql
docker exec -i petsme-mysql mysql -uroot -p"$PW" --default-character-set=utf8mb4 pets_me < sql/pets-me-policy-2026-11-23.sql
docker exec -i petsme-mysql mysql -uroot -p"$PW" --default-character-set=utf8mb4 pets_me < sql/pets-me-user-setting-2026-11-23.sql
# 2) 静态产物：先备份再整目录替换（web 由 nginx 容器挂载）
cp -a web web.bak.$(date +%s)
rm -rf web.new && mkdir -p web.new && tar -xzf ruoyi-ui-dist-2026-11-23.tar.gz -C web.new
rm -rf web && mv web.new web && chown -R 501:games web
docker compose restart nginx
# 3) 换 jar（覆盖前先停服务，避免运行中覆盖）与重启
docker compose stop admin front && docker compose start admin front && sleep 75
```

验证记录（2026-11-23，测试环境实测）：

- 页面配置跳转：`PUT /pet-admin/page-assets` 把行 4 配成 `page` + `/packages/community/pages/ranking/index?period=week` →
  `GET /api/v1/page-assets?key=share-mine` 返回 `jumpType=page, jumpPath=...`；
  `tab` 带 query、`weapp` 未知类型、`javascript:` 网页地址均被拒（HTTP 400 + 中文提示）；
  改回 `none` 时 `jumpPath` 自动清空。
- 新建 `home-banner`（复用 `fileId=10`）→ 小程序读到带跳转的 banner → 删除后返回空数组，
  同时 `media_files.id=10` 仍在（被 `share-home` 引用，未被引用计数误删）。
- 协议：`GET /api/v1/policies` 返回 `privacy/community-guidelines/disclaimer`；新建 `return-refund`（正文含 `<script>`）
  → 入库与下发正文均为 `<p>正文</p>`（脚本被剥离）；改关键字、停用 `privacy`、删除 `privacy` 均被拒；
  删除 `return-refund` 后小程序详情 404 + `2008`。
- 用户设置：`GET` 首次 `themeKey=null` → `PATCH theme-03` 落库 → `PATCH ""` 清空后**重新 GET 仍为 null**
  （验证清空真的写库：MyBatis-Plus `updateById` 会忽略 null 字段，已改为显式 `updateTheme`）；
  `theme-04`（预留键）→ HTTP 400 + `1005`。
- 管理端：`/prod-api/pet-admin/policies/list` 3 条、`/pet-admin/page-assets/list` 返回 `jumpType/jumpPath`、
  `/pet-admin/{policies,user-settings}/list` 通用资源可用；`web/chunk-83a83b64`、`chunk-d2163e56` 均 200，`index.html` 引用一致。
- 已知遗留：`pm_page_assets` 里仍有历史 `share-home`/`share-mine` 两行（图片+尺寸），按新定位已属分享配置职责范畴，
  前端未消费该 key，保留未删；确认无用后可在「页面配置」页删除（图片仍被 `pm_share_config` 静态图引用时不会误删）。

## 三·十四、2026-11-30 时间线「错位时空」分组（契约 v0.26）

| 项 | 内容 |
| --- | --- |
| 数据变更 | `sql/pets-me-timeline-spacetime-2026-11-30.sql`（一次性）：`pet_timeline_events` 加 `spacetime_group_id VARCHAR(64) NULL` + `ck_pet_timeline_spacetime_manual`（只允许 `origin=manual` 带值）+ 索引 `idx_pet_timeline_spacetime(pet_id, spacetime_group_id)`；`idx_pet_timeline_order` 重建为 `(pet_id, occurred_at DESC, id DESC)`，`created_at` 不再参与排序 |
| 接口变更 | 新增匿名 `GET /api/v1/pets/{petId}/timeline/spacetime-groups/{groupId}`（`TimelineSpacetimeGroup`，可见记录不足 2 条或组不属于该宠物返回 404 + `4011`）；`POST /api/v1/pets/{petId}/timeline/nodes` 新增可选 `spacetimeSourceId`（同事务建组/入组，非法来源 409 + `4010`）；`TimelineEventView` 增加 `spacetimeGroupId`、`spacetimeVisibleCount` |
| 排序 | 主时间线与整组读取统一 `occurred_at DESC, id DESC`，同一发生时间不再按 `created_at` 排序 |
| 产物 | `jars/ruoyi-front.jar`（旧件 `ruoyi-front.jar.bak7`）、`jars/ruoyi-admin.jar`（旧件 `ruoyi-admin.jar.bak6`），`ruoyi-ui` 未变 |

执行步骤（已执行）：

```bash
cd /opt/pets-me
PW=$(grep '^MYSQL_ROOT_PASSWORD' .env | cut -d= -f2)
docker exec -i petsme-mysql mysql -uroot -p"$PW" --default-character-set=utf8mb4 pets_me < sql/pets-me-timeline-spacetime-2026-11-30.sql
docker compose restart front admin && sleep 70
```

验证记录（2026-11-30，生产环境实测，联调登录建临时账号后已清理）：

- 结构：`pet_timeline_events` 出现 `spacetime_group_id`，索引为 `idx_pet_timeline_order`（`pet_id,occurred_at,id`）、
  `idx_pet_timeline_spacetime`（`pet_id,spacetime_group_id`）；存量 1 条孤儿事件未受影响。
- 建组：先建普通节点 A（`spacetimeGroupId=null`、`spacetimeVisibleCount=0`），再带 `spacetimeSourceId=A` 建节点 B
  → 返回 `spacetimeGroupId=5eaf2b12-…`、`spacetimeVisibleCount=2`，A 也被回填同一组 ID。
- 整组读取：打开时间线总开关后匿名 `GET .../spacetime-groups/{id}` → `code=0`，`events=[5,4]`（同一发生时间按 ID 倒序）、
  `spacetimeVisibleCount=[2,2]`；总开关关闭时同一请求返回 404 + `4011`（访客看不到任何节点）。
- 非法关联源：`spacetimeSourceId=99999999` → HTTP 409 + `4010`。
- 自动解散：删除组内一条后，剩余节点 `spacetimeGroupId=null`、`spacetimeVisibleCount=0`，整组读取 404 + `4011`。
- 回归：`mvn -pl ruoyi-pets,ruoyi-front test` 全绿（70 例，含新增 `TimelineSpacetimeIntegrationTest`），OpenAPI 快照已重新生成。
- 清理：冒烟用的 `pm_user`/`pm_user_profile`/`pet_timeline_events`/`media_files` 及媒体文件已删除，
  用户数与媒体数回到部署前（4 / 13）。

## 三·十五、2026-12-01 修复照片墙保存 400（`PUT /pets/{petId}/wall`）

| 项 | 内容 |
| --- | --- |
| 现象 | 小程序「照片墙」页保存时报错，网关访问日志 `PUT /api/v1/pets/1/wall` 连续 3 次 400（响应 73 字节），前端只提示「保存没有完成」 |
| 根因 | 保存照片墙是两步写入：先 `PATCH /pets/{petId}` 整体替换照片，再 `PUT /pets/{petId}/wall`。旧实现 `PATCH` 里把 `pet_photos` **整表删除再插入**，同一批照片也换了主键，于是第二步携带的（先前读到的）`pet_photos.id` 全部失效 → `1001 单图模板照片必须来自该宠物已有照片`；同时 `PATCH` 无条件删除照片墙，重复保存会把已存好的墙清空 |
| 修复 | `PetService#syncPhotos`：整体替换时按 `media_file_id` 复用原 `pet_photos.id`（顺序与内容仍按请求整体覆盖，只有新增照片分配新 ID）；`PetService#pruneWall`：仅当墙体引用的照片确实被删除才重置照片墙 |
| 数据变更 | 无（纯服务层逻辑，无 DDL） |
| 接口变更 | 无路径/字段变化；`PATCH /pets/{petId}` 返回的 `photos[].id` 保持稳定（契约 v0.27 §5.26.1 明确该约定） |
| 产物 | `jars/ruoyi-front.jar`（旧件 `ruoyi-front.jar.bak8`）、`jars/ruoyi-admin.jar`（旧件 `ruoyi-admin.jar.bak7`），`ruoyi-ui` 未变 |

执行步骤（已执行）：

```bash
cd /opt/pets-me
docker compose restart front admin && sleep 70
docker exec petsme-front md5sum /app/app.jar   # 必须与本地构建一致
```

验证记录（2026-12-01，生产环境实测，临时账号数据已清理）：

- 照片 ID 稳定：新建宠物（2 张照片，`pet_photos.id=16,17`）后整体替换同一批照片，ID 仍为 `16,17`（修复前会变成新 ID）。
- 第二步成功：用替换前读到的 `16,17` 调 `PUT /api/v1/pets/6/wall` → `200 {"code":0}`，返回 `layoutId=3-a`、`photoIds=["16","17","16"]`（修复前为 `400 {"code":1001}`）。
- 重复保存照片不再清空照片墙：再 PATCH 一次同一批照片后，`GET /pets/6` 仍返回 `layoutId=3-a` 的墙。
- 悬挂引用仍会清理：删掉被墙体引用的照片后，该宠物的墙行被删除，单图时按契约回落到默认 `1-a`。
- 回归：`mvn -pl ruoyi-pets,ruoyi-front test` 全绿（71 例，含新增 `PetWallIntegrationTest`）。
- 麦麦（`pet=1`）：日志里 3 次 400 均发生在 `PATCH` 之后；其照片仍为 2 张、无照片墙行，修复后可直接保存。

## 四、本地构建环境

| 工具 | 版本/路径 |
| --- | --- |
| JDK | 21（`/opt/homebrew/opt/openjdk@21`；本机默认是 8，必须显式 `JAVA_HOME`） |
| Maven | 3.10.1 |
| Node | 22 + `NODE_OPTIONS=--openssl-legacy-provider`（vue-cli 4 / webpack 4 必需） |

构建命令：

```bash
# 后端
cd backend && JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl ruoyi-admin -am package -DskipTests        # 或 -pl ruoyi-front

# 管理端页面
cd backend/ruoyi-ui && NODE_OPTIONS=--openssl-legacy-provider npm run build:prod
```

## 五、当前状态与未完成项

- 已部署并验证：管理端页面、管理端 API、小程序 API 公网可访问；`admin/admin123` 可登录并取得 `*:*:*`。
- **微信凭据已配置真实值**（AppID `wx1913441095e6ca44`，Secret 见服务器 `.env`），
  已验证微信链路打通：假 code 调用返回微信真实错误 `40029 invalid code`，应用映射为 `1101 登录凭证已失效`，
  证明请求已出网到微信且 appid/secret 校验通过（secret 错误会返回 `40125`）。
  手机号授权、订阅消息、内容安全仍为关闭状态（`WECHAT_*_ENABLED=false`）。
- **小程序仍需 HTTPS 域名**才能正式上线：微信只接受 `https://` 且必须是在公众平台配置过的 request 合法域名，
  裸 IP + HTTP 仅可在开发者工具「不校验合法域名」下联调。
- **管理端新增环境变量**（2026-11-20）：`RUOYI_PHONE_AES_KEY` / `RUOYI_PHONE_HMAC_KEY`，
  必须与 `ruoyi-front` 的 `RUOYI_FRONT_PHONE_AES_KEY` / `RUOYI_FRONT_PHONE_HMAC_KEY` **值相同**
  （compose 里直接用同一变量注入），否则管理端写入的白名单手机号 HMAC 索引与小程序侧对不上。
- 管理端默认口令未改，首次登录后必须修改。
- 安全组 80 未放行（见第二节）。

## 六、Web 游戏托管（/games/）

两台游戏的 Web 产物由同一台 nginx 托管，独立目录挂载，不影响管理端。

| 游戏 | 引擎 | 来源产物 | 服务器路径 |
| --- | --- | --- | --- |
| Starflip | TIC-80 | `~/ai/tic80/out/web/`（`tic80.js` + `tic80.wasm` + `cart.tic`） | `/opt/pets-me/games/starflip/` |
| 霓虹突围 Neon Rush | Godot 4 | `~/ai/game/godot/export/web/`（`index.{html,js,wasm,pck}`） | `/opt/pets-me/games/neon-rush/` |

实现要点（踩过的坑都在这里）：

1. **挂载点不能嵌套**：`/usr/share/nginx/html` 已是只读挂载，再在其下挂 `games` 会报
   `mkdir ... read-only file system`。改为挂到 `/srv/games`，用 `alias` 映射。
2. **location 里不要写 `types {}`**：在 location 内声明 `types` 会**整体替换**继承来的
   `mime.types`，导致 js/html/wasm 全变成 `application/octet-stream`（Godot 的
   `WebAssembly.instantiateStreaming` 需要 `application/wasm`）。`.pck` 交给全局 `default_type` 即可。
3. **单文件 bind mount 换文件后必须重启容器**：替换宿主机上的 `default.conf` 后
   `nginx -s reload` **读到的还是旧 inode**，必须 `docker compose restart nginx`。
4. 文件权限：`nginx` worker 以非 root 运行，静态文件需 `a+rX`，
   否则表现为 **403 而非 404**。
5. 已在 `/games/` 加 `COOP: same-origin` + `COEP: require-corp`。本 Godot 导出为
   `thread_support=false`，不加也能跑；加上更稳。注意 `SharedArrayBuffer` 需要安全上下文，
   若将来改成多线程导出，则**必须上 HTTPS**，否则单线程降级或直接失败。

## 七、手机号白名单运维（小程序手工认证）

小程序当前唯一的手机号验证入口是白名单手工认证：用户在「手机号注册」浮层填 11 位大陆手机号，
服务端依次校验格式 → 入口开关 → 白名单 → 账号状态 → 手机号唯一性，通过后绑定并刷新登录态。

### 7.1 日常维护（推荐：管理端页面）

管理端 <http://60.205.106.113:8080/> →「宠物社区 → 手机号白名单」（菜单 21026，权限 `pets:phoneWhitelist:*`）：

- 新增：输入 11 位手机号 + 备注（可选过期时间），保存后**立即生效**，不需要重启任何服务；
- 停用/启用：列表内开关，停用后该号立刻不能完成认证；
- 删除：物理删除，删除后无法再认证；页面只显示脱敏号（`138****0000`），换号请先删后加。

底层判定 = 数据库 `pm_phone_whitelist` 中「启用且未过期」的号码 **∪** 环境变量应急白名单。

### 7.2 应急兜底（环境变量）

管理端不可用时，可临时在 `/opt/pets-me/.env` 追加号码后重建 front：

```bash
cd /opt/pets-me
sed -i 's|^RUOYI_FRONT_MANUAL_PHONE_WHITELIST=.*|RUOYI_FRONT_MANUAL_PHONE_WHITELIST=13800000000,13900001111|' .env
docker compose up -d front     # 改 env 必须重建容器，restart 不会重新读 .env
```

用完记得清空，让数据库白名单重新成为唯一来源。

### 7.3 验证与排错

```bash
# 未带 token：应返回 401 + code 1002
curl -s -X POST http://127.0.0.1:8081/api/v1/auth/wechat/phone/manual   -H 'Content-Type: application/json' -d '{"phone":"13800000000"}' -w '
HTTP %{http_code}
'

# 审计（成功/失败都落库，只有脱敏号与 HMAC 索引，没有明文）
docker exec -it petsme-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me   -e "SELECT id,user_id,channel,phone_masked,result,reason,client_ip,created_at
      FROM pm_phone_auth_logs ORDER BY id DESC LIMIT 20\G"

# 当前白名单（脱敏）
docker exec -it petsme-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me   -e "SELECT id,phone_masked,remark,enabled,expires_at FROM pm_phone_whitelist ORDER BY id;"
```

常见现象：

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 号码明明加了还是 403/1203 | 只改了 `.env` 没重建容器，或加到了别的环境 | `docker compose up -d front`；用上面的 SQL 核对数据库白名单 |
| 管理端新增的号码小程序不认 | 两端 `pets.phone.crypto` 密钥不一致（HMAC 对不上） | 核对 admin 与 front 的 AES/HMAC 密钥是否同一份 |
| 429 + 1004 | 单用户 `phone-manual` 限流（默认 5 次/60 秒） | 等待窗口结束，或调整 `RUOYI_FRONT_RATE_LIMIT_PHONE_MANUAL` |

### 7.4 用户管理（查看、封禁/解封、看内容）

「宠物社区 → 用户管理」（菜单 21030，查询权限 `pets:user:list`，封禁/解封权限 `pets:user:edit`）：

- 关键字：昵称 / 公开用户号模糊匹配；输入**完整 11 位手机号**时按 HMAC 精确命中（不会退化成全量返回）；
- 城市模糊筛选、注册状态（已注册/未注册）、账号状态（正常/禁用）筛选；
- 列表与详情只显示脱敏手机号（`139****1234`），不返回密文或明文；
- 封禁/解封：弹窗必填原因（1-200 字），写入 `pm_user_status_logs`（前后状态、原因、操作人 + RuoYi 操作日志）；
- 封禁后**已有登录态立即失效**（小程序下一次请求 401/`1002`，Redis 登录态被删），重新登录返回 403/`1003`；
  解封不恢复旧登录态，用户需重新登录；
- 「查看内容」可看该用户的帖子/投票（含未通过审核）与宠物，不用再去内容页逐个搜。

命令核对：

```bash
docker exec -it petsme-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me -e "
SELECT u.id, p.nickname, p.gender, p.city, p.registered_at, u.status
FROM pm_user u LEFT JOIN pm_user_profile p ON p.user_id = u.id
ORDER BY p.registered_at IS NULL, p.registered_at DESC LIMIT 20;"
```

### 7.5 站内信（消息）运维

「宠物社区 → 站内信」（菜单 21036，查看 `pets:message:list`，发送 `pets:message:send`）：

- 顶部统计：消息总数、未读、互动/服务、系统；筛选支持收件人 ID、类型、已读状态、标题/正文关键字。
- 列表带收件人昵称与公开用户号；详情弹窗展示完整正文与跳转目标（`post_review#12` 之类）。
- 「发送站内信」只写 `type=system`、`targetType=none` 的系统通知：标题 1-64 字、正文 1-500 字、单次最多 500 人，
  写入 `payload={"source":"admin"}`，并记录 RuoYi 操作日志。
- 互动、服务、审核结果消息由业务事件自动写入，管理端不提供编辑或补发审核回执。

命令核对：

```bash
docker exec -it petsme-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me -e "
SELECT message_type, target_type, COUNT(*) cnt, SUM(is_read = 0) unread
FROM messages GROUP BY message_type, target_type ORDER BY cnt DESC;"
```

### 7.6 固定页面分享配置

「宠物社区 → 分享配置」（菜单 21043，权限 `pets:shareConfig:*`）只维护首页和我的页等固定页面：

- `share-home`：社区首页，默认链接 `/pages/community/index`
- `share-mine`：我的页，默认链接 `/pages/mine/index`
- 分享图默认使用小程序包内 `/static/images/share-default.jpg`，也可改为稳定业务图片地址。
- 帖子、投票、个宠和个人主页继续由小程序按当前内容生成，不在该页维护。

部署时执行：

```bash
docker cp sql/pets-me-share-config-2026-11-20.sql petsme-mysql:/tmp/
docker cp sql/pets-me-community-menus.sql petsme-mysql:/tmp/
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-share-config-2026-11-20.sql"
docker exec petsme-mysql sh -c "mysql --default-character-set=utf8mb4 -uroot -p'$PW' pets_me < /tmp/pets-me-community-menus.sql"
```

核对：

```bash
docker exec -it petsme-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pets_me -e "
SELECT config_key, page_name, enabled, title, image_url, link_path
FROM pm_share_config ORDER BY config_key;"
```

## 八、运维 MCP（ecs-mcp）

服务器运维已封装为 MCP 服务端，供 DSH 各会话调用（工具名 `mcp__ecs__*`）：

- 代码：`~/code/ecs-mcp/`（`server.js` + `test-client.mjs` + `README.md`）
- 目标配置：`~/.ecs-mcp/config.json`（实例 ID / 地域 / IP / 工作目录，**不硬编码在代码里**）
- 注册位置：`~/.dsh/profiles/web/cordis.patch.yml` 的 `- insert:` 条目 `mcp-ecs`
- 工具：`ecs_exec` / `ecs_upload` / `ecs_download` / `ecs_compose` / `ecs_http_probe` /
  `ecs_list_instances` / `ecs_add_target` / `ecs_set_default_target` / `ecs_get_target` / `ecs_list_targets`
- **换 ECS 实例**：调 `ecs_add_target` 改 instanceId/region 即可（或直接改 config.json），
  不需要改代码或 DSH 配置

## 八、变更记录

| 日期 | 变更 |
| --- | --- |
| 2026-11-18 | 首次部署：Docker 化五服务上线，公网 `60.205.106.113` 登记；修复 Quartz 非法 cron、SQL 导入 utf8mb4 编码、nginx 1.31 内核不兼容三处问题 |
| 2026-11-19 | 配置真实微信 AppID/Secret；修复 Forest `@BaseRequest` 模板 bug（原 `${wechat.miniprogram.base-url}` 含连字符直接抛 `ForestTemplateSyntaxError`，且 Forest `${}` 不读 Spring 配置），改用 `forest.variables.wechatMiniProgramBaseUrl`。变更文件：`ruoyi-api/.../WechatMiniProgramForestClient.java`、`ruoyi-front/.../application.yml`；旧 jar 备份在服务器 `jars/ruoyi-front.jar.bak` |
| 2026-11-19 | 托管两款 Web 游戏（`/games/starflip/`、`/games/neon-rush/`），游戏目录独立挂载 `/srv/games`；新增运维 MCP `ecs-mcp`（实例信息配置化，支持换实例），已通过 `cordis.patch.yml` 热加载进运行中的 harness |
| 2026-11-20 | 认证三段式上线：新增 `POST /api/v1/auth/token`（匿名换 Token）与 `POST /api/v1/auth/register`（手机号+昵称必填、性别/城市选填），`GET /users/me` 返回全量资料（`city/phoneBound/phoneMasked/registrationStatus/accountStatus/createdAt/updatedAt`）；`pm_user_profile` 增量列 `city`、`registered_at` + 索引；管理端新增「注册用户」只读页（菜单 21030）；front 新增环境变量 `RUOYI_FRONT_USER_REGISTER_ENABLED`、`RUOYI_FRONT_RATE_LIMIT_REGISTER`。生产已验证：注册落库（昵称/性别/城市）、重复提交幂等、非白名单 403/1203、昵称为空 400、手机号被占用 409/1205、管理端列表/城市筛选/手机号精确搜索/详情，测试数据已清理 |
| 2026-11-20 | 上线白名单手机号手工认证：新增 `pm_phone_auth_logs`（审计）、`pm_phone_whitelist`（管理端可维护白名单）两张表；`pm_user_phone.phone_hash` 由普通索引改为唯一索引 `uk_pm_user_phone_hash`（一个手机号只能绑一个账号）；菜单 21026-21029「宠物社区 → 手机号白名单」；admin 新增 `RUOYI_PHONE_AES_KEY` / `RUOYI_PHONE_HMAC_KEY`；`ruoyi-ui` 与两个 jar 重新构建上传（旧件在 `jars/*.bak`、`web.bak.*`）。已在生产验证：非白名单 403/1203、手机号被占用 409/1205、格式错误 400/1001、管理端新增号码即时生效、停用后立即拒绝、删除后清空 |
| 2026-11-20 | 用户管理上线：`pm_user_status_logs` 建表、菜单 21030 改名「用户管理」+ 新增按钮 21035（`pets:user:edit`）、两个 jar 与 `ruoyi-ui` 产物更新；`ruoyi-front` 校验 Token 时回库复核账号状态，封禁/解封即时踢下线。生产已验证：封禁后旧 Token 立即 401/`1002` 且 Redis 登录态被删、审计留痕与用户内容接口正常、解封后旧 Token 仍失效而新登录可用（详见三·八） |
| 2026-11-20 | 审核重提 / 档案隐私 / 站内信上线：执行 `pets-me-content-review-2026-11-20.sql`（`messages.target_type` 增加 `post_review`/`vote_review`、`audit_tasks.parent_audit_id`+索引）与 `pets-me-pet-profile-2026-11-20.sql`（`pets.neutered_visible`/`wall_public`）；`PUT /community/posts|votes/{id}/resubmit` 上线并修复 `CONTENT_REVIEW_STATE_INVALID` 返回 500；新增管理端「站内信」页（21036/21037）与 `/pet-admin/messages/{list,stats,send}`；前端 29 个 Mock 全部关闭；生产实测驳回重提、访客隐私过滤、1-a 单张墙、喜爱统计时间与站内信查询发送 |
| 2026-11-23 | 固定页面分享配置：统一为匿名接口 `GET /api/v1/share-configs?key=`，key 为 `share-home`、`share-mine`；管理端「分享配置」页维护标题、图片和链接。部署时执行 `pets-me-share-config-2026-11-20.sql`、`pets-me-community-menus.sql`，并更新 front/admin/ui 产物 |
| 2026-11-23 | 三·十二上线：`GET /api/v1/share-configs?key=` 生效（匿名）、`POST /api/v1/auth/dev/login` 联调登录（默认关闭 + 密钥，本次在测试环境开启）、用户统计四口径（`participatedVoteCount`/`petLikeCount`，`postCount` 仅图片帖）与存量回填、管理端页面配置 key 改文本框、用户管理展示 `appId/openid/unionid`；执行三个 SQL、更新两个 jar 与 `ruoyi-ui`（`app.deff7012.js`）、front 增加 `RUOYI_FRONT_DEV_LOGIN_*` 并 `up -d --force-recreate front`。验证详见三·十二 |
| 2026-11-20 | 页面图片配置上线：`pm_page_assets` 建表 + 菜单 21038-21042 + 管理端「页面配置」页（多图上传/排序/启停/删除）+ 小程序匿名 `GET /api/v1/page-assets`；同批上线健康记录 8 类（`pets-me-care-types-2026-11-20.sql`，两个 CHECK 与 `pets_care_type` 字典）并修复到期提醒类型文案 |
| 2026-11-23 | 三·十三上线：页面配置新增点击跳转（`jumpType`/`jumpPath`，取值 `none/page/tab/webview/copy`）、协议配置（`pm_policy` + 菜单 21047-21050 + jsoup 白名单过滤）、用户可扩展设置（`pm_user_setting`，`theme-01/02/03/09`）；执行三个 SQL、更新两个 jar 与 `ruoyi-ui` 产物（web 备份 `web.bak.1795431725`）。验证：跳转读写/非法值拒绝/`none` 清空、banner 增删与媒体引用计数、协议增删改与脚本剥离、设置清空真的落库（修正 `updateById` 忽略 null 的坑）、管理端 4 个新接口与新页面 chunk 均正常 |
| 2026-11-20 | 确认媒体落盘：图片存放在宿主机 Docker 命名卷 `pets-me_media-data`（`/var/lib/docker/volumes/pets-me_media-data/_data`），`front` 与 `admin` 共用同一卷，容器层不含图片；补充卷路径、核对命令与备份/恢复步骤 |
| 2026-11-27 | 三·十一·一：图片地址改为域名。`.env` 的 `PET_MEDIA_PUBLIC_BASE_URL` 由 `http://60.205.106.113:8080` 改为 `https://pets.zhbhm.cn`；新增 `PET_DEFAULT_AVATAR_URL` 并注入 compose 的 `front`/`admin` 两段（此前未注入，无头像用户存的是 `http://127.0.0.1:8081/media/default-avatar.png`，客户端不可达）；补默认头像文件 `/data/media/default-avatar.png`；存量 8 张业务表共 25 处旧 URL 用 `REPLACE` 刷成域名（`sys_oper_log` 审计不动）；`docker compose up -d front admin` 重建生效。验证：新上传返回域名且 200、`/users/me` 与 feed 返回域名、默认头像 200 |
| 2026-11-30 | 三·十四：时间线「错位时空」分组上线（契约 v0.26）。执行 `pets-me-timeline-spacetime-2026-11-30.sql`（新增 `spacetime_group_id` + CHECK + 两个索引，重建排序索引），新增匿名整组读取接口、节点新增支持 `spacetimeSourceId` 原子建组/入组、删除后不足 2 条自动解散，主时间线排序改为 `occurred_at DESC, id DESC`；两个 jar 重新上传并重启（旧件 `ruoyi-front.jar.bak7`、`ruoyi-admin.jar.bak6`）。生产已验证建组/整组读取/越权 409·4010/不存在 404·4011/自动解散，冒烟数据已清理 |
| 2026-12-01 | 三·十五：修复 `PUT /pets/{petId}/wall` 400。`PATCH /pets/{petId}` 整体替换照片改为复用同一 `media_file_id` 的 `pet_photos.id`（原先整表重插导致 ID 抖动，两步写入的第二步必然 400），照片墙只在被引用照片删除时重置；两个 jar 重新上线（旧件 `ruoyi-front.jar.bak8`、`ruoyi-admin.jar.bak7`）。生产已验证 ID 稳定、墙保存 200、重复保存不清墙、悬挂引用仍清理 |
