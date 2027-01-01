# UM RainPath（马大雨行）— UM 雨季校园道路通行预测与互助应用

面向 **Universiti Malaya（UM）** 校园热带强降雨场景的 Android 移动应用（WIA2007 Mobile Application Development 课程项目，当前版本 **`v2.1-demo` / `versionCode 5`**）。

本应用综合**实时与短临天气状况（Open-Meteo + 离线情景模拟）、校园历史泥泞/积水上报记录及现场视觉识别结果**，动态评估并预测 UM 校园内 10 条核心步行与通勤路段的通行便利度（方便通行 / 谨慎通行 / 不便通行），在 2D/3D 校园矢量地图上直观呈现 P0–P4 路段热力线、遮雨连廊与避泥绕行路线，同时支持师生上报路况隐患、跟踪校内排障进度，并提供自定义用户头像、常驻校片区与雨天出行偏好设置。

> **文档状态与声明**：本应用已完成「**SDG 13 UM 雨季道路通行预测（UM RainPath v2.1）**」的全量验证（**51 项** JVM 单元测试通过、中英双语 730 条文案 1:1 对齐、OpenStreetMap 真实道路折线贴合、Open-Meteo 每 1 分钟实时天气同步 + 暴雨测试场景、NFR 实测证据、AI 评估结果、Debug APK 构建通过）。为保障已配置的 Google OAuth SHA-1 与既有目录结构兼容，内部 Android 包名保留 `com.umrainpath.app`、工程目录保留 `UM-RainPath/`。  
> **使用免责声明**：本应用为校园气候适应与出行辅助演示系统，不构成官方气象预警、交通管制或法定检测结论。极端强降雨、雷暴、深积水或倒树等场景下，请以现场实际状况及马来亚大学官方安全通告（校安 24h 热线 `03-7967-7070`）为准。

---

## 目录

1. [项目定位与 SDG 对齐](#一项目定位与-sdg-对齐)
2. [需求变更说明：变更动因与演进方案](#二需求变更说明变更动因与演进方案)
3. [核心功能体系（五大模块）](#三核心功能体系五大模块)
4. [数据持久化与密钥安全设计](#四数据持久化与密钥安全设计)
5. [构建环境与快速开始](#五构建环境与快速开始)
6. [代码目录与当前演进基线](#六代码目录与当前演进基线)
7. [演示边界与开源许可](#七演示边界与开源许可)

---

## 一、项目定位与 SDG 对齐

- **所属可持续发展目标**：**SDG 13 — Climate Action（气候行动）**
  - **Target 13.3**：通过实时风险预警、众包路况共享与安全通行指引，提升社区的减灾与气候适应能力（Improve education, awareness-raising and human and institutional capacity on climate change mitigation, adaptation, impact reduction and early warning）。
  - 说明：项目只对齐 **一个 target（13.3）**，不把 13.1 列为官方目标；实时天气、避泥/遮雨路线指引与校园路况上报共同服务于 13.3 的「预警—教育—能力建设」路径。
- **校园问题背景**：马来亚大学位于热带雨林气候区，高频午后雷阵雨与季风期强降雨常导致校内步行道泥泞湿滑、低洼路段短时积水、排水沟淤塞及树枝倒伏，对学生在宿舍区（Kolej Kediaman）、各教学学院与校巴站点之间的日常步行与通勤造成显著不便与安全隐患。

---

## 二、项目演进记录

当前版本（v2.0 起）的产品主题为 **UM RainPath（马大雨行）— SDG 13 Target 13.3 校园雨季道路通行预测与互助应用**。团队早期（v1.0–v1.2）曾制作名为 SewageTrace 的 SDG 6 校园污水治理原型；经校园调研与需求复盘，v2.0 起全面转型为当前主题。旧主题的截图、资产、开发说明与安装包已从当前仓库和 Releases 移除，仅保留一份 Markdown 历史记录：[docs/SewageTrace-History.md](docs/SewageTrace-History.md)。

- **v2.0（2026-12-26）**：接入 Open-Meteo 实时降雨与 10 条 UM 路段融合通行度预测（`PassabilityEngine`），上线 MapLibre 2D/3D 真实 OSM 路网与避泥/遮雨路线（Dijkstra）、P0–P4 通行阻碍等级、自定义头像与雨天出行偏好、Room v3。
- **v2.1（2026-12-28）**：云端调用统一 20 s 端到端截止时间、位置精度写库前吸附、首次 AI 性能评估（36 张样本）、SDG target 收窄为 13.3，详见 [CHANGELOG.md](CHANGELOG.md)。

---

## 三、核心功能体系（五大模块）

[Requirements specification](docs/Requirements-Specification.md) · [Functional requirements (FR1.1–FR5.3)](docs/Functional-Requirements.md) · [Design document](docs/Design-Document.md) · [Implementation and testing evidence](docs/Implementation-and-Testing-Evidence.md) · [Supplemental test record (31 Dec 2026)](docs/test-evidence/v21-supplemental/README.md) · [References](docs/References.md)

应用采用 4 个主导航页（Tab）承载以下五大功能模块：

| 导航 Tab | 核心职责 |
|---|---|
| **地图与预测（Map & Forecast）** | 实时天气与短临降雨状态栏、MapLibre 2D/3D 通行度分布图、方便/不便通行路段高亮、避泥/遮雨绕行建议、长按新增与管理自定义路况标记 |
| **路况上报（Report）** | 相机实拍/相册导入 → AI 识别泥泞积水阻碍等级（P0–P4）→ 填报场景描述与五档人工确认 → 更新实时路况并派发校园排障工单 |
| **社区与排障（Community）** | 校园雨季护航排行榜、个人排障工单 8 阶段进度追踪、现场拍照复核确认恢复通行、全校最新路况动态与反馈申诉 |
| **我的与自定义（Me）** | 自定义用户头像、昵称与校园常驻区管理、雨天出行偏好设置、个人上报历史、双语/AI 引擎/定位与隐私设置 |

### 模块一：天气驱动的道路通行度预测与路线指引

1. **多源融合通行度模型（实时联网 + 规则推算）**：结合 Open-Meteo 实时/短临天气、72 小时内师生实拍上报与路段物理属性，动态计算 UM 10 条核心真实道路的通行阻碍指数（0–100）：
   ```text
   通行阻碍预测分 = 40% × 降雨与天气强度因子（当前降雨量 mm/h 与降水概率；有顶遮雨连廊按 0.30 折减）
                  + 35% × 近期众包上报因子（72h 内距真实道路折线 320m 内的上报，按时间衰减 + 多人印证加权）
                  + 25% × 路段固有属性先验（地势低洼度、泥泞易滑性；晴天无雨且无上报时按 0.25 衰减防误报）
   ```
2. **双模式气象与实时路网支持**：
   - **联网模式（默认，每 1 分钟自动同步）**：通过免密钥公开气象服务（**Open-Meteo**）按 UM 主校区坐标（`3.1209, 101.6538`）拉取实时降水、气温与未来 1h/3h 预报，在地图页每隔 **60 秒**自动刷新并显示同步时间戳；同时通过 **OpenStreetMap 步行路由接口（`OsmRoadService`）**沿真实弯曲校园道路渲染 10–31 节点折线（离线平滑回退同源预提取路网 `UmOsmWaypoints`）；
   - **演示测试模式（一键「⛈ 暴雨测试」）**：支持在晴天演示时一键切换至「暴雨测试场景（32.0 mm/h、降水率 95%）」及其他降雨情景（同时暂停 1 分钟实时覆盖），切回 `Live (1m)` 即恢复自动同步。
3. **五档道路通行等级（P0–P4）**：

| 等级 | 阻碍指数 | 路况特征与通行建议 | 视觉标识 | 派单策略 |
|---|---|---|---|---|
| **P4 严重受阻** | ≥ 70 | ❌ **不便通行**：深积水、重度泥泞或倒树阻断，强烈建议绕行 | 红 | 自动建单并联动应急/外部协办 |
| **P3 明显受阻** | 50–69 | ⚠️ **较不便通行**：明显积水或大面积泥泞湿滑，建议改走遮雨连廊 | 橙 | 自动派单至校内责任单位 |
| **P2 轻度泥泞** | 30–49 | ⚡ **谨慎通行**：局部积水、轻微泥泞或排水口落叶半堵，注意防滑 | 黄 | 自动派单并标记于校园地图 |
| **P1 潮湿可通** | 15–29 | 🟢 **基本方便通行**：路面潮湿但无明显积水与泥泞 | 浅绿 | 仅存本地草稿，不触发工单 |
| **P0 干爽畅通** | < 15 | ✅ **方便通行**：道路干爽通畅或全程有连廊遮蔽 | 绿 | 仅存本地草稿，不触发工单 |

4. **遮雨与避泥指引**：地图支持按设施类别筛选（积水泥泞点 / 遮雨连廊与避雨点 / 校巴站点 / 校内维护单位）及按通行等级（P0–P4）过滤；选择起点与目标学院/宿舍后，优先提示需避开的高风险点位及相对干爽的替代通行路径。

### 模块二：AI 视觉路况识别与众包上报

- **拍照与图片校验**：运行时申请 `CAMERA` 权限，通过 `ACTION_IMAGE_CAPTURE` + `FileProvider` 调用系统相机，同时支持相册选图（复制至私有存储避免临时 URI 失效），相机拍摄与相册导入均拦截 `≤ 1 KB` 的无效/损坏文件。
- **三档识别引擎与回退机制**：
  - **自动模式（默认）**：已配置凭据且联网时调用云端多模态视觉引擎（DeepSeek `deepseek-flash`，总超时预算 **≤20 s**：`connect 8s + read 12s`），失败或超时时优雅降级至本机离线规则引擎并向用户展示明确回退原因；
  - **仅本机模式**：纯离线运行规则引擎（`rain-rule-2.0.0`，基于路面泥水色度、积水反光覆盖、杂物/倒枝纹理及清晰度/亮度质量检测），零网络请求；真实照片若出现严重失焦模糊、夜间极暗或白屏过曝反光也会判定为 `LOW` 置信度并阻断上报；
  - **仅云端模式**：严格调用云端视觉接口（可额外执行语义级 `is_road` 非道路识别），未配置、断网或接口异常时直接呈现本地化错误提示并提供重试或切换自动模式入口。
- **人工复核、防滥用与评估日志**：
  - 支持填写最长 500 字的场景描述，并强制选择五档人工通行等级；
  - 上报路由采用 `max(人工等级, AI 等级)`，防止低估高风险积水/泥泞点位，人工与 AI 不一致时在详情页高亮标注；
  - 低置信度或非道路画面自动阻断上报，P0/P1 默认保留为本地草稿。直接上报和手动提交草稿建单时，同一用户 24 小时内最多上报 5 次。按位置精度取整后，200 m 内的重复上报会提示原记录和可重试时间，可直接查看原工单。
  - **本地 AI 评估日志（`EvalLogger`）**：每次识别自动向应用私有目录 `files/eval/ai_eval_log.csv` 追加一条评估记录（纯本地零上传），便于批量测试校园样本并导出统计混淆矩阵、耗时与阻断率。

### 模块三：UM 校园地图标记与两层排障受理

- **两层受理机制（`data/Campus.kt`）**：
  - **校内范围（UM 1.4 km 围栏）**：优先分派至距离最近的校内责任单位（**JPPHB 发展与资产维护部** / **宿舍管理处** / **UM 校园安全处**）；当判定为 **P4**，或在校内 300 m、72 h 内获 **≥3 位不同用户独立印证**时，自动提级并抄送/移交外部市政排水协办，同时校内部门保留主办责任。
  - **校外周边**：直接分派至对应外部市政/排水管理渠道。
  - **P4 演示**使用 Tasik Varsiti 湖畔低洼路监测点，校内主办、校外协办。默认 50 m 精度下，P4 和 FSKTM 斜坡示例可分别建单。选择 1 km 精度时，两处会落在同一个网格内。
- **地图点位管理（MAP-03）**：支持长按地图创建无照片手动路况草稿，支持对自己点位的编辑、准星移动与删除；已关联至排障工单的点位锁定坐标与删除权限以保障证据完整性。

### 模块四：校园社区护航与治理追踪

- **8 阶段透明进度追踪**：工单进度严格依据公开阶段权重由服务端公式计算，客户端只读展示；进度低于 25% 且连续 7 天无更新自动触发催办。
- **现场复核与异议闭环**：支持用户对工单进度提交异议（回退至「现场核实」），或通过「打开相机复检」确认积水/泥泞是否已清理恢复通行。
- **雨季护航排行榜**按 7 天、30 天或全部时间统计 P2 及以上的有效上报，排除草稿和被驳回的记录。同一人 24 小时内在 1 km 范围内的上报只计首次。匿名用户保留积分，榜单隐藏昵称和头像。校园榜按上报位置筛选，所选时段内得分的校内贡献者不足 5 人时隐藏。全部片区榜同时统计校内和校外上报（PR #12 起）。

### 模块五：UM 身份认证与个性化自定义体系

1. **UM 社区专属认证**：
   - **`Sign in with Google`**：基于 Android Credential Manager + Google ID（`GoogleAuthHelper.kt`），校验返回邮箱须属于 `@siswa.um.edu.my`（学生）或 `@um.edu.my`（教职工）；未配置 `GOOGLE_WEB_CLIENT_ID` 时平滑降级为本地演示账号选择框，登出时清除系统凭据会话。
   - **UM 校邮箱 + 密码**：支持学生与教职工校邮箱注册及本地 SHA-256 哈希登录校验。
   - **免注册体验入口**：提供 `Continue with demo account` 以便快速功能演示（与 Google / 校邮箱登录一致，均需先勾选同意用户须知与隐私政策方可进入）。
2. **自定义用户头像（Custom Avatar）**：
   - 支持从系统相册选取并裁剪、调用相机现场拍摄、或从内置校园主题预设头像中选择；支持一键恢复默认首字母头像。
   - 头像缩略图持久化存储在应用私有目录，路径记录于 Room `users.avatarPath` 字段，同步显示于个人主页、社区排行榜与非匿名上报详情中。
3. **自定义个人资料与出行偏好**：
   - **校园常驻区设置**：用户可配置所属学院或宿舍（如 FSKTM、KK5、KK12、Faculty of Science、Engineering），地图与预警摘要优先展示常驻区周边路况；
   - **雨天通行偏好**：支持自定义路线建议策略（`优先遮雨连廊` / `避开 P3–P4 泥泞积水` / `平衡模式`）及强降雨预警提醒阈值；
   - **隐私与通用偏好**：保留中英双语实时切换（`AppCompatDelegate.setApplicationLocales`）、可选真实设备 GPS 开关（默认关闭使用校园演示坐标，真机实地可一键开启）、**位置模糊精度（50 m / 500 m / 1 km，写库前把坐标吸附到粗网格；见 `data/CoarseLocation.kt`）**及排行榜匿名展示。

### 核心非功能需求（NFR，严格 ≤2 条）

The table lists targets. [Emulator results and evidence](docs/Non-Functional-Testing.md) record the re-measurement after the v2.1 fixes: the 20-second cloud deadline is now one end-to-end budget (slow-body case 10/10 within limit, median 19.5 s), and location precision is applied to stored coordinates (50 m / 500 m / 1 km grids measured on device). The AI evaluation is in [docs/AI-Performance.md](docs/AI-Performance.md) — 36 CC-licensed rainy-city photos, local rule engine exact grade 5/36 (13.9%), with the limitations stated there. A supplemental exploratory check on 11 real UM photos is in [real-um-photo-evaluation.md](docs/test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md) (exact 0/11, floods under-called, dry scenes over-called; local engine only — not an accuracy claim).

| 编号 | 目标与可测指标 | 验证与实现机制 |
|---|---|---|
| **NFR-1 性能与离线可用** | 本机端到端识别 ≤5 s；冷启动与地图首屏 ≤3 s；云端单次调用整体截止时间 **≤20 s**（`connect 8s + read 12s` 但受同一总预算约束）必回退本机并显示原因；飞行模式离线仍可完成拍照识别与本地路网预测 | 实机/模拟器连续 10 次计时取中位数与 P95；慢响应 10 次复测；飞行模式验证离线识别与 `UmOsmWaypoints` 路网渲染 |
| **NFR-2 隐私与显式同意** | 未启用云端 AI 时抓包 0 个图片上传请求；启用后仅发压缩至长边 ≤1280 px 的图片且不含个人身份信息；位置精度选择 50 m / 500 m / 1 km 时**存储的坐标按该网格吸附**；地图/天气联网仅传马大固定公共坐标；所有登录入口（Google / 密码 / 注册 / demo）均须勾选同意条款 | 抓包验证零图片外发、条款未勾选拦截测试（四条路径实测）、精度吸附后草稿坐标核对、排行榜匿名隐藏昵称与头像验证 |

---

## 四、数据持久化与密钥安全设计

### 4.1 本地持久化（Room / SQLite）

- 核心数据表包含 `users` / `reports` / `tickets` / `ticket_logs` / `bookings`，Room 数据库已升级至 **version 3**（`users` 表已扩展 `avatarPath`、`avatarPreset`、`campusZone`、`routePreference` 自定义字段，旧版预约入口已在界面层下线）。
- `DemoRepo` 通过 `PersistentList` 在 250 ms 内自动合并写操作为单次后台事务，并在应用退至后台（`onStop`）时即时落盘。
- 历史工单日志与视觉证据持久化采用**字符串资源名**而非编译期 `R.string` 整数 ID，避免版本升级或语言切换时出现文本错位。

### 4.2 反向代理网关与密钥隔离

为防止第三方 AI 密钥（`sk-`）因 APK 反编译或设备导出配置而泄露，云端视觉识别采用反向代理模式，客户端仅通过 Android Keystore（AES-GCM）加密存储网关签发的 `st:` 设备令牌：

```text
Android App ──(X-ST-Token: st:xxxx)──▶ 反向代理网关 (gateway/) ──(Authorization: Bearer sk-key)──▶ api.deepseek.com
```

`gateway/` 为零第三方 npm 依赖的 Node.js 服务，内置模型白名单、请求字段白名单、分钟/日双级限流、令牌哈希存储与一键吊销，附带 12 项自动化转发自测：

```bash
cd gateway
cp .env.example .env      # 配置 DEEPSEEK_API_KEY 与 ISSUE_SECRET
node server.js            # 启动反代网关（默认端口 8787）
node test/forward.test.js # 运行 12 项假上游自测（不消耗真实额度）
```

---

## 五、构建环境与快速开始

### 环境要求

- **Android Studio**：Narwhal 及以上（支持 AGP 9.4.1）
- **JDK**：17 或更高（本次最终构建与测试在 Temurin 25 上验证）
- **Android SDK**：**Platform 37**（`compileSdk = 37` / `targetSdk = 37`）+ **Build-Tools 36.0.0**
- **最低支持系统**：Android 8.0（API 26）

### 从源码构建与测试

```bash
git clone <本仓库地址>
cd UM-RainPath
./gradlew :app:testDebugUnitTest   # 运行单元测试（51 项全部通过）
./gradlew :app:assembleDebug       # macOS / Linux 构建 Debug APK
gradlew.bat :app:assembleDebug     # Windows 构建 Debug APK
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`（约 62 MB，含 MapLibre 全架构原生库）。

### 可选：启用真实 Google 登录

在 `UM-RainPath/local.properties`（该文件受 `.gitignore` 保护，请勿提交至仓库）末尾添加：

```properties
GOOGLE_WEB_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
```

同时在 Google Cloud Console 为该项目登记 Android 客户端（包名 `com.umrainpath.app` + 对应签名的 SHA-1 指纹）。未配置时自动降级为本地演示账号选择框。

### AI 使用记录与提交清单

- [AI Usage Log — Appendix 2(b) draft (v0.1)](docs/AI-Usage-Log-Appendix-2b-DRAFT.md) — Appendix 2(b) declaration + 19-entry prompt log; **draft**, each member must confirm tool/date/prompt before submission. No AI conversation links are recorded by design. Word version: `docs/AI-Usage-Log-Appendix-2b-DRAFT.docx`; workbook: [AI-Usage-Log.xlsx](docs/AI-Usage-Log.xlsx).
- [Submission Manifest](docs/Submission-Manifest.md) — single source of truth for the final commit, APK SHA-256, Release asset, test evidence and known open items.
- [JVM unit-test evidence (51 tests, 31 Dec 2026)](docs/test-evidence/unit-tests/README.md) — archived JUnit XML + Gradle HTML report from a forced re-run.
- [Stakeholder interview templates](docs/research/stakeholder-interviews/README.md) — pending; no interviews have been collected yet.

---

## 六、代码目录与当前演进基线

```text
.
├─ README.md                 UM RainPath 项目需求变更与技术总览（本文档）
├─ CHANGELOG.md              版本历史记录（v2.0–v2.1）
├─ docs/                     需求规格、设计文档、功能需求、实现与测试证据、NFR 实测、AI 评估、参考文献与 test-evidence/；SewageTrace-History.md 为早期主题归档
├─ scripts/                  AI 评估样本抓取与规范化、NFR/AI 证据收集脚本
├─ UM-RainPath/              Android 工程（Kotlin + Jetpack Compose Material 3，保留原目录名与包名 com.umrainpath.app）
│  ├─ README.md              工程构建细节、云端接口硬约束与排错指南
│  ├─ app/src/main/java/com/umrainpath/app/
│  │  ├─ ai/                 离线雨天路况规则引擎（rain-rule-2.0.0）/ DeepSeek 云端视觉（≤20s 超时）/ 相机与相册校验 / 本地 EvalLogger CSV / 演示场景合成
│  │  ├─ data/               WeatherService / OsmRoadService / UmOsmWaypoints / PassabilityEngine / AvatarStore / DemoRepo / ReportFlow / TicketService / Campus / GoogleAuthHelper
│  │  ├─ data/db/            Room v3 本地数据库与映射层（含用户头像、校园常驻区与出行偏好字段）
│  │  ├─ model/              领域模型、P0–P4 通行等级、天气快照与路段预测模型
│  │  └─ ui/                 4 个主 Tab（默认首页：路况预测地图）与详情/避险指南页面
│  ├─ app/src/main/assets/   UM 校园设施、P0–P4 评分规则与清障流程 JSON 配置
│  └─ app/src/main/res/      英 / 中双语资源（各 730 条，严格 1:1 对齐）
├─ gateway/                  零依赖 Node.js DeepSeek 反代网关及自测脚本
└─ screenshots/              当前版本 v2.1 实机流程截图（`v21_*`）
```

---

## 七、演示边界与开源许可

### 演示版边界说明

| 维度 | 课程演示版范围 | 生产级部署所需条件 |
|---|---|---|
| 气象与通行预测 | 公开免费实时气象（Open-Meteo 每 1 分钟自动同步）+ 一键「暴雨测试」场景 + 三源规则融合推算（非实体地面传感器） | 对接官方气象雷达数据（如 MetMalaysia）与校园物联网排水/积水传感器 |
| 地图与路径指引 | MapLibre + OpenFreeMap 矢量底图、OpenStreetMap 实时步行道路折线（`OsmRoadService`）与 Dijkstra 避泥/遮雨路线推荐 | 校园全量精细连廊/楼梯级无障碍拓扑路网与离线瓦片包 |
| 校内维护工单 | 本地 Room 持久化 + 状态机模拟推进 | 对接 UM 官方设施报修平台与实时推送服务 |
| 身份认证与用户资料 | Credential Manager Google 登录（本地域校验）+ 本地密码哈希 + 本地头像存储 | 后端 ID Token 验签、UM SSO 与对象存储云端同步 |

### 许可与署名

- 地图底图使用 OpenFreeMap / OpenMapTiles / OpenStreetMap 数据，应用内图例须保留 `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors`（ODbL）署名。
- 校内单位联系方式与演示工单数据仅用于教学展示，不代表马来亚大学官方渠道。
- 本项目仅限 WIA2007 课程学习与技术演示使用。
