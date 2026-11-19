# 省市区维护与 IP 归属地（2026-11-19）

> 文档范围：后端实现设计（`backend/` 内），跨端接口以根目录
> [`BACKEND_API_CONTRACT_DRAFT.md`](../../../BACKEND_API_CONTRACT_DRAFT.md) §4.23 / §5.7.1 / §5.7.2 为准。
>
> 实现状态：已实现并部署验证（部署记录见 `backend/docker/DEPLOYMENT.md`）
>
> 更新日期：2026-11-19
>
> 负责人：后端

## 一、需求

1. 根据前端传入/请求来源的 IP 判断用户所在省份；IP 库拉取到本地维护，不依赖任何在线 IP 服务。
2. 帖子等内容记录发布时用户所在省份。
3. 管理端新增省市区维护表与页面；对小程序提供省市区结构树接口（三级、含编码与名称）。

PRD §2.2 明确「评论区/回复」一期不做，因此本次只落地帖子与投票（投票是 `posts.card_type=vote`
的同一张表）；评论、回复将来新增内容表时按 §八 的口径接入。

## 二、数据源

| 数据 | 来源 | 落地位置 | 规模 |
| --- | --- | --- | --- |
| IP 归属地 | [ip2region](https://github.com/lionsoul2014/ip2region) v4 xdb（`data/ip2region_v4.xdb`） | `ruoyi-pets/src/main/resources/ip/ip2region_v4.xdb`（打进 jar，约 11 MB） | 全量 IPv4 |
| 省市区 | [china-division](https://github.com/modood/Administrative-divisions-of-China) `pca-code.json` + `HK-MO-TW.json` | `sql/pets-me-region.sql`（种子 SQL）；源快照与生成脚本在 `tools/region/` | 省 34 / 市 366 / 县 3439 |

- 两者都是本地文件，运行期零网络调用；更换数据只需替换文件并重跑脚本/重启。
- IP 库 region 字段格式为 `国家|省|市|ISP|国家代码`，例如 `中国|江苏省|南京市|电信|CN`。
- 详细维护步骤见 [`tools/ip/README.md`](../../../tools/ip/README.md) 与
  [`tools/region/build_region_sql.py`](../../../tools/region/build_region_sql.py)。

## 三、数据模型

```sql
CREATE TABLE pm_region (
  id BIGINT AUTO_INCREMENT,      -- 种子显式固定：省 1..34、市 1001+、县 10001+
  parent_id BIGINT NOT NULL,     -- 省级为 0
  level TINYINT NOT NULL,        -- 1省 2市 3区县
  code VARCHAR(12) NOT NULL,     -- GB/T 2260；港澳台为扩展码；直筒子市第三级为 9 位街道码
  name VARCHAR(64) NOT NULL,
  sort_order INT NOT NULL,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_by / updated_by / created_at / updated_at,
  UNIQUE KEY (level, code), KEY (parent_id, level, sort_order), KEY (name)
);
```

`posts` 新增两列（同一发布动作写一次，不做联表）：

| 列 | 说明 |
| --- | --- |
| `province_id` | `pm_region.id`，按 IP 解析；索引 `idx_posts_province` |
| `province_name` | 省份名称快照，便于区域表调整后历史内容仍可读 |

- 直辖市只有一个地级节点（`重庆市` 的市辖区与县合并）。
- 区域表不建外键；删除有下级的区域会被 Service 拒绝，下线请 `enabled=0`。
- `sql/pets-me-region.sql` 以主键 UPSERT 且不覆盖 `enabled`，可重复执行。

## 四、解析链路

```
小程序请求 → nginx(/api/ → front:8081, 设置 X-Real-IP / X-Forwarded-For)
          → ClientIpResolver.currentIp()      X-Real-IP → XFF 最左段 → remoteAddr，优先公网候选
          → IpRegionService.locate(ip)        内存二分查 xdb，result 缓存 8192 条 LRU
          → RegionService.matchProvince(name) 精确名 → 去行政后缀归一化名（新疆↔新疆维吾尔自治区）
          → RegionRef(id, code, name)
          → RegionSupport.apply(post, region) 写 province_id / province_name
```

- 客户端 IP 取值顺序与代码一致（`ClientIpResolver`）：
  1. `X-Real-IP`：nginx 用 `$remote_addr` **覆盖**写入，客户端无法伪造，线上主路径；
  2. `X-Forwarded-For` 最左段：客户端可伪造，只在没有 `X-Real-IP`（例如直连 8081）时使用；
  3. `getRemoteAddr()`：无代理直连时的真实来源（`server.forward-headers-strategy=framework`
     会让 Spring 用 XFF 最左段改写它并把该头隐藏，所以不能只读原始头）。
  三者都取到时优先「公网」地址，避免容器网关（172.19.0.x）把省份解析成空。
- 归一化只作用于省级；`自治区/特别行政区/省/市/地区/自治州/壮族/回族/维吾尔` 等后缀在两侧同时剥离，
  因此 `新疆`、`上海市`、`香港` 都能落到库里的全称记录。
- 境外 IP、内网 IP、未收录 IP、IPv6、库缺失：一律 `located=false`，省份列写 NULL，不写「未知」「海外」占位值。
- `pets.region.enabled=false` 可整体关闭解析（`PET_REGION_IP_ENABLED`），用于排障。
- 日志不记录原始 IP 明文，只在 debug 级记录未匹配的国家/库加载状态。

## 五、接口

### 5.1 小程序（匿名可读）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/regions/tree` | 三级结构树，只返回启用项 |
| GET | `/api/v1/regions/locate?ip=` | IP 归属地；不传 `ip` 用当前请求 IP |

`/regions/tree` 响应 `data`：

```json
[
  {
    "provinceId": 9,
    "provinceCode": "310000",
    "provinceDesc": "上海市",
    "citys": [
      {
        "cityId": 1073,
        "cityCode": "310100",
        "cityDesc": "上海市",
        "countys": [
          { "countyId": 10759, "countyCode": "310114", "countyDesc": "嘉定区" },
          { "countyId": 10764, "countyCode": "310120", "countyDesc": "奉贤区" }
        ]
      }
    ]
  }
]
```

`/regions/locate` 响应 `data`：

```json
{ "located": true, "provinceId": 3, "provinceCode": "320000", "provinceDesc": "江苏省",
  "city": "南京市", "isp": null }
```

- `located=false` 时省份字段为 `null`。
- 返回体不回显原始 IP，只给城市与运营商；端上展示「IP 属地：江苏省」。
- 帖子与投票响应（`PostView`）新增 `provinceId` / `provinceName`，匿名可读。

### 5.2 管理端

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET | `/pet-admin/region/list?level=&parentId=&keyword=&enabled=` | `pets:region:list` |
| GET | `/pet-admin/region/{id}` | `pets:region:list` |
| POST | `/pet-admin/region` | `pets:region:add` |
| PUT | `/pet-admin/region` | `pets:region:edit` |
| DELETE | `/pet-admin/region/{ids}` | `pets:region:remove` |

- 管理端返回平铺列表（`AjaxResult`），前端按 `parentId` 组装树表；菜单 `宠物社区 → 省市区维护`（menu_id 21031，按钮 21032–21034）。
- 新增时层级由上级推导：`parentId=0` 为省级，省下只能建市，市下只能建区县，区县下不能再建。
- 编码必须 2~12 位数字且同层级唯一；同一上级下不允许重名。

## 六、前端接入建议

1. 注册「城市」与发帖时的地区选择用 `/regions/tree` 一次拉取并本地缓存（结构稳定，可在 App 启动时取）。
2. 帖子卡片/详情直接用 `provinceName` 展示归属地，不要在前端做 IP 解析。
3. 未登录时也可调用 `/regions/locate` 展示「IP 属地」，但不要缓存到用户维度。

## 七、验证

```bash
# 单元测试（本地 xdb 真实解析 + 名称归一化 + 树组装）
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -o -pl ruoyi-pets -am test -Dtest='RegionServiceTest,IpRegionServiceTest'

# 接口
curl -s 'http://127.0.0.1:8081/api/v1/regions/tree' | jq '.data | length'
curl -s 'http://127.0.0.1:8081/api/v1/regions/locate?ip=114.114.114.114' | jq .data
curl -s 'http://127.0.0.1:8081/api/v1/regions/locate?ip=8.8.8.8' | jq .data.located
```

已验证结果（2026-11-19，生产环境）：

- `114.114.114.114` → 江苏省南京市；`223.5.5.5` → 浙江省杭州市；`101.226.4.6` → 上海市；
  `203.198.23.5` → 香港特别行政区；`8.8.8.8` / `192.168.1.10` → `located=false`。
- 通过代理头（`X-Real-IP` / `X-Forwarded-For`）传入的 IP 能正确落库到 `posts.province_id`；
  集成测试 `RegionFlowIntegrationTest` 用 `X-Forwarded-For: 114.114.114.114` 断言省份快照与 `pm_region` 编码一致。

## 八、后续：评论与回复

PRD §2.2 一期不做评论区/回复。等新增 `post_comments` / `comment_replies` 时统一遵守：

1. 表内同样加 `province_id BIGINT NULL` + `province_name VARCHAR(64) NULL`，命名与 `posts` 一致。
2. 写入仍走 `ContentRegionResolver.currentProvince()` + `RegionSupport`，不复制解析逻辑。
3. 详情/列表查询把两列取出（`rowColumns` 口径），响应字段沿用 `provinceId` / `provinceName`。
