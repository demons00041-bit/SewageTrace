# SewageTrace 历史记录（已归档）

> 状态：**历史档案**，非当前应用文档。当前产品为 **UM RainPath（马大雨行）**。

## 概况

- **产品名**：SewageTrace（早期阶段沿用工程目录名 UM-RainPath）
- **阶段**：WIA2007 课程项目早期原型，v1.0.0 – v1.2.0（2026-10-17 至 2026-12-23）
- **主题**：SDG 6（Clean Water and Sanitation）校园水体污染识别与治理追踪 —— 拍下照片 → AI 判定污染等级（R0–R4）→ 自动生成工单 → 跟踪治理进度。
- **团队与课程**：Universiti Malaya · WIA2007 Mobile Application Development Group Project。
- **演进**：经校园调研与需求复盘，团队自 2026-12-26 的 v2.0.0 起将主题全面重构为 **SDG 13 Target 13.3 · UM RainPath 雨季校园道路通行预测与互助应用**。

## 保留与清理说明

- 本文件是当前仓库中**唯一**保留的 SewageTrace 记录。
- SewageTrace 时期的流程截图、水质排放标准资产（`standards.json`）、旧版开发交接 README 与 v1.x 变更日志已从当前仓库工作树移除；三个旧版发布包（`SewageTrace-demo.apk` / `SewageTrace-source.zip`）及其 Release 已从 GitHub Releases 删除。
- 旧代码与旧截图仍可在 Git 提交历史中查阅；本记录不随当前版本功能更新。
- 归档日志中提到的 `screenshots/` 文件（`p01_*`–`p03_*`、`r01_*`–`r30_*`、`v12_*`、`v13_*`）均已从当前仓库移除，仅存在于 Git 历史。

- 当前代码中部分内部标识符（如 `R0–R4` 兼容映射、`Booking`、`AgencyType`、`EvidenceDim.EUTROPHICATION` 等）为兼容既有数据库/接口而保留原名，其用户可见内容均已映射为 UM RainPath 的雨季路况功能，不属于 SewageTrace 资产。

## 原更新日志（v1.2.0 – v1.0.0，归档）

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
| `UM-RainPath-demo.apk` | 63,699,783 字节（60.7 MiB） | `173A68239B0B71257CFFC33B8FFCADE4E539E1E4EC8D59ECA84A5E7885DAB01E` |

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
