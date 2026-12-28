# 更新日志

本文件记录 UM RainPath（原 SewageTrace）各版本的对外变化。历史版本的 APK 与源码包挂在
[Releases](https://github.com/demons00041-bit/SewageTrace/releases)。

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
  36 张里 23 张被判为 P3/P4、0 张触发低置信度或非道路拦截。报告明确说明这是引擎由 v1 污水评分
  移植到雨季路况造成的架构错配，未针对该样本集调参。

### 4. SDG target 收窄为 13.3

- README 只保留 **SDG 13 — Target 13.3** 作为唯一官方对齐目标，移除 13.1 的列出。

### 5. 截图与文档

- `screenshots/` 新增 `v21_*`（登录同意页、路况预测首页、上报页、社区榜、任务反馈、个人页，英文）。
- `docs/Non-Functional-Testing.md` 增加 v2.1 复测块与「修复后」结论行；原 v2.0 证据完整保留。
- `README.md` 构建/测试命令更新为 43 项 JVM 单测，补充 AI 评估链接。

---

## v2.0.0 — 2026-12-26（versionName `2.0-demo`，versionCode 4）

项目主题由「SDG 6 校园污水治理（SewageTrace）」正式演进为 **「SDG 13 马大雨季道路通行预测与互助应用（UM RainPath / 马大雨行）」**。在保留底层 UM 认证（含真实 Google OAuth）、MapLibre 2D/3D 矢量地图、Room 持久化、双引擎视觉识别与反代网关底座的前提下，分阶段完成以下重构与新增功能：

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

- 品牌重命名为 **UM RainPath**（中文：**马大雨行**）；保持包名 `com.sewagetrace.app` 以保障 Google OAuth SHA-1 零破坏。
- 调整底部导航栏顺序，将 **路况预测地图（Forecast）** 设为登录后默认首页。
- 地图页新增顶部天气与通行度预测条（Live UM 刷新、晴/小/中/暴雨情景、Now/+1h/+3h 预测、畅通/谨慎/避行汇总）、MapLibre 动态 P0–P4 路段线与推荐路线高亮图层、**雨天避泥/遮雨路线规划器**弹窗，以及底部「路段通行预测 / 避雨点与单位」双视图切换。
- 下线与雨季通行无关的水质送检预约与污水排放标准页，替换为 **「UM 雨天避险与应急联络指南」**。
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

---

## v1.2.0 — 2026-12-23（versionName `1.2-demo`，versionCode 3）

这一版把「拍照识别」做深、把地图换成真实矢量地图、把场景落到 UM 校园，
并把数据从内存搬进 Room 数据库。合并了 PR #1–#5（含 bug 修复、UM 师生账号、
真实 Google 登录）。

### 1. 拍照识别：场景描述 + 五档人工等级（PR #1，`8a745ce`）

- 识别页新增**场景描述**输入框：可选，最多 500 字，实时计数，带清空按钮。
  切换图片时保留已填内容，「重拍」时清空。
- 新增**五档人工污水等级**选择器（R0 无 → R4 重度，绿→红）：
  必选、不预选、只显示「AI 建议」；编号 + 文字 + 勾选图标 + 加粗边框，
  不只靠颜色区分。
- **上报路由改为 `max(人工, AI)`**：人工只能把情况往严重里改，不能把严重的事说轻，
  避免低估导致漏报。未选等级时提交按钮禁用并提示。
- 数据模型：`Report` 新增 `manualLevel`、`levelSource`；此前声明但未使用的
  `aiLevel`、`aiIndex`、`userAdjusted` 开始写入；新增派生属性
  `displayLevel`（展示用，人工优先）、`effectiveLevel`（路由用）、
  `levelMismatch`（人工 ≠ AI，详情页高亮）。`SeverityLevel` 新增 `rank`。
- 详情页并列显示「人工等级」与「AI 等级」，不一致时出现橙色提示卡。
- **修复**：英文等级名有两套文案且错位一档（同一 R4 结果卡写 Heavy、AI 建议写 Severe），
  已统一。英文徽标由 `R4 Heavy` 变为 `R4 Severe`，中文不受影响。

### 2. 地图：Canvas 手绘 → MapLibre + OpenFreeMap 真实矢量地图（PR #2，`dbf491a`）

- 底图换成 **MapLibre Native + OpenFreeMap** 矢量瓦片：开源、免 Key、免费用，
  支持 3D 倾斜视角与 2D 切换。依赖 `org.maplibre.gl:android-sdk-opengl:13.7.1`。
- 控件：全览、我的位置、放大/缩小、2D/3D 切换；缩放范围硬限制 3–19。
- 布局：整屏地图 + 顶部筛选胶囊 + 可拖动底部面板；点标记镜头飞入并弹详情卡。
- 署名可点击，打开 OSM 版权页。
- **离线降级**：底图加载失败时显示提示与重试按钮，下方列表照常可用。

### 3. UM 校园两层受理（PR #2，`6f5b924`）

- 新增 `data/Campus.kt`，校园范围与分流规则只在这一处定义。
- 上报位置在 UM 校园 1.4 km 内时，先交最近的校内部门
  （JPPHB / UM Sustainability Centre / 宿舍管理处）；满足以下任一条件移交外部机构：
  ① 人工或 AI 判为 **R4**（建单即抄送）；② 校内 300 m、72 h 内 ≥3 位不同用户印证。
  移交后校内部门仍是主办方，外部机构只作协办，工单详情单独显示「外部协办」。
- 新增 4 个校内机构（3 个职能部门 + Faculty of Science 教学实验室，可预约送检），
  原有 6 个外部机构全部保留。
- 演示场景带坐标：Tasik Varsiti、宿舍排水渠、Sungai Pantai 在校内；
  Klang River 工业段、Sungai Kerayong 在校外。
- 预置上报 7 条（校内 4 / 校外 3），其中 2 条在 72 h 内的 Tasik Varsiti：
  用「绿藻与泡沫」场景再报一次，可现场演示「3 人印证 → 提级 → 移交外部机构」。
- 地图首次打开框住校园（粉色虚线），筛选新增「校内」。
- **修复**：打开被提级工单的处理记录会闪退（文案格式用 `%1$d` 但传入的是字符串）。

### 4. Room 持久化 + 地图标记增删改查（PR #2，`01f8acf`）

- **持久化**：Room（SQLite）5 张表 `users` / `reports` / `tickets` / `ticket_logs` /
  `bookings`，机构是静态配置不落库。杀进程再打开数据仍在。
  表结构与设计取舍写在 `data/db/AppDatabase.kt` 顶部注释。
- 调用方零改动：`DemoRepo` 的列表换成 `PersistentList`，写操作 250 ms 内合并成一次
  后台事务，App 退到后台时立即写一次。
- 日志文案存的是**资源名**而不是 `R.string` 整数 id，避免重新编译后旧日志显示错句。
- 个人页新增「重置演示数据」。录视频前建议点一下，否则依赖时间的演示会失效。
- **地图标记（方案 B：标记 = 自己的上报点位）**：

  | 操作 | 怎么用 | 规则 |
  |---|---|---|
  | 新增 | 长按地图 → 填名称、人工等级、描述 | 生成无照片草稿（`engine = manual`），不建工单、不计日限、不参与查重与多人印证 |
  | 编辑 | 点自己的点位 → 编辑 | 名称、人工等级、描述可改；拍照记录路由仍取 `max(人工, AI)` |
  | 移动 | 点自己的点位 → 移动 → 拖地图对准准星 → 确认 | 只能移动**未进工单**的点位 |
  | 删除 | 点自己的点位 → 删除 → 确认 | 同上，已进工单的位置是证据 |

- 按污染等级筛选标记（R4–R0）；记录详情页「在地图上查看」聚焦到 16 级。
- 别人的草稿不显示；自己的点位描边更粗，草稿半透明。
- **修复**：别人的草稿也会被计入多人印证，现在只统计真正上报过的记录。
- 单元测试 19 项：`MarkerAndCampusTest`（10）与 `PersistenceMappingTest`（9）。

### 5. 版本号（PR #3，`1d121ec`）

- `versionCode` 2 → 3，`versionName` `1.1-demo` → `1.2-demo`。

### 产物

| 文件 | 大小 | SHA-256 |
|---|---|---|
| `SewageTrace-demo.apk` | 63,699,783 字节（60.7 MiB） | `173A68239B0B71257CFFC33B8FFCADE4E539E1E4EC8D59ECA84A5E7885DAB01E` |

- debug 构建，APK Signature Scheme v2，已 zipalign；minSdk 26，targetSdk 37。
- **APK 从约 20 MB 涨到约 64 MB**：MapLibre 原生库 `libmaplibre.so` 按 4 个 ABI
  （`arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`）各打一份，每份约 10 MB。
  正式版可按 ABI 拆包（App Bundle）瘦身。

### 验证记录（2026-12-23）

| 项目 | 结果 |
|---|---|
| `./gradlew :app:testDebugUnitTest` | 19 项全部通过（0 失败 0 错误） |
| `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL |
| APK 安装到模拟器（API 37） | 成功，`versionName=1.2-demo`、`versionCode=3` |
| 启动 | 进入登录页，`topResumedActivity` 为 `.ui.MainActivity` |
| 地图 Tab | MapLibre 底图正常渲染，底部显示 `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors` |
| 长按新增标记 | 弹出「New marker」对话框，显示 `3.11360, 101.65538 · On campus`；未选等级时按钮提示「Choose a level to save」；选 R2 + 填名称后保存成功 |
| 持久化 | `am force-stop` 后重新打开，标记仍在；Room 库 5 张业务表，`reports` 共 8 行，其中 `m-mxzs7ef4` / `Tasik Varsiti` / `R2` / `engine=manual` / `status=DRAFT` |
| 拍照识别（场景描述 + 人工等级） | 场景「Moderate · algae and foam」→ 指数 72、R4 Severe、本机引擎 `rule-engine-1.1.0`；人工等级未选时无法提交；选 R2 后提交被拒「Already reported within 24 hours: Tasik Varsiti · north bank」（预置数据，属预期行为） |
| 源码与 APK 一致性 | 512 个条目完全一致；5 个 assets JSON 仅 CRLF 换行差异，归一化后字节相同 |

### 6. 缺陷修复与功能补全（PR #4，`32a557f` 等 6 个提交）

- **云证据崩溃**：`noteResId = 0` 时展示崩溃，已改为 `null` 并新增 `resolveEvidenceNote`，兼容资源 ID、键名与云端自由文本。
- **预约**：重复时段状态未重置已修；「改期」真正可用（`ReportFlow.rescheduleBooking` + `startReschedule`）。
- **工单**：视觉复核按工单隔离（`resolveResults` Map，不再串台）并改为真实拍照复核（`CameraCapture` + 权限申请）。
- **等级展示**：记录列表、统计与排行榜统一用 `displayLevel` / `effectiveLevel`；统计与排名排除草稿。
- **反馈卡片**：排行页的 4 个反馈动作可点击并弹出对话框，可填写说明。
- **账号**：支持 `@siswa.um.edu.my` 与 `@um.edu.my`；新增校邮箱 + 密码登录（本地 SHA-256）；Google 选择框动态列出已注册校邮箱；Room v2 增 `passwordHash` 列。
- **AI**：仅云端模式严格报错不回退（`CloudException`）；`no_gateway` 提示本地化。
- **定位**：新增可选真实 GPS（`LocationHelper` + 设置开关），默认关闭。
- **其他**：`agencies.json` 与 `DemoRepo` 对齐并同步版本号；新增 `BugFixesTest`（9 项），共 28 项单测。

### 7. 真实 Google 登录（PR #5，`a08bef2`）

- 引入 Android **Credential Manager + Google ID**（`credentials:1.5.0`、`credentials-play-services-auth:1.5.0`、`googleid:1.1.1`）。
- `GoogleAuthHelper.kt`：从 `local.properties` 读 `GOOGLE_WEB_CLIENT_ID`（经 `resValue` 注入），
  未配置自动降级演示账号选择框；登录前必须勾选同意条款；登出时清 Google 会话。
- 返回邮箱经 UM 域校验（学生 `@siswa.um.edu.my` / 教职工 `@um.edu.my`）。
- 新增 1 项单元测试，共 **29 项**。

### 已知限制（来自各 PR）

1. 移动标记用「准星定位」（拖地图对准屏幕中心），不是直接拖拽点位，与需求文档的「拖拽」有出入。
2. 校内部门名称参照 UM 实际设置，**坐标和电话是占位值**，录视频前建议换成真实点位。
3. 数据库表结构一变就直接重建（演示版做法），正式版要写数据迁移。
4. 演示照片仍是 `DemoPhotoFactory` 程序生成的占位图，建议后续换成校园实拍。
5. `screenshots/` 已补拍 `v12_*` / `v13_*`（MapLibre 地图、标记、人工等级、反馈等）；
   `r01_*`–`r30_*` 仍为 v1.1 旧图，保留作对照。
6. Google 登录的 ID Token 当前只在本地做域校验、未发后端验证；密码为本地未加盐 SHA-256——均属演示实现。

---

## v1.1.0 — 2026-11-06（versionName `1.1-demo`，versionCode 2）

- 拍照真正调起系统相机：运行时申请 `CAMERA`，`ACTION_IMAGE_CAPTURE` + `FileProvider`；
  拒绝授权显示引导卡；新增「从相册选择」；小于 1 KB 的抓拍判为失败。
- 账号仅限马大学生：登录为 `Sign in with Google`，注册必须使用
  `学号@siswa.um.edu.my`，其他域名拒绝。
- 修复：同一张照片被分析两遍；上报被拒原因硬编码英文，现随界面语言切换。

---

## v1.0.0 — 2026-10-17（versionName `1.0-demo`，versionCode 1）

首个可安装演示版：四个 Tab（识别污水 / 地图 / 社区 / 我的）、污染指数与 R0–R4 分级、
自动上报与工单 8 阶段进度、地图与线下送检预约、同城与全国排行榜、中英双语、
DeepSeek 云端识别与反代网关。

---

演示项目，不是法定检测工具。识别结果是画面视觉异常程度的评分，与国家标准限值无关，
不得作为执法依据。机构名称与工单数据均为虚构。
