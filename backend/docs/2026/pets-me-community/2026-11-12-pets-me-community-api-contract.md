# Pets Me 社区接口与 Mock 对照契约

> 文档类型：backend-implementation-snapshot
>
> 契约状态：superseded
>
> 实现状态：partial
>
> 生效状态：inactive
>
> 更新时间：2026-11-16
>
> 跨端替代文档：[根目录接口契约草案](../../../../BACKEND_API_CONTRACT_DRAFT.md)
>
> 说明：本文保留当前后端实现和差异追溯，不再作为跨端契约；OpenAPI 同步保留在 [2026-11-12-pets-me-community-openapi.json](2026-11-12-pets-me-community-openapi.json)
>
> 关联文档：[需求基线](2026-11-12-pets-me-community-requirements.md)、[系统设计](2026-11-12-pets-me-community-design.md)、[字段映射规范](2026-11-12-pets-me-community-field-mapping.md)、[执行计划](2026-11-12-pets-me-community-plan.md)

## 1. 通用规则

### 1.1 接口事实源

- 跨端接口目标以根目录 `BACKEND_API_CONTRACT_DRAFT.md` 为准；本文只记录当前后端实现快照。
- 业务字段默认参考 `frontend/src/mock/modules/`；PRD 明确要求但 Mock 缺失的字段作为项目扩展登记。
- 响应包装、分页、路径、状态值、枚举、错误码、鉴权、数据归属、审核和隐私均按项目规范执行。
- 目前项目扩展字段包括多图详情的 `images[]`、选项配图、举报、宠物 `visibility/canEdit`、形象异步 `taskId/renderStatus`。
- 接口 JSON 使用 camelCase；数据库使用 snake_case。
- ID 输出为字符串，避免 JavaScript 大整数精度丢失。
- 时间点使用 RFC 3339；纯日期使用 `YYYY-MM-DD`。

### 1.2 地址与认证

- 基础路径：`/api/v1`
- 服务：`ruoyi-front`，默认端口 `8081`
- 认证头：`Authorization: Bearer <token>`
- 登录与公开浏览不强制 token；写操作必须登录。
- 公开 GET 携带无效 token 时返回 401，不降级为游客。

登录使用项目既有路径 `POST /auth/wechat/login`。Mock 的 `/auth/login` 不作为正式路径。

### 1.3 响应包装

```json
{
  "code": 0,
  "msg": "success",
  "data": {}
}
```

失败：

```json
{
  "code": 3003,
  "msg": "已经参与过这个投票",
  "data": null
}
```

现有 Mock 返回的是业务对象本身；真实接入时由前端 request/service 层校验 `code` 并从 `data` 解包。HTTP 401/403/429/5xx 不伪装成 HTTP 200。

### 1.4 分页

统一使用项目游标分页：

```json
{
  "list": [],
  "nextCursor": "",
  "hasMore": false
}
```

参数使用 `cursor`、`limit`，默认 20、上限 50。Mock 的 `page/pageSize`、`hasMore` 和页码字段不作为正式分页契约。

`/pets/mine` 受最多 3 只宠物约束、健康记录按宠物返回有限集合，这两个接口使用数组；Feed、帖子、投票、理由、时间轴、年表和消息使用游标分页。

### 1.5 枚举

| 字段 | 值 |
|---|---|
| `cardType` | `image`, `vote` |
| `species` | `cat`, `dog`, `other` |
| `gender` | `male`, `female`, `unknown` |
| `sort` | `recommend`, `new`, `hot` |
| `reviewStatus` | `pending`, `online`, `offline`, `rejected` |
| `message.type` | `interaction`, `service`, `system` |
| `care.type` | `vaccine`, `deworm` |
| `reminder.status` | `normal`, `soon`, `overdue` |
| `pet.visibility` | `public`, `private` |
| `report.targetType` | `post`, `vote` |
| `report.status` | `pending`, `accepted`, `rejected` |
| `avatar.renderStatus` | `draft`, `processing`, `ready`, `failed` |

## 2. 接口总表

| 方法 | 路径 | 认证 | 响应 |
|---|---|---|---|
| POST | `/auth/wechat/login` | 否 | 项目认证响应 |
| GET | `/auth/session` | 是 | 项目会话响应 |
| GET | `/users/me` | 是 | User |
| POST | `/media/images` | 是 | Media |
| GET | `/community/feed` | 可选 | Feed 分页 |
| GET | `/community/posts/{postId}` | 可选 | Post |
| DELETE | `/community/posts/{postId}` | 是 | 物理删除帖子 |
| POST | `/community/posts/{postId}/like` | 是 | `isLiked`, `likeCount` |
| DELETE | `/community/posts/{postId}/like` | 是 | `isLiked`, `likeCount` |
| POST | `/community/votes/{voteId}/dismiss` | 是 | `success` |
| POST | `/community/reports` | 是 | 举报结果 |
| GET | `/community/posts/mine` | 是 | Post 游标分页 |
| POST | `/community/posts` | 是 | Post |
| GET | `/community/votes/{voteId}` | 可选 | Post + `reasons[]` |
| POST | `/community/votes/{voteId}/participate` | 是 | Post |
| GET | `/community/votes/{voteId}/reasons` | 可选 | Reason 分页 |
| GET | `/community/votes/mine` | 是 | Vote Post 游标分页 |
| POST | `/community/votes` | 是 | Vote Post |
| GET | `/pets/mine` | 是 | 当前用户 Pet 列表 |
| GET | `/pets/{petId}` | 可选 | Pet |
| POST | `/pets` | 是 | Pet |
| PUT | `/pets/{petId}` | 是 | Pet |
| DELETE | `/pets/{petId}` | 是 | 物理删除宠物 |
| GET | `/pets/{petId}/care-records` | 是 | CareRecord[] |
| POST | `/pets/{petId}/care-records` | 是 | CareRecord |
| GET | `/pets/{petId}/timeline` | 是 | TimelineItem 游标分页 |
| GET | `/pets/{petId}/milestones` | 是 | Milestone 游标分页 |
| GET | `/avatar/manifest` | 可选 | Manifest |
| POST | `/pets/{petId}/avatar` | 是 | AvatarResult |
| GET | `/pets/{petId}/avatar` | 是 | AvatarResult 当前状态 |
| GET | `/messages` | 是 | Message 游标分页 |
| POST | `/messages/read` | 是 | `success` |

## 3. 公共对象

### 3.1 User

```json
{
  "id": "mock-user-001",
  "nickname": "pets-me新用户",
  "avatarUrl": "http://127.0.0.1:8081/media/default-avatar.png",
  "bio": "",
  "stats": {
    "postCount": 0,
    "likeCount": 0,
    "createdVoteCount": 0
  }
}
```

### 3.2 Media

```json
{
  "fileId": "mock-file-1731380000000-1",
  "url": "http://127.0.0.1:8081/media/1.jpg",
  "width": 900,
  "height": 1200,
  "mime": "image/jpeg",
  "size": 286400,
  "status": "temporary"
}
```

### 3.3 Post

```json
{
  "id": "post-1",
  "cardType": "image",
  "span": 1,
  "content": "今天第一次学会在电梯里安静坐好，奖励一根小零食。",
  "coverUrl": "http://127.0.0.1:8081/media/1.jpg",
  "imageWidth": 900,
  "imageHeight": 1200,
  "species": "dog",
  "author": {
    "id": "user-1",
    "nickname": "豆包今天很乖",
    "avatarUrl": "http://127.0.0.1:8081/media/avatar-1.png"
  },
  "likeCount": 12,
  "isLiked": false,
  "createdAt": "2026-11-12T10:30:00+08:00",
  "reviewStatus": "online"
}
```

`petId` 为可选字段，仅在发帖关联宠物时返回。`span` 是 Mock 已有的布局派生字段：投票为 `2`，晒图为 `1`。

详情响应额外包含 PRD 扩展字段：

```json
{
  "images": [
    {
      "fileId": "90001",
      "url": "http://127.0.0.1:8081/media/90001.jpg",
      "width": 900,
      "height": 1200,
      "sort": 0
    }
  ],
  "pet": {
    "id": "pet-1",
    "name": "豆包",
    "species": "dog",
    "breed": "柯基",
    "avatarUrl": "http://127.0.0.1:8081/media/pet-1.png"
  }
}
```

### 3.4 Vote Post

```json
{
  "id": "vote-1",
  "cardType": "vote",
  "span": 2,
  "species": "dog",
  "author": {
    "id": "user-1",
    "nickname": "豆包今天很乖",
    "avatarUrl": "http://127.0.0.1:8081/media/avatar-1.png"
  },
  "createdAt": "2026-11-12T10:00:00+08:00",
  "reviewStatus": "online",
  "vote": {
    "id": "vote-1",
    "question": "周末应该带它去公园还是在家休息？",
    "options": [
      {
        "id": "option-1",
        "text": "去公园撒欢",
        "imageUrl": "http://127.0.0.1:8081/media/option-1.jpg",
        "voteCount": 18
      },
      {
        "id": "option-2",
        "text": "在家安心休息",
        "imageUrl": "",
        "voteCount": 11
      }
    ],
    "reasonCount": 29,
    "author": {
      "id": "user-1",
      "nickname": "豆包今天很乖",
      "avatarUrl": "http://127.0.0.1:8081/media/avatar-1.png"
    },
    "species": "dog",
    "createdAt": "2026-11-12T10:00:00+08:00",
    "endsAt": "2026-11-13T10:00:00+08:00",
    "hasVoted": true,
    "selectedOptionId": "option-1",
    "totalVotes": 29
  }
}
```

投票卡顶层 `id` 和嵌套 `vote.id` 都映射 `votes.id`；`votes.post_id` 是关联 `posts.id` 的内部字段，不在响应中暴露。

### 3.5 Reason

```json
{
  "id": "vote-1-reason-1",
  "voteId": "vote-1",
  "optionId": "option-1",
  "optionText": "去公园撒欢",
  "reason": "看它今天的状态，精神好就多出去走走。",
  "user": {
    "id": "user-1",
    "nickname": "豆包今天很乖",
    "avatarUrl": "http://127.0.0.1:8081/media/avatar-1.png"
  },
  "createdAt": "2026-11-12T10:20:00+08:00"
}
```

## 4. 认证与用户

### 4.1 `POST /auth/wechat/login`

请求：

```json
{
  "code": "wx.login 返回的一次性 code"
}
```

响应 `data`：

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 604800,
  "phoneBound": false
}
```

不得返回 `openid`、`unionid`、`session_key` 或手机号明文。

登录完成后客户端调用 `GET /users/me` 获取社区资料；登录响应不包含 `user`。

### 4.2 `GET /auth/session`

响应 `data`：

```json
{
  "valid": true,
  "phoneBound": false,
  "expiresAt": "2026-11-19T10:30:00+08:00"
}
```

### 4.3 `GET /users/me`

返回 User 对象。

## 5. 媒体

### 5.1 `POST /media/images`

`multipart/form-data`：

| 字段 | 必填 | 说明 |
|---|---|---|
| `file` | 是 | JPEG/PNG/WebP |
| `width` | 否 | 客户端声明值，仅用于交叉校验 |
| `height` | 否 | 客户端声明值，仅用于交叉校验 |

返回 Media 对象。一期保存在服务端本地目录，通过受控 HTTP 地址访问；只接受白名单格式，校验文件头、尺寸、像素总量和大小，服务端重新编码后保存。客户端传入的 URL 不作为数据库事实。

## 6. 社区

### 6.1 `GET /community/feed`

参数：

| 参数 | 默认 | 说明 |
|---|---|---|
| `cursor` | 空 | 不透明游标 |
| `limit` | 20 | 最大 50 |
| `category` | `all` | `all|cat|dog|other` |
| `sort` | `recommend` | `recommend|new|hot` |
| `search` | 空 | 搜索正文或投票问题 |

响应：

```json
{
  "list": [],
  "nextCursor": "",
  "hasMore": false
}
```

推荐流过滤本人已投、已叉掉和已截止投票。公开 Feed 只返回 `reviewStatus=online` 的内容。

未投且未截止时，`vote.options[].voteCount`、`vote.totalVotes` 和 `vote.reasonCount` 返回 `0`；已投或已截止后返回真实值。

### 6.2 `GET /community/posts/{postId}`

返回 Post，并按 PRD 增加 `images[]` 和关联宠物公开卡片；Feed 仍只使用 `coverUrl`。

### 6.3 点赞

`POST /community/posts/{postId}/like`

```json
{
  "isLiked": true,
  "likeCount": 13
}
```

`DELETE /community/posts/{postId}/like`

```json
{
  "isLiked": false,
  "likeCount": 12
}
```

两个接口均幂等。服务端不得根据客户端传入的喜欢状态直接改计数。

### 6.4 `GET /community/posts/mine`

参数：`cursor`、`limit`。返回 `list`、`nextCursor`、`hasMore`，列表项字段与 Mock 一致并按 `createdAt` 倒序。

### 6.5 `DELETE /community/posts/{postId}`

仅作者或运营可删除。物理删除帖子、图片关系、点赞、推荐排除、举报、消息业务引用、投票及投票关系，事务提交后清理本地图片文件。

```json
{
  "success": true,
  "cleanupPending": false
}
```

`cleanupPending=true` 表示数据库已物理删除，但本地文件删除已进入重试任务。

### 6.6 `POST /community/posts`

请求：

```json
{
  "content": "记录这一刻的宠物日常",
  "images": [
    {
      "fileId": "90001",
      "url": "http://127.0.0.1:8081/media/1.jpg",
      "width": 900,
      "height": 1200,
      "mime": "image/jpeg",
      "size": 286400,
      "status": "temporary"
    }
  ],
  "petId": "pet-1",
  "petSpecies": "dog"
}
```

规则：

- `content` 0 至 1000 字。
- `images` 1 至 9 项；服务端只信任并回查 `fileId` 的归属、URL、尺寸和 MIME。
- `petId` 存在时校验宠物属于当前用户，并以数据库宠物物种为准。
- 未关联宠物时使用请求的 `petSpecies`，不存在则使用 `other`。
- 返回 Post；审核中返回 `reviewStatus=pending`，审核完成返回 `online`。

Mock 种子使用 `published` 只是演示值；正式接口使用项目状态 `online`，并保留内容安全审核流程。

## 7. 投票

### 7.1 `POST /community/votes`

请求：

```json
{
  "question": "周末应该带它去公园还是在家休息？",
  "options": [
    {
      "text": "去公园撒欢",
      "imageFileId": "90002"
    },
    {
      "text": "在家安心休息",
      "imageFileId": ""
    }
  ],
  "durationHours": 24,
  "petId": "pet-1",
  "petSpecies": "dog"
}
```

校验：

- 问题 1 至 100 字。
- 选项 2 至 4 个，每项 1 至 30 字；`imageFileId` 可选且必须属于当前用户。
- `durationHours` 仅允许 24、48、72。
- 服务端生成 `endsAt` 和 `votes.id`；`votes.post_id` 关联内部帖子记录。
- 返回 Vote Post。

### 7.2 `GET /community/votes/{voteId}`

返回 Vote Post。未投且未截止时隐藏真实计数；已投或已截止时增加与 Mock 字段一致的顶层 `reasons` 数组，首屏最多 3 条。

### 7.3 `POST /community/votes/{voteId}/participate`

请求：

```json
{
  "optionId": "option-1",
  "reason": "看它今天的状态，精神好就多出去走走。"
}
```

返回更新后的 Vote Post。重复投票、截止、无效选项和理由错误分别返回稳定业务码。

### 7.4 `GET /community/votes/{voteId}/reasons`

参数：`cursor`、`limit`。

响应：

```json
{
  "list": [],
  "nextCursor": "",
  "hasMore": false
}
```

理由只在本人已投或投票已截止时可读。

### 7.5 `GET /community/votes/mine`

参数：`cursor`、`limit`。返回游标分页对象，列表包含本人发起和参与的投票。

### 7.6 `POST /community/votes/{voteId}/dismiss`

```json
{
  "success": true
}
```

只从当前用户推荐流排除，重复调用幂等。

### 7.7 `POST /community/reports`

请求：

```json
{
  "targetType": "post",
  "targetId": "post-1",
  "reason": "不当内容",
  "detail": "补充说明"
}
```

举报进入统一审核队列。同一用户对同一目标重复提交时幂等返回已有举报状态。

```json
{
  "id": "report-1",
  "status": "pending",
  "createdAt": "2026-11-12T11:00:00+08:00"
}
```

## 8. 宠物与成长记录

### 8.1 `GET /pets/mine`

必须登录，返回当前用户 Pet 数组：

```json
[
  {
    "id": "pet-1",
    "name": "豆包",
    "species": "dog",
    "breed": "柯基",
    "gender": "male",
    "birthday": "2023-05-16",
    "homeDate": "2023-07-02",
    "neutered": true,
    "personality": ["粘人", "爱散步"],
    "avatarUrl": "http://127.0.0.1:8081/media/pet-1.png",
    "visibility": "public",
    "canEdit": true,
    "reminder": {
      "nextCareDate": "2026-11-16T00:00:00+08:00",
      "status": "soon",
      "label": "4 天后疫苗到期"
    }
  }
]
```

接口按项目设计使用 `/pets/mine`，必须登录。Mock 的 `/pets` 路径和匿名标记不作为正式接口规范。

### 8.2 `GET /pets/{petId}`

公开返回 Pet 基础字段并携带 `canEdit=false`。`visibility=private` 时仅主人可访问。健康提醒、绝育等私有字段只对主人返回；写操作仍由服务端强制鉴权。

### 8.3 `POST /pets` 与 `PUT /pets/{petId}`

请求：

```json
{
  "name": "豆包",
  "species": "dog",
  "breed": "柯基",
  "gender": "male",
  "birthday": "2023-05-16",
  "homeDate": "2023-07-02",
  "neutered": true,
  "personality": ["粘人", "爱散步"],
  "visibility": "public"
}
```

返回 Pet。新增最多 3 只；编辑仅主人允许。

### 8.4 `DELETE /pets/{petId}`

仅主人可删除。物理删除宠物、健康记录、时间轴、大事年表、形象配置和宠物图片；历史帖子保留并解除 `petId` 关联；数据库提交后清理本地文件。

```json
{
  "success": true,
  "cleanupPending": false
}
```

### 8.5 健康记录

`GET /pets/{petId}/care-records`

```json
[
  {
    "id": "care-1",
    "petId": "pet-1",
    "type": "vaccine",
    "title": "狂犬疫苗",
    "productName": "年度加强针",
    "happenedAt": "2026-10-18",
    "nextDueAt": "2026-11-16"
  }
]
```

`POST /pets/{petId}/care-records` 请求：

```json
{
  "type": "vaccine",
  "title": "狂犬疫苗",
  "productName": "年度加强针",
  "happenedAt": "2026-10-18",
  "nextDueAt": "2026-11-16"
}
```

返回 CareRecord，仅主人可读写。

### 8.6 时间轴

`GET /pets/{petId}/timeline?cursor=&limit=20`

```json
{
  "list": [
    {
      "id": "timeline-1",
      "petId": "pet-1",
      "happenedAt": "2026-10-18T09:30:00+08:00",
      "content": "打完疫苗还是很勇敢，回家奖励了小零食。",
      "imageUrl": "http://127.0.0.1:8081/media/timeline-1.jpg"
    }
  ],
  "nextCursor": "",
  "hasMore": false
}
```

仅主人可读。

### 8.7 大事年表

`GET /pets/{petId}/milestones?cursor=&limit=20`

```json
{
  "list": [
    {
      "id": "milestone-1",
      "petId": "pet-1",
      "type": "home",
      "happenedAt": "2023-07-02",
      "title": "来到家里",
      "description": "从此有了自己的小窝。",
      "imageUrl": ""
    }
  ],
  "nextCursor": "",
  "hasMore": false
}
```

仅主人可读。

## 9. 形象

### 9.1 `GET /avatar/manifest`

```json
{
  "version": "mock-1",
  "bases": [
    {
      "id": "dog-corgi",
      "name": "柯基",
      "species": "dog",
      "previewUrl": "http://127.0.0.1:8081/media/corgi-preview.png",
      "imageUrl": "http://127.0.0.1:8081/media/corgi.png"
    }
  ],
  "coatColors": [],
  "patterns": [],
  "eyeColors": [],
  "pawColors": [],
  "tails": []
}
```

### 9.2 `POST /pets/{petId}/avatar`

请求：

```json
{
  "baseId": "dog-corgi",
  "coatColor": "#E8A25A",
  "patternId": "mask",
  "patternColor": "#7A4A21",
  "eyeColor": "#5B8C5A",
  "pawColor": "#F2E3D0",
  "tail": "short"
}
```

响应：

```json
{
  "taskId": "avatar-task-1",
  "renderStatus": "processing",
  "staticImageUrl": "http://127.0.0.1:8081/media/avatar-result.png",
  "frameUrls": [],
  "config": {
    "baseId": "dog-corgi",
    "coatColor": "#E8A25A",
    "patternId": "mask",
    "patternColor": "#7A4A21",
    "eyeColor": "#5B8C5A",
    "pawColor": "#F2E3D0",
    "tail": "short"
  }
}
```

保存接口返回 `taskId` 和 `renderStatus`，首次保存通常为 `processing`，此时不得返回伪造成功图片。

### 9.3 `GET /pets/{petId}/avatar`

返回最近一次形象配置和任务状态：

```json
{
  "taskId": "avatar-task-1",
  "renderStatus": "ready",
  "staticImageUrl": "http://127.0.0.1:8081/media/avatar-result.png",
  "frameUrls": [],
  "config": {
    "baseId": "dog-corgi",
    "coatColor": "#E8A25A",
    "patternId": "mask",
    "patternColor": "#7A4A21",
    "eyeColor": "#5B8C5A",
    "pawColor": "#F2E3D0",
    "tail": "short"
  }
}
```

`renderStatus` 为 `draft|processing|ready|failed`。

## 10. 消息

### 10.1 `GET /messages`

```json
{
  "list": [
    {
      "id": "message-1",
      "type": "interaction",
      "title": "有人赞了你的动态",
      "body": "豆包今天很乖，收获了一个新的赞。",
      "createdAt": "2026-11-12T10:18:00+08:00",
      "isRead": false
    }
  ],
  "nextCursor": "",
  "hasMore": false
}
```

支持 `type=all|interaction|service|system`、`cursor`、`limit`。

### 10.2 `POST /messages/read`

```json
{
  "type": "all"
}
```

响应：

```json
{
  "success": true
}
```

## 11. 错误码

| HTTP | 业务码 | 含义 |
|---|---|---|
| 400 | 1001 | 请求参数错误 |
| 429 | 1004 | 操作过于频繁 |
| 401 | 1101 | 登录凭证无效或会话失效 |
| 503 | 1102 | 微信服务暂不可用 |
| 403 | 1201 | 无访问权限 |
| 404 | 2002 | 帖子不存在或不可见 |
| 409 | 2003 | 内容状态冲突 |
| 400 | 2004 | 图片数量、类型或归属错误 |
| 403 | 2005 | 审核未通过或内容不可操作 |
| 400 | 2006 | 举报目标或原因无效 |
| 404 | 3001 | 投票不存在或不可见 |
| 409 | 3002 | 投票已截止或已关闭 |
| 409 | 3003 | 已经参与过该投票 |
| 400 | 3004 | 投票选项无效 |
| 400 | 3005 | 投票理由无效 |
| 404 | 4001 | 宠物不存在或不可见 |
| 409 | 4002 | 宠物数量已达上限 |
| 403 | 4003 | 非宠物主人 |
| 400 | 5001 | 形象配置无效 |
| 503 | 5002 | 形象合成暂不可用 |
| 500 | 5000 | 服务内部错误 |

## 12. 管理端接口

管理端继续使用 RuoYi `AjaxResult`，不进入 `/api/v1`。基础 CRUD 通过代码生成器产出，路径使用生成器默认 `/module/business`：

| 模块 | 建议模块名 | 建议业务名 | 权限前缀 |
|---|---|---|---|
| 用户资料 | `pets` | `profile` | `pets:profile:*` |
| 宠物 | `pets` | `pet` | `pets:pet:*` |
| 健康记录 | `pets` | `care` | `pets:care:*` |
| 时间轴 | `pets` | `timeline` | `pets:timeline:*` |
| 大事年表 | `pets` | `milestone` | `pets:milestone:*` |
| 帖子 | `pets` | `post` | `pets:post:*` |
| 投票 | `pets` | `vote` | `pets:vote:*` |
| 消息 | `pets` | `message` | `pets:message:*` |
| 审核 | `pets` | `audit` | `pets:audit:*` |
| 举报 | `pets` | `report` | `pets:report:*` |
| 媒体清理 | `pets` | `mediaCleanup` | `pets:mediaCleanup:*` |
| 形象配置 | `pets` | `avatar` | `pets:avatar:*` |

审核、举报、下架、物理删除和封禁在生成 CRUD 基础上手写业务动作，并使用 `@Log` 记录操作人。

## 13. 接口切换验收

- [ ] Mock 业务字段全部能在 API 中找到，且 camelCase 一致。
- [ ] 数据库 snake_case 字段与 [字段映射规范](2026-11-12-pets-me-community-field-mapping.md) 一致。
- [ ] 分页接口使用项目 `cursor/limit/list/nextCursor/hasMore` 契约。
- [ ] 审核终态为 `online`。
- [ ] 登录和会话校验使用项目认证响应，用户资料通过 `/users/me` 获取。
- [ ] `/pets/mine` 返回当前用户宠物并强制登录。
- [ ] `reasonCount` 从投票理由记录聚合，不新增独立展示计数列。
- [ ] 图片只信任服务端 `fileId` 记录，不接受客户端 URL 作为事实。
- [ ] 帖子详情返回有序 `images[]`，投票选项支持可选配图。
- [ ] 举报接口进入审核队列，宠物可见性和 `canEdit` 生效。
- [ ] 形象保存返回异步 `taskId/renderStatus`，并支持状态查询。
- [ ] 物理删除后关联本地图片被清理，失败项可重试。
- [ ] 生成的管理端 CRUD 已生成并通过编译，小程序 Controller 为手写实现。
