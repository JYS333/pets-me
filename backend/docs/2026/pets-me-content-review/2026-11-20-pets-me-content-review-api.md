# Pets Me 内容审核结果与修改重提 API 实现说明

> 文档类型：backend-implementation-contract
>
> 契约状态：in_review
>
> 实现状态：not_started
>
> 生效状态：pending
>
> 更新日期：2026-11-20
>
> 负责人：后端
>
> 替代关系：无
>
> 跨端唯一正文：[根目录 BACKEND_API_CONTRACT_DRAFT.md](../../../../BACKEND_API_CONTRACT_DRAFT.md)

## 一、目标

后端需要补齐帖子和投票的审核结果闭环：

1. 作者能从详情接口读取待审核或已驳回内容及最近一次驳回原因。
2. 作者能从消息通知进入审核结果页。
3. 已驳回内容可沿用原内容 ID 修改并重新提交。
4. 重提后回到 `pending`，重新创建审核任务，不产生重复内容。
5. 公开 Feed、搜索和公开主页只展示 `published` 内容。

字段定义、响应模型和接口正文只看根目录共享契约。本文件只说明后端落位、状态变更、事务和验收。

## 二、现状与改造点

当前审核基础已经存在：

- `posts.review_status` 支持 `draft/pending/published/rejected`。
- `audit_tasks.reject_reason` 保存机审或人工驳回原因。
- `CommunityService`、`VoteService` 发布时调用 `AuditService.submit`。
- `ModerationService` 人工审核后回写内容状态并发送系统消息。
- 我的帖子、我的投票和作者详情读取已不强制只查 `published`。
- 公开 Feed、公开主页、搜索和“我参与的投票”已限制为 `published`。

缺少的实现：

- `PostView`、`VotePostView` 没有返回最近一次驳回原因和审核完成时间。
- 没有帖子/投票同 ID 修改重提接口。
- 审核消息仍使用 `targetType=post`，前端无法可靠区分普通详情与审核结果页。
- 审核消息去重键只含内容 ID 和结果，后续第二次驳回可能被误判为重复。

## 三、接口落位

### 3.1 审核结果读取

复用已有详情接口，不新增审核详情 GET：

- 帖子：`CommunityController.detail` → `CommunityService.detail`
- 投票：`VoteController.detail` → `VoteService.detail`

返回字段按共享契约 `Post`、`VotePost`：

- `reviewStatus`
- `reviewRejectionReason`
- `reviewedAt`

组装规则：

1. 仅当前用户是内容作者时返回审核原因。
2. 仅当前 `reviewStatus=rejected` 时返回最近一次驳回任务的 `reject_reason`。
3. `reviewedAt` 取最近一次已结束审核任务的 `finished_at`。
4. 非作者、匿名访问或内容非 `published` 时按现有权限返回 404 或不可见，不泄露审核信息。

建议在 `ViewAssembler` 增加批量审核结果查询，避免 Feed 列表逐条查询 `audit_tasks`。Feed 不返回审核原因，只对作者详情和“我的内容”需要。

### 3.2 修改并重新提交帖子

新增：

`PUT /api/v1/community/posts/{postId}/resubmit`

建议落位：

- `CommunityController.resubmit`
- `CommunityService.resubmit(userId, postId, command, province)`
- 请求体复用 `CreatePostCommand`

事务步骤：

1. 按 `postId` 查询帖子并校验 `user_id=当前用户`。
2. 校验 `review_status=rejected`，否则返回 `CONTENT_REVIEW_STATE_INVALID`。
3. 按发布帖子同一规则校验正文、图片 `fileId`、关联宠物和分类。
4. 更新 `posts.content/cover_url/image_width/image_height/category_l1_id/pet_id`。
5. 替换 `post_images`、`post_pets`；旧图片解除关联后按现有媒体生命周期处理。
6. `review_status=pending`，清空旧的 `published_at` 展示条件。
7. 调用 `AuditService.submit("post", postId, userId, "publish", text, imageUrls)` 创建新审核任务。
8. 按共享契约返回更新后的 `PostView`。

### 3.3 修改并重新提交投票

新增：

`PUT /api/v1/community/votes/{voteId}/resubmit`

建议落位：

- `VoteController.resubmit`
- `VoteService.resubmit(userId, voteId, command, province)`
- 请求体复用 `CreateVoteCommand`

事务步骤：

1. 按 `voteId` 查询内层投票和关联 `posts` 记录，并校验作者。
2. 校验 `review_status=rejected`。
3. 完整替换问题、选项、选项配图、补充图片和关联宠物。
4. 重置 `deadline_at=当前时间 + durationHours`，同步投票状态为开放。
5. `review_status=pending`，审核通过前不进入公开接口。
6. 调用 `AuditService.submit("vote", voteId, userId, "publish", question, imageUrls)`。
7. 返回更新后的 `VotePostView`。

## 四、状态与并发

允许的状态转移：

```text
rejected --resubmit--> pending --审核通过--> published
                              \--审核驳回--> rejected
```

约束：

- 只允许作者操作。
- 只允许从 `rejected` 进入重提。
- 使用内容行锁或等价并发控制，避免双击产生两个审核任务。
- `pending` 重复请求应返回 409 或幂等返回当前内容，不得重复建任务。
- `published` 不能通过重提接口修改。
- 每次重提创建一个新的 `audit_tasks` 记录，旧任务不改写。

## 五、消息通知

审核通过和驳回统一写 `system` 消息：

- 帖子：`targetType=post_review`
- 投票：`targetType=vote_review`
- `targetId=内容 ID`
- `title` 使用“内容已通过审核”或“内容未通过审核”
- `body` 对驳回内容写入 `驳回原因：...`

必须修改 `MessageService.TARGET_TYPES`，并调整订阅消息跳转路径。审核结果消息跳转审核结果页，而不是直接打开可能不可见的公开详情。

去重键必须区分审核轮次，例如：

```text
audit-result:{auditTaskId}:{published|rejected}
```

不能继续使用只含 `postId` 和结果的键。

## 六、计数与媒体

- `pending/rejected` 内容不计入公开帖子数、投票数和获赞数。
- 内容从 `published` 被下架时，应准确扣减一次对应公开计数。
- 重提待审核期间保持不可见计数。
- 再次通过审核后只增加一次公开计数。
- 删除或替换图片后使用现有媒体回收机制，不信任客户端传入 URL、尺寸或归属。

## 七、测试与验收

后端至少覆盖：

1. 作者读取自己的驳回帖子和投票，能拿到状态、原因和审核时间。
2. 非作者无法读取未公开内容或审核原因。
3. 驳回帖子重提后 ID 不变、状态为 `pending`、旧审核任务仍保留、新审核任务已创建。
4. 驳回投票重提后 ID 不变、选项与截止时间更新、状态为 `pending`。
5. `pending/published` 重提返回 409。
6. 重提内容不出现在 Feed、搜索和公开主页。
7. 审核通过后只增加一次公开计数并出现在公开接口。
8. 审核消息分别使用 `post_review/vote_review`，点击目标为审核结果页。
9. 同一内容经历两轮驳回时产生两条独立审核消息。

前端已完成对应页面、状态标签、消息跳转和原位重提交互；后端完成后关闭四个审核重提 Mock。
