# IP 归属地库维护（ip2region v4 xdb）

省市区「IP → 省份」解析的数据文件放在
`ruoyi-pets/src/main/resources/ip/ip2region_v4.xdb`，随 jar 打包，运行期纯内存查询，
不调用任何在线 IP 服务。

## 一、文件与来源

| 项 | 值 |
| --- | --- |
| 文件 | `ip2region_v4.xdb`（约 11 MB） |
| 上游 | https://github.com/lionsoul2014/ip2region （`data/ip2region_v4.xdb`） |
| 结构版本 | xdb v3（头 8 字节：`03 00 01 00 …`），IPv4 |
| 客户端 | Maven `org.lionsoul:ip2region:3.3.8`（`Searcher.newWithBuffer(Version.IPv4, buffer)`） |
| 数据结构 | 每段 region 为 `国家\|省\|市\|ISP\|国家代码`，例如 `中国\|江苏省\|南京市\|电信\|CN` |
| 名称约定 | 省份：直辖市带「市」、自治区用简称（新疆/西藏/广西/宁夏）、港澳用「特别行政区」全称 |

## 二、更新步骤

```bash
# 1. 取新库（任选其一）
#    a) 浏览器/镜像下载上游 data/ip2region_v4.xdb
curl -sSL -H 'Accept: application/vnd.github.raw' \
  -o /tmp/ip2region_v4.xdb \
  https://api.github.com/repos/lionsoul2014/ip2region/git/blobs/<最新 commit 的 blob sha>

# 2. 校验结构版本（第 3、4 字节为 03 00 表示 xdb v3）
xxd -l 8 /tmp/ip2region_v4.xdb

# 3. 替换并跑单测确认解析仍然正确
cp /tmp/ip2region_v4.xdb backend/ruoyi-pets/src/main/resources/ip/ip2region_v4.xdb
cd backend && JAVA_HOME=<jdk21> mvn -o -pl ruoyi-pets -am test \
  -Dtest='IpRegionServiceTest' -Dsurefire.failIfNoSpecifiedTests=false

# 4. 重新打包 + 部署（库在 jar 内，必须重建 jar 才生效）
mvn -pl ruoyi-front -am -DskipTests package
```

> `raw.githubusercontent.com` 在部分网络下不可达，用 GitHub blobs API（`api.github.com`，
> 带 `Accept: application/vnd.github.raw`）或本地代理下载均可。

## 三、换库后必须回归的点

1. `IpRegionServiceTest`：`114.114.114.114 → 江苏省`、`101.226.4.6 → 上海市`、
   `203.198.23.5 → 香港特别行政区`、`8.8.8.8 / 192.168.x → located=false`。
2. 上游若把「自治区」改成全称（如 `新疆维吾尔自治区`），解析仍会命中：
   `RegionService#matchProvince` 会去掉 `自治区/特别行政区/省/市` 等后缀再比对。
3. 若上游新增了库里没有的省份名，表现为该 IP `located=false`（不会误判），
   需要在 `sql/pets-me-region.sql` 与 `pm_region` 里补对应省级记录。

## 四、常见问题

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 启动日志 `IP 库不存在` / `加载失败` | 资源没打进 jar、路径写错 | 确认 `resources/ip/ip2region_v4.xdb` 存在；`pets.region.xdb-location` 默认 `classpath:ip/ip2region_v4.xdb` |
| 全部内容都没有省份 | 客户端 IP 取成了容器网关（172.x） | 检查 nginx 是否透传 `X-Real-IP`；`ClientIpResolverTest` 锁定了取值优先级 |
| 提示 `invalid xdb file version` | 拿到的是 v2 结构的老库（`data/ip2region.xdb`） | 用 `ip2region_v4.xdb`；v2 老库需要 ip2region 2.x 客户端 |
| 内存占用上升约 11 MB | `newWithBuffer` 把整库读进堆 | 属预期；只加载一次，`front`/`admin` 各一份 |
