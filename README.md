# SewageTrace 污水治理

拍下污水照片 → AI 判定污染等级 → 自动生成工单上报校内 / 社区部门 → 在地图上找机构、预约线下送检 → 跟踪治理进度。

一个面向 **Universiti Malaya (UM)** 校园场景的 Android 演示应用：客户端 + 云端识别反代网关 + 全流程截图。

> **这是演示项目，不是法定检测工具。** 识别结果是「画面视觉异常程度」的视觉线索评分，
> 与任何国家标准限值无关，不得作为执法或维权依据。机构名称与工单数据均为虚构。

---

## 界面预览

（以下为 v1.2-demo（含 PR #4、#5）实测截图，2026-12-23 采集）

| 登录（UM 师生账号） | 识别污水 | 识别结果 |
|---|---|---|
| ![登录](screenshots/v13_login.png) | ![识别](screenshots/v13_report_en.png) | ![结果](screenshots/v13_result_en.png) |

| 场景描述 + 五档人工等级 | MapLibre 地图 | 长按新增标记 |
|---|---|---|
| ![人工等级](screenshots/v13_level_en.png) | ![地图](screenshots/v13_map.png) | ![标记](screenshots/v13_marker.png) |

| 全国排行榜 | 任务反馈 / 治理进度 | 我的（设置） |
|---|---|---|
| ![排行榜](screenshots/v13_ranking.png) | ![反馈](screenshots/v13_feedback.png) | ![我的](screenshots/v13_profile.png) |

`screenshots/` 共 52 张：`v13_*` 是最新的 9 张（2026-12-23 重拍，含真实 Google 登录入口、治理进度与反馈）；
`v12_*` 为上一轮，`r01_*`–`r30_*` 是 v1.1 旧截图，均保留作对照。

---

## 快速开始

### 直接安装 APK

到 [Releases](../../releases) 下载最新 `SewageTrace-demo.apk`，直接装到 Android 8.0 以上设备。
最新版是 **v1.2.0**（`versionName 1.2-demo`），更新内容见 [CHANGELOG.md](CHANGELOG.md)。

装好后在登录页点「Continue with demo account」即可进入，不需要注册。

### 从源码构建

```bash
git clone <本仓库地址>
cd SewageTrace
./gradlew :app:assembleDebug      # macOS / Linux
gradlew.bat :app:assembleDebug    # Windows
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（约 67 MB，含 MapLibre 四架构原生库）

**环境要求**：Android Studio Narwhal+、JDK 17/21、**Android SDK Platform 37**、Build-Tools 36.0.0。

#### 启用真实 Google 登录（可选）

在 `SewageTrace/local.properties` 加入一行（该文件不进仓库）：

```properties
GOOGLE_WEB_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
```

同时需在 Google Cloud Console 为该 Web Client ID 登记 Android 应用（包名 `com.sewagetrace.app` + 签名 SHA-1）。
**不配置时** `Sign in with Google` 自动降级为本地演示账号选择框，其余功能不受影响。

第一次用 Android Studio 打开时会自动生成 `local.properties`（指向你本机 SDK），
所以本仓库**不包含**这个文件 —— 这是正确的，不要手动提交它。

---

## 目录结构

```
.
├─ SewageTrace/              Android 工程（Kotlin + Compose Material 3）
│  ├─ app/src/main/java/com/sewagetrace/app/
│  │  ├─ ai/                 识别引擎：本机规则引擎 / DeepSeek 云端 / 自动回退
│  │  ├─ data/               仓库、上报流程、工单状态机、设置、GPS 定位、Google 登录封装
│  │  ├─ data/db/            Room（SQLite）持久化
│  │  ├─ model/              数据类 + 污染等级 R0–R4
│  │  └─ ui/                 4 个 Tab + 详情页
│  ├─ app/src/main/assets/   机构、标准、评分规则、工单流程（JSON 配置）
│  └─ app/src/main/res/      英文（默认）+ 中文，各 651 条字符串
│
├─ gateway/                  DeepSeek 反代网关（Node.js，零依赖）
│  ├─ server.js              转发 + 限流 + 模型白名单 + 令牌管理
│  └─ test/                  12 项自测（含假上游，不消耗真实额度）
│
└─ screenshots/              52 张流程截图（v13_* 最新，v12_* 上一轮，r01-r30 旧版对照）
```

**详细开发文档见 [`SewageTrace/README.md`](SewageTrace/README.md)** ——
包含代码结构、识别引擎的四个硬约束、11 条踩坑记录、排错表。

---

## 功能

四个 Tab：

| Tab | 功能 |
|---|---|
| **识别污水** | 拍照（真实相机）/ 从相册选择 → 污染指数(0–100) + 等级 R0–R4 + 置信度 + 疑似类型 + 证据维度 → 填**场景描述**并选**五档人工等级** → 确认上报 |
| **地图** | MapLibre 矢量地图（3D 倾斜 / 全览 / 定位 / 2D-3D）、机构筛选（校内/政府/送检/污水厂/监测站）、**按污染等级筛选**、**长按新增标记 / 编辑 / 移动 / 删除**、从记录详情跳转聚焦、按距离排序、**预约线下送检** |
| **社区** | 同城/全国排行榜（7/30/全部）、我的工单进度、全平台工单动态、任务反馈（确认已治理 / 提出异议） |
| **我的** | 资料统计、上报记录、我的预约、设置（语言/引擎/密钥/精度/匿名/真实 GPS）、重置演示数据 |

### 场景：UM 校园 + 外部机构（两层受理）

课程要求 App 解决 UM 社区的真实问题，所以主场景放在校园，外部机构保留作升级通道：

| 上报位置 | 首个受理方 | 什么时候找外部机构 |
|---|---|---|
| **校内**（UM 校园围栏内，`data/Campus.kt`） | 最近的校内部门：JPPHB / UM Sustainability Centre / 宿舍管理处 | ① 人工或 AI 判为 **R4** → 建单即抄送；② 校内 300 m、72 h 内 ≥3 位不同用户印证 → 提级并移交。校内部门仍为主办方 |
| **校外** | 最近的外部政府机构（原有逻辑） | — |

- 演示场景各带示意坐标：Tasik Varsiti、宿舍排水渠、Sungai Pantai 在校内；Klang River 工业段、Sungai Kerayong 在校外。
- 演示数据里已有两条 72 h 内的 Tasik Varsiti 上报：用「绿藻与泡沫」场景再报一次，就能看到「3 人印证 → 提级 → 移交外部机构」的完整流程。
- 地图首次打开框住校园（粉色虚线为校园范围），「全览」再展开到校外机构；筛选里新增「校内」。
- 校内部门名称参照 UM 实际设置，**电话和坐标都是占位值**，录视频前建议用真实点位校正。

### 地图标记（MAP-03，方案 B：标记 = 我的上报点位）

| 操作 | 怎么做 | 规则 |
|---|---|---|
| 新增 | 长按地图 → 填名称、人工等级、描述 | 生成一条无照片的**草稿**（`engine = manual`），不建工单、不计入日限/查重/多人印证 |
| 编辑 | 点自己的点位 → 编辑 | 名称、人工等级、描述都可改；拍照记录只改人工等级，路由仍按 `max(人工, AI)` |
| 移动 | 点自己的点位 → 移动 → 拖地图对准准星 → 确认 | 只限**未进工单**的记录：进了工单的位置是证据 |
| 删除 | 点自己的点位 → 删除 → 确认 | 同上 |

别人的草稿不显示；自己的点位描边更粗，草稿半透明。业务规则在 `data/MarkerService.kt`。

### 持久化（Room）

五张表：`users` / `reports` / `tickets` / `ticket_logs` / `bookings`，结构与设计取舍写在 `data/db/AppDatabase.kt` 顶部注释。
机构是静态配置，不落库。原来几十处直接改列表的代码不用动：`DemoRepo` 的列表换成了 `PersistentList`，
任何写操作 250 ms 内合并成一次后台事务写入，退到后台时立即写。

> 日志文案存的是**资源名**而不是 `R.string` 整数 id：整数 id 每次编译都可能变，存 id 会让旧日志在升级后显示成别的句子。

**录视频前**：个人页 → 「重置演示数据」。种子里的时间（比如 72 小时内的 Tasik Varsiti 上报）是按重置时刻生成的。

单元测试：`./gradlew :app:testDebugUnitTest`（29 项：数据库映射往返、资源名跨版本、标记权限规则、校内外分流、证据渲染、预约改期、UM 师生认证、Google 登录校验、云端模式回退）。

### 账号：真实 Google 登录（Credential Manager）

登录与注册只面向 Universiti Malaya 师生。登录页提供三种方式：

1. **`Sign in with Google`** —— 已接入 **Android Credential Manager + Google ID**（`GoogleAuthHelper.kt`）：
   - 配置 `GOOGLE_WEB_CLIENT_ID` 后调起系统 Google 登录，拿到 ID Token 与邮箱；
   - 返回的邮箱同样经过 **UM 域校验**：只接受 `@siswa.um.edu.my`（学生）与 `@um.edu.my`（教职工），
     其他域直接拒绝并显示被拒邮箱；
   - 取消登录不报错；未配置 Client ID 时自动降级到**本地演示账号选择框**（并动态列出已注册的 UM 校邮箱）。
   - 登录前必须先勾选同意条款；登出时调用 `clearCredentialState` 清掉 Google 会话。
2. **UM 邮箱 + 密码** —— 已注册的校邮箱，本地校验 SHA-256 哈希（演示用途）。
3. **`Continue with demo account`** —— 免注册体验入口。

**注册**：必须填学校邮箱，学生 `学号@siswa.um.edu.my`、教职工 `账号@um.edu.my`，其他域名一律拒绝。

> 注意：`Sign in with Google` 拿到的 ID Token 当前只在本地做域校验，**没有发到后端验证**；
> 密码是本地 SHA-256（未加盐）——两者都属演示实现，见下方「演示版与正式版的差距」。真实 Google 登录依赖
> `GOOGLE_WEB_CLIENT_ID` 与 Google Cloud 配置，不配置时走演示选择框。

### 拍照

`Take a photo` 会运行时申请 `CAMERA` 权限并调起系统相机（`ACTION_IMAGE_CAPTURE` +
`FileProvider`）；拒绝授权时显示引导卡，可跳到应用设置重新开启。也可从相册选图，
图片会被复制进应用私有目录后再识别。抓拍文件小于 1 KB 视为失败，不会送去识别。

### 定位

设置里可选「Use device GPS location」：默认关闭（模拟器演示固定使用 UM 校园点位）；
开启并授予位置权限后，拍照上报与地图机构距离都使用设备真实 GPS，取不到定位时平滑回落到校园点位。

### 污染等级

| 等级 | 指数区间 | 是否自动上报 |
|---|---|---|
| R4 重度 | ≥ 70 | ✅ 附加高危流程 |
| R3 中度 | 50–69 | ✅ |
| R2 轻度 | 30–49 | ✅ |
| R1 轻微 | 15–29 | ❌ 仅存草稿 |
| R0 无明显污染 | < 15 | ❌ 仅存草稿 |

### 关键业务规则

- **置信度为「低」时阻断上报**，只存本地记录并提示补拍（防误报）
- **R0/R1 不自动上报**，只存草稿（防滥用）
- 同一用户 24 小时内、200 米内同一水体重复上报 → 拒绝
- 同一用户每日上限 5 次
- 工单 8 阶段，**进度百分比由服务端按阶段权重计算，客户端只读**
- 72 小时内 1 公里内 ≥3 位不同用户报同一水体 → 自动提级
- 进度 <25% 且闲置 >7 天 → 自动催办
- 排行榜只统计非草稿、有效等级 ≥R2、未被驳回、同水体 24 h 不重复的记录

---

## 识别引擎

三档模式，设置里切换：

| 模式 | 行为 |
|---|---|
| **自动**（默认） | 有凭据且联网 → 云端；否则回退本机，**并在结果页显示回退原因** |
| 仅本机 | 只跑规则引擎，抓包零请求 |
| 仅云端 | 只调云端，未配置/断网/失败时直接报错，**不静默回退** |

### 本机引擎（离线）

`OnDeviceClassifier.kt` 是**规则模型，不是训练模型**：

```
index = 25×颜色与浊度 + 20×漂浮物 + 15×泡沫油膜 + 20×水体与岸边状态 + 10×富营养化 + 10×画质
```

### 云端引擎

调用 DeepSeek `deepseek-flash` 的 OpenAI 兼容视觉接口。四个硬约束写在
[`SewageTrace/README.md`](SewageTrace/README.md) 第四节，改代码前务必读。

---

## 密钥安全：为什么需要网关

**不要把 `sk-` 密钥硬编码进 APK。** 反编译 APK 或 root 手机导出配置都能拿到。

本项目用的是反向代理模式：

```
App ──X-ST-Token: st:xxxx──▶ 你的网关 ──Authorization: Bearer sk-真key──▶ api.deepseek.com
```

APK 只持有网关签发的 `st:` 令牌，真密钥留在服务器。攻击者拿到令牌只能刷这个令牌的配额，
拿不到密钥，也换不了模型。

网关自带：模型白名单、字段白名单、每分钟+每天双限流、令牌吊销、令牌只存哈希。

```bash
cd gateway
cp .env.example .env      # 填 DEEPSEEK_API_KEY 和 ISSUE_SECRET
node server.js            # 零 npm 依赖
node test/forward.test.js # 12 项自测，不消耗真实额度
```

**本仓库不含任何真实密钥**，已做全树扫描确认。

---

## 演示版与正式版的差距

| 项目 | 本仓库 | 正式版需要 |
|---|---|---|
| 地图 | MapLibre + OpenFreeMap 真实矢量地图（2D/3D 切换、底部面板），离线时只剩列表 | 离线瓦片包；机构点位换成真实名录 |
| 机构数据 | 校内部门参照 UM 实际设置（电话/坐标为占位），外部机构为虚构名称 | 校方与政府公布的名录 |
| 后端 | 无，全本地 | 真实 API + 鉴权 |
| 上报 | 只写本地工单 | 对接政务系统 / 12345 |
| 政府处理 | 「模拟推进一阶段」按钮 | 真实状态流转 |
| 照片 | Canvas 合成 / 系统相机实拍 | CameraX + EXIF |
| 账号 | Google 登录走 Credential Manager + 本地域校验（未验证 ID Token）；密码本地 SHA-256 | 后端校验 ID Token + 学校 SSO + 加盐哈希 |
| 定位 | 可选真实 GPS（默认关闭） | 始终 GPS + 权限说明 |
| 识别校准 | 未做（`model-card.json` 标 `not-calibrated`） | 用实测报告建校准数据集 |
| 持久化 | Room（SQLite）本地数据库，杀进程后保留；个人页可「重置演示数据」 | 云端同步 |

---

## 许可

- 地图图例标注 `© OpenStreetMap contributors, ODbL`，换真实瓦片时**必须保留署名**。
- 机构名称、标准引用均为演示占位，不代表任何真实机构。
- 本项目仅用于学习与技术演示，不对识别结果的准确性作任何担保。
