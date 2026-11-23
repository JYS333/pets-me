# Mock 数据层

Mock 按领域放在 `modules/`，由 `config.js` 中的方法级开关控制。服务层只通过
`isMockEnabled()` 判断，不在页面中直接引用 Mock。

Mock 专用照片放在 `images/`，统一由 `imageAssets.js` 通过 Vite 资源导入。
Mock 数据不得直接拼接 `/static/images`；删除 Mock 场景时同步清理无用图片。
当前仅保留一张通用演示图，尺寸字段只模拟展示比例，不代表源图真实尺寸。

当前方法：

| 方法 | 模块 | 状态 |
| --- | --- | --- |
| `profile.public` | `modules/profile.js` | Mock |
| `profile.update` | `modules/profile.js` | Mock |
| `media.upload` | `modules/media.js` | Mock |
| `community.feed` | `modules/community.js` | Mock |
| `community.detail` | `modules/community.js` | Mock |
| `community.like` | `modules/community.js` | Mock |
| `community.delete-post` | `modules/community.js` | Mock |
| `community.dismiss-vote` | `modules/community.js` | Mock |
| `community.my-posts` | `modules/community.js` | Mock |
| `community.review-detail` | `modules/contentReview.js` | Mock |
| `community.resubmit-post` | `modules/contentReview.js` | Mock |
| `community.create-post` | `modules/community.js` | Mock |
| `vote.detail` | `modules/vote.js` | Mock |
| `vote.submit` | `modules/vote.js` | Mock |
| `vote.reasons` | `modules/vote.js` | Mock |
| `vote.my-votes` | `modules/vote.js` | Mock |
| `vote.review-detail` | `modules/contentReview.js` | Mock |
| `vote.resubmit-vote` | `modules/contentReview.js` | Mock |
| `vote.create-vote` | `modules/vote.js` | Mock |
| `vote.delete-vote` | `modules/vote.js` | Mock |
| `pet.list` | `modules/pet.js` | Mock |
| `pet.detail` | `modules/pet.js` | Mock |
| `pet.save` | `modules/pet.js` | Mock |
| `pet.delete` | `modules/pet.js` | Mock |
| `pet.popularity` | `modules/petRanking.js` | Mock |
| `pet.like` | `modules/petRanking.js` | Mock |
| `pet.ranking` | `modules/petRanking.js` | Mock |
| `pet.care` | `modules/pet.js` | Mock |
| `pet.care-save` | `modules/pet.js` | Mock |
| `pet.care-update` | `modules/pet.js` | Mock |
| `pet.care-delete` | `modules/pet.js` | Mock |
| `pet.timeline` | `modules/petTimeline.js` | Mock |
| `pet.timeline-save` | `modules/petTimeline.js` | Mock |
| `pet.timeline-update` | `modules/petTimeline.js` | Mock |
| `pet.timeline-delete` | `modules/petTimeline.js` | Mock |
| `pet.timeline-visibility` | `modules/petTimeline.js` | Mock |
| `pet.categories` | `modules/petCategories.js` | Mock |
| `pet.mbti-questions` | `modules/mbtiQuestions.js` | Mock |
| `pet.mbti-result-save` | `modules/mbti.js` | Mock |
| `pet.mbti-results` | `modules/mbti.js` | Mock |
| `message.list` | `modules/message.js` | Mock |
| `message.read` | `modules/message.js` | Mock |
| `settings.detail` | `modules/userSettings.js` | Mock |
| `settings.save` | `modules/userSettings.js` | Mock |

开发场景：

- `default`：正常数据。
- `empty`：空数据。
- `error`：业务失败。
- `slow`：慢请求。
- `unauthorized`：登录失效。

通过 `setMockScenario()` 切换场景。真实接口完成后，将对应 `MOCK_METHODS` 值改为
`false`，并在 service 中接入真实请求。
