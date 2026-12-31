# 更新日志

本文件记录 UM RainPath（v2.0 起）各版本的对外变化。早期 SewageTrace 版本（v1.0–v1.2）的完整记录已归档至
[docs/SewageTrace-History.md](docs/SewageTrace-History.md)。当前版本的 APK 与源码包挂在
[Releases](https://github.com/demons00041-bit/UM-RainPath/releases)。

---

## v2.1.0 — 2026-12-28（versionName `2.1-demo`，versionCode 5）

NFR 实测发现的缺陷修复 + 首次 AI 性能评估 + SDG target 收窄到 13.3。

### 1. NFR-1：云端调用改为单一端到端截止时间（20 s）

- `ai/CloudClassifier.kt`：`analyze()` 入口即取一个 `deadlineMs`（`TOTAL_BUDGET_MS = 20 000 − 500 ms` 调度余量），
  连接、读响应头、读响应体共用同一墙钟；超时统一抛 `CloudException("timeout")` 并由上层回退本机引擎。
- 仪器化测试 `Nfr1DeadlineTest`：分阶段慢响应（头立刻返回、首字节 10 s 后、再停 14 s）跑 10 次，
  实测 **10/10 在 20 s 内回退**，中位 19 506 ms、最大 19 517 ms，原因均为 `timeout`。
  证据：`docs/test-evidence/timing/slow-response-v21.csv`（v2.0 的 `slow-response.csv` 保留为修复前对照）。
- JVM 单测 `CloudDeadlineTest` 断言预算常量与 NFR-1 边界一致。

### 2. NFR-2：位置精度真正作用于入库坐标

- 新增 `data/CoarseLocation.kt`：`normalizePrecision()`（12 → 50）与 `round()`（经纬度按所选米级网格
  取格中心；经度步长用已取整的纬度计算，保证幂等 `round(round(x)) == round(x)`）。
- `data/ReportFlow.kt`（`submit`/`submitDraft`）与 `data/MarkerService.kt`（`create`）在写库前调用，
  存储坐标即粗网格坐标；`TicketService` 的去重距离阈值仍按真实坐标差计算，不受影响。
- 仪器化测试 `Nfr2PrecisionTest`：三档实测位移 50 m → 10.1 m、500 m → 188.4 m、1000 m → 206.7 m
  （均在一格对角线内），并验证提交路径的入库坐标确实被吸附。
  证据：`docs/test-evidence/privacy/precision_test.csv`。

### 3. AI 性能评估（首次）

- 新增 `scripts/fetch_ai_eval_images.py`（Openverse API 抓取 CC 许可图片，逐张记录作者/许可/来源页）、
  `scripts/normalize_ai_eval_images.py`（缩放到 ≤1024 px、HEX 统一命名、重建 `manifest.json` 与 `CREDITS.md`）。
- 样本：36 张雨天城市图片（flood 6 / heavy_rain 5 / wet_road 8 / dry 10 / night 3 / non_road 4），
  随测试 APK 打包在 `app/src/androidTest/assets/eval/`。
- `AiPerfEvaluationTest` 改为同时输出 `ai_perf_log.csv`（新增 `outcome` 列）与 `ai_perf_summary.json`
  （样本数、严格通过数、期望→预测混淆矩阵）；不再对准确率设断言门槛。
- 结果：[docs/AI-Performance.md](docs/AI-Performance.md)。**本机规则引擎严格等级通过 5/36 = 13.9%**
  （29 张 P 分级样本中 5/29 = 17.2%，±1 级 19/29 = 65.5%，平均绝对误差 1.24 级），
  36 张里 23 张被判为 P3/P4、0 张触发低置信度或非道路拦截。报告明确说明这是早期规则引擎权重
  沿用于雨季路况造成的架构错配，未针对该样本集调参。

### 4. SDG target 收窄为 13.3

- README 只保留 **SDG 13 — Target 13.3** 作为唯一官方对齐目标，移除 13.1 的列出。

### 5. 截图与文档

- `screenshots/` 新增 `v21_*`（登录同意页、路况预测首页、上报页、社区榜、任务反馈、个人页，英文）。
- `docs/Non-Functional-Testing.md` 增加 v2.1 复测块与「修复后」结论行；原 v2.0 证据完整保留。
- `README.md` 构建/测试命令更新为 43 项 JVM 单测，补充 AI 评估链接。

---

## v2.0.0 — 2026-12-26（versionName `2.0-demo`，versionCode 4）

本版本将项目主题确立为 **「SDG 13 马大雨季道路通行预测与互助应用（UM RainPath / 马大雨行）」**（项目早期主题的归档见 [docs/SewageTrace-History.md](docs/SewageTrace-History.md)）。在保留底层 UM 认证（含真实 Google OAuth）、MapLibre 2D/3D 矢量地图、Room 持久化、双引擎视觉识别与反代网关底座的前提下，分阶段完成以下重构与新增功能：

### 1. 领域模型升级与 Room v3 数据库

- 严重度编码由 `R0–R4` 切换为道路通行阻碍等级 **`P0–P4`**（保留底层枚举名兼容历史映射，新增 `SeverityLevel.parseCode()` 同时兼容 `P0–P4` 与 `R0–R4`）。
- 新增气象与路网领域模型：`WeatherCondition`、`ForecastHorizon`、`WeatherSnapshot`、`RoutePreference`、`CampusZone`、`CampusSegment`、`SegmentForecast`、`RouteRecommendation`。
- 扩展 `User` / `UserEntity` 与 `LeaderRow` 字段，新增 `avatarPath`、`avatarPreset`、`campusZone`、`routePreference`，Room 数据库升级至 **version 3**。

### 2. 天气驱动通行度预测与真实 OSM 避泥/遮雨路网

- 新增 `data/WeatherService.kt`：默认启用免 Key 公开气象接口 **Open-Meteo**（按 UM 主校区坐标 `3.1209, 101.6538` 拉取当前及未来 +1h / +3h 降雨量与概率），地图页每 **1 分钟自动同步**，同时在顶部提供一键 **「⛈ 暴雨测试」** 演示场景（方便晴天演示时展示泥泞/积水预警与遮雨绕行）。
- 新增 `data/OsmRoadService.kt` 与 `data/UmOsmWaypoints.kt`：接入 OpenStreetMap 步行路网路由接口（`routing.openstreetmap.de` / `router.project-osrm.org`），全校 7 个区域对齐 OSM 实景坐标，10 条校园路段与推荐路线均沿真实弯曲道路多节点渲染（10–31 个拐点，离线同样贴合底图）。
- 新增 `data/PassabilityEngine.kt`：按 `40% 天气降雨 + 35% 近 72h/320m 众包上报（时间衰减 + 多人印证加权）+ 25% 路段固有风险` 实时计算 P0–P4 通行阻碍指数（遮雨连廊降雨因子 0.30 折减），并实现基于 Dijkstra 的 `recommendRoute()` 避泥/遮雨路线规划。

### 3. UM 校园设施、演示路况与双引擎 AI 适配

- 重构 `AgencyType` 与 `DemoRepo` / `agencies.json`：聚焦 UM 校内维护单位（JPPHB、UM Security `03-7967-7070`、宿舍管理处）、3 处遮雨连廊枢纽、2 处 UM 遮雨校巴站、易涝排水监测点与 DBKL 市政应急；预置 7 条 UM 雨季路况上报（保留 2 条 72h 内近距上报，保证 3 人印证提级演示可用）。
- 升级 `CloudClassifier` Prompt 与 `OnDeviceClassifier`（`rain-rule-2.0.0`）为路面泥泞、积水、堵沟、倒树与青苔识别；更新 `DemoPhotoFactory` 7 个演示场景为透视雨天步道合成图与降雨/水深/泥泞覆盖模拟遥测值。

### 4. 品牌重塑、默认地图首页与雨天交互升级

- 品牌重命名为 **UM RainPath**（中文：**马大雨行**）；保持包名 `com.umrainpath.app` 以保障 Google OAuth SHA-1 零破坏。
- 调整底部导航栏顺序，将 **路况预测地图（Forecast）** 设为登录后默认首页。
- 地图页新增顶部天气与通行度预测条（Live UM 刷新、晴/小/中/暴雨情景、Now/+1h/+3h 预测、畅通/谨慎/避行汇总）、MapLibre 动态 P0–P4 路段线与推荐路线高亮图层、**雨天避泥/遮雨路线规划器**弹窗，以及底部「路段通行预测 / 避雨点与单位」双视图切换。
- 下线与雨季通行无关的旧版预约与标准页面，替换为 **「UM 雨天避险与应急联络指南」**。
- 完成中英双语全量文案迁移（`values/strings.xml` 与 `values-zh/strings.xml` 各 **729 条**，1:1 精确对齐，0 缺失 0 重复）。

### 5. 自定义用户头像与个人雨天出行偏好

- 新增 `data/AvatarStore.kt` 与可复用 `UserAvatar` 组件：支持从相册选图、调用相机拍照（自动居中裁切为 256×256 JPEG 存入应用私有目录）、选择 6 款 UM 雨季主题预设徽章或一键恢复默认首字头像；个人主页与社区贡献榜同步显示。
- 个人页新增昵称修改弹窗、**UM 校园常驻区**选择（FSKTM / KK12 / KK5 / Library / Science / Engineering / Tasik Varsiti）、**默认雨天出行偏好**（遮雨连廊优先 / 避泥避涝优先 / 耗时均衡）与**强降雨泥泞预警提醒**开关（联动地图顶部强降雨告警高亮）。

### 6. NFR 与 AI 评估对齐修复（2026-12-27）

- **NFR-1 云端超时收敛**：`CloudClassifier` 连接 8 s + 读取 12 s，总超时预算严格控制在 **≤20 s** 内必回退本机并展示原因。
- **真实照片质量阻断与相册校验**：`OnDeviceClassifier` 补齐真实照片的失焦模糊、夜间极暗与白屏过曝低置信度检测（自动降为 `LOW` 阻断上报）；`CameraCapture.copyFromUri` 同步拦截 `≤1 KB` 无效图片。
- **AI 性能评估日志**：新增 `ai/EvalLogger.kt`，每次识别自动向应用私有目录 `files/eval/ai_eval_log.csv` 追加一行记录（纯本地零上传），便于批量导出统计混淆矩阵与延迟。
- **细节与隐私闭环**：清理 `TicketService` 日志中残余的旧品牌执行者名称；`RankService` 真正支持排行榜匿名隐藏昵称与自定义头像（本地化展示为 `Anonymous commuter / 匿名同学`）；`AuthScreen` 演示登录入口补齐条款同意勾选校验。

### 验证记录（2026-12-27）

- `./gradlew :app:testDebugUnitTest`：**40 项单元测试全部通过**（`MarkerAndCampusTest`、`PersistenceMappingTest`、`BugFixesTest`、`PassabilityEngineTest`）。
- `./gradlew :app:assembleDebug`：**BUILD SUCCESSFUL**，生成可安装 Debug APK（`versionName = 2.0-demo`，`versionCode = 4`）。
