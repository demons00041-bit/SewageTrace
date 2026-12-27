# UM RainPath（马大雨行）· 开发交接说明

面向马来亚大学（UM）雨季校园出行的 Android 演示应用（包名保留 `com.sewagetrace.app` 以兼容已配置的 Google OAuth）：实时/模拟天气 + 众包路况融合预测 10 条 UM 校园路段通行度（P0–P4） → 2D/3D 地图避泥/遮雨路线推荐 → 拍照 AI 识别泥泞积水并上报校内排障 → 社区护航榜与个人自定义头像/常驻区/出行偏好。

这份文档写给**要接手改代码的人**。目标是让你在 Android Studio 里打开就能跑、改得动、知道哪里是坑。

---

## 一、五分钟跑起来

### 1. 环境要求

| 项目 | 版本 | 说明 |
|---|---|---|
| Android Studio | Narwhal 及以上 | 需支持 **AGP 9.4.1** |
| JDK | 17 或 21 | Studio 自带的 JBR 25 也能跑 |
| Android SDK | **Platform 37** + Build-Tools 36.0.0 | 必须装这两项 |
| 模拟器 | API 26 及以上 | 推荐 API 35/36，用 Google APIs 镜像 |

> **SDK 37 是关键**。`compileSdk = 37`、`targetSdk = 37`，装不上 SDK 37 会在 Sync 阶段直接失败。
> 路径：`Settings → Languages & Frameworks → Android SDK → SDK Platforms` 勾选 *Android 37*，
> `SDK Tools` 勾选 *Android SDK Build-Tools 36.0.0*。

### 2. 打开工程

```
File → Open → 选择 SewageTrace 文件夹（注意不是废水目录的上一级）
```

选错了会看到「不是 Gradle 项目」的提示。正确的目录里应该同时有 `settings.gradle.kts` 和 `app/`。

首次打开 Studio 会自动做三件事：

1. 生成 `local.properties`（你本机 SDK 的绝对路径）
2. 用 wrapper 下载 Gradle 9.6.0（约 130 MB，视网络）
3. 拉取依赖（Compose BOM 2026.09.00 等，约 300 MB）

**如果卡在 Sync**，先看是不是网络问题，见文末排错表。

### 3. 跑起来

直接点绿色 ▶ Run 即可。默认配置就是 `app` 模块、`debug` 变体。

命令行等价操作：

```bash
# Windows
gradlew.bat :app:assembleDebug

# macOS / Linux
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（约 61 MB）

---

## 二、这个 App 到底是什么

### 四个 Tab

| Tab | 做什么 |
|---|---|
| **路况预测** Forecast（默认首页） | Open-Meteo 每 1 分钟实时天气自动同步 + 一键「⛈ 暴雨测试」与 +1h/+3h 预测 + MapLibre 2D/3D 真实 OSM 弯曲道路 P0–P4 彩色线 + 避泥/遮雨路线规划 + 避雨点/校巴站/维护单位 + 标记增删改查 |
| **路况上报** Report | 拍照（真实相机/相册）或 UM 演示场景 → AI 识别泥泞/积水阻碍指数 + P0–P4 等级 + 人工确认 → 确认上报并实时联动路段预测 |
| **社区** Community | UM 校园护航贡献榜（显示自定义头像）+ 我的清障工单进度 + 现场拍照复核 + 全校路况动态 |
| **我的** Me | 自定义头像（相册/拍照/6 款校园预设/重置）、昵称、常驻校片区、雨天出行偏好、强降雨提醒、双语/AI 引擎/定位设置与 UM 雨天避险指南 |

### 账号：面向马大师生

- 支持 `Sign in with Google`（Android Credential Manager + Google ID；在 `local.properties` 加入 `GOOGLE_WEB_CLIENT_ID=xxx.apps.googleusercontent.com` 后启用真实 Google 登录，未配置时自动降级本地演示选择器）与已注册校邮箱 + 密码登录
- 注册接受学生 `学号@siswa.um.edu.my` 与教职工 `账号@um.edu.my`，其他域名被拒绝
- `Continue with demo account` 免注册进入演示账号

### 拍照

`Take a photo` 运行时申请 `CAMERA`，用 `ACTION_IMAGE_CAPTURE` + `FileProvider`
调起系统相机；拒绝授权时显示引导卡，可跳应用设置重开。也可从相册选图（复制进
应用私有目录）。抓拍文件小于 1 KB 视为失败，不送去识别。

### 道路通行阻碍等级 P0–P4

满分 100（内部枚举标识仍兼容 `R0..R4` 避免存储破坏，对外代号统一为 `P0..P4`）：

| 等级 | 区间 | 含义 | 是否自动上报 |
|---|---|---|---|
| P4 严重受阻 | ≥ 70 | 深积水、重度泥泞或倒树阻断（不便通行） | ✅ 自动联动外部市政协办 |
| P3 积水难行 | 50–69 | 明显积水、红泥滑坡或堵沟（建议绕行遮雨连廊） | ✅ |
| P2 泥泞谨慎 | 30–49 | 局部浅水洼或湿滑泥泞（谨慎通行） | ✅ |
| P1 轻度湿滑 | 15–29 | 路面潮湿，基本方便通行 | ❌ 仅存本地记录 |
| P0 干燥畅通 | < 15 | 干爽畅通或全程遮雨连廊（方便通行） | ❌ 仅存本地记录 |

### 治理进度怎么算

工单分 8 个阶段，每阶段有权重，进度百分比 = 已完成阶段权重之和：

```
已上报 → 真实性校验 → 已分派 → 现场核查 → 排期处理 → 清淤排涝 → 通行复核 → 恢复畅通
```

**进度由服务端计算，客户端只读**。正式版绝对不能允许客户端提交进度值，
否则排名和督办数据全部失去可信度。Demo 里用 `TicketService.kt` 模拟了这个规则。

---

## 三、代码结构

```
SewageTrace/
├─ app/src/main/
│  ├─ java/com/sewagetrace/app/
│  │  ├─ SewageTraceApp.kt          Application 入口，初始化仓库与设置
│  │  ├─ MainActivity.kt            单 Activity，Compose 根
│  │  │
│  │  ├─ model/Models.kt            全部数据类 + P0–P4 枚举 + 天气/路网/路线模型 + 工单阶段枚举
│  │  │
│  │  ├─ ai/                        识别引擎（这是最值得读的部分）
│  │  │  ├─ OnDeviceClassifier.kt   本机规则引擎（rain-rule-2.0.0，含模糊/过暗/过曝质量阻断）
│  │  │  ├─ CloudClassifier.kt      DeepSeek 云端视觉识别（总超时 ≤20s 自动回退）
│  │  │  ├─ AutoClassifier.kt       自动模式：云端优先，失败回退本机并记评估日志
│  │  │  ├─ EvalLogger.kt           本地评估 CSV 日志器（files/eval/ai_eval_log.csv，零上传）
│  │  │  ├─ CameraCapture.kt        系统相机拍照 + 相册导入（FileProvider，双端 ≤1KB 校验）
│  │  │  └─ DemoPhotoFactory.kt     Canvas 合成演示照片（演示场景用）
│  │  │
│  │  ├─ data/
│  │  │  ├─ WeatherService.kt       Open-Meteo 每 1 分钟实时/短临降水客户端 + 暴雨演示情景
│  │  │  ├─ OsmRoadService.kt       OpenStreetMap 实时步行路网路由客户端（routing.openstreetmap.de）
│  │  │  ├─ UmOsmWaypoints.kt       10 条 UM 校园路段同源 OSM 真实弯曲折线（首帧与离线兜底）
│  │  │  ├─ PassabilityEngine.kt    10 条 UM 校园路段三源融合通行度预测 + Dijkstra 避泥/遮雨路线推荐
│  │  │  ├─ AvatarStore.kt          自定义用户头像居中裁切存储（256×256 JPEG）+ 6 款校园主题预设
│  │  │  ├─ DemoRepo.kt             全局仓库（列表自动落库到 Room v3，见 data/db/）
│  │  │  ├─ ReportFlow.kt           上报流程：置信度拦截、去重、日限
│  │  │  ├─ TicketService.kt        工单状态机、进度计算、提级规则、排行榜计分
│  │  │  ├─ Settings.kt             设置读写（语言/引擎/密钥/精度/强降雨提醒）
│  │  │  ├─ SecretStore.kt          密钥加密存储
│  │  │  └─ StatsService.kt         统计聚合
│  │  │
│  │  └─ ui/
│  │     ├─ AppViewModel.kt         唯一的 ViewModel，所有状态都在这里
│  │     ├─ Nav.kt                  导航（密封类 Screen）
│  │     ├─ screens/                9 个界面文件
│  │     └─ components/Common.kt    共用组件（卡片、进度条、小徽章）
│  │
│  ├─ res/
│  │  ├─ values/strings.xml         英文（默认）
│  │  ├─ values-zh/strings.xml      中文
│  │  └─ ...
│  └─ assets/
│     ├─ agencies.json              UM 校园避雨点、校巴站与维护单位（对齐 OSM 坐标）
│     ├─ standards.json             历史参考文档（已由界面层 UM 雨天避险指南替代）
│     ├─ severity-rubric.json       P0–P4 道路通行阻碍评分规则
│     ├─ workflow.json              清障工单 8 阶段定义与权重
│     └─ model-card.json            rain-rule-2.0.0 路况规则引擎说明
└─ gateway/                         （在上一层）云端识别反代网关
```

**架构一句话**：单 Activity + Compose，`AppViewModel` 持有全部状态，`DemoRepo` 是单例仓库，
界面通过 ViewModel 的方法改状态。没有 Fragment、没有 Navigation Component、没有 DI 框架。

---

## 四、识别引擎（改这里前必读）

三档模式，设置里切换：

| 模式 | 行为 |
|---|---|
| **自动**（默认） | 有密钥且联网 → 云端；否则回退本机，**并在结果页显示原因** |
| 仅本机 | 只跑规则引擎，抓包零请求 |
| 仅云端 | 只调云端，失败报错不回退 |

### 本机引擎

`OnDeviceClassifier.kt` 是**规则模型，不是训练模型**。它把图片降采样后按维度打分：

```
index = 25×颜色与浊度 + 20×漂浮物 + 15×泡沫油膜 + 20×水体与岸边状态 + 10×富营养化 + 10×画质
```

（`OnDeviceClassifier.kt:149-151`，每项归一化到 0–1，最后 clamp 到 0–100）

**这个数字与任何国家标准限值无关**，它只是「画面视觉异常程度」。
改它的时候不要往「合规判定」方向解释。

### 云端引擎

`CloudClassifier.kt` 调用 DeepSeek 的 OpenAI 兼容接口。

**四个硬约束**，改代码时不要碰：

1. 图片**只能放在 `user` 消息**的 `content` 数组里。放进 `system` 或 `assistant` 会直接 400。
2. `max_tokens` 必须给足（当前 2000）。给 700 会被视觉模型的推理 token 占满，
   返回空 `content`，表现为 `云端识别失败（empty_content）`。
3. 图片先压到长边 1280 再 base64。官方会把图缩到约 1300×1300，传原图只浪费时间。
4. 单图 base64 不得超过 32 MiB，整个请求体不得超过 48 MiB。

### 密钥怎么存

**不要把密钥硬编码进 APK。** 反编译 APK 或 root 手机导出 SharedPreferences 都能拿到。

当前实现走的是**网关模式**：

```
App  ──X-ST-Token: st:xxxx──▶  你的网关  ──Authorization: Bearer sk-真key──▶  api.deepseek.com
```

APK 里只有 `st:` 令牌，真密钥在服务器上。网关代码在上一层的 `gateway/` 目录，
自带限流、模型白名单和令牌吊销，跑 `node test/forward.test.js` 有 12 项自测。

**示例代码里没有任何真实密钥**。你在设置页填的密钥只存在你本机。

---

## 五、中英文

两套资源，**key 必须一一对应（各 729 条，实测无缺失无重复）**：

```
res/values/strings.xml      English（默认）
res/values-zh/strings.xml   中文
```

切换用 `AppCompatDelegate.setApplicationLocales()`，**实时生效不用重启**。

所以 `MainActivity` 必须继承 `AppCompatActivity` 而不是 `ComponentActivity`，
主题也必须是 `Theme.AppCompat.*` 系列 —— 否则会崩在 `createSubDecor`。

### 加新文案的流程

1. 在 `values/strings.xml` 加 `<string name="xxx">English text</string>`
2. 在 `values-zh/strings.xml` 加同名的 `<string name="xxx">中文</string>`
3. 代码里用 `stringResource(R.string.xxx)`

**注意 XML 转义**：文案里的 `<` 要写成 `&lt;`，`&` 要写成 `&amp;`，否则编译报
「名称不能以某字符开头」这种完全不提正确位置的错误。

**带参数的文案**：`<string name="rank_row">%1$s %2$d</string>`，
调用时 `stringResource(R.string.rank_row, name, count)`。如果写了 `%1$s` 却调用时不传参，
界面上会原样显示 `%1$s` —— 这个 bug 出现过一次。

---

## 六、Demo 的边界（别把它当正式产品）

| 项目 | Demo 现状 | 正式版应该 |
|---|---|---|
| 地图 | MapLibre + OpenFreeMap 真实矢量地图（2D/3D 切换、底部面板），离线时只剩列表 | 离线瓦片包；机构点位换成真实名录 |
| 机构数据 | `assets/agencies.json` 虚构名称 | 政府公布的机构名录 |
| 后端 | 无，全部本地 | 需要真实 API + 鉴权 |
| 上报 | 只写本地工单 | 对接政务系统 / 12345 |
| 政府处理 | 「模拟推进一阶段」按钮 | 真实状态流转 |
| 照片 | 系统相机实拍 / 相册导入 | CameraX + EXIF |
| 账号 | Google 账号选择框 + 校邮箱格式校验 | 真实 Google OAuth + 学校 SSO 验证 |
| 识别校准 | 未做 | 用实测报告做校准数据集 |
| 数据持久化 | Room 本地数据库，重装即清空 | 云端同步 |

**法律定位**：这是线索收集与可视化工具，不是法定检测机构，也不是官方举报渠道。
真实场景下应引导用户走 12345 / 12369，处理结论以主管部门为准。
UI 里的免责声明不要删。

---

## 七、踩过的坑（省你几个小时）

1. **`MainActivity` 在 `ui` 包下**，manifest 必须写 `.ui.MainActivity`。
   写成 `.MainActivity` 会得到 `ClassNotFoundException`，而且报错信息只说找不到类，
   不会告诉你是包名错了。

2. **用 `AppCompatActivity` 就必须用 `Theme.AppCompat.*` 主题**。
   否则崩溃日志是：
   ```
   IllegalStateException: You need to use a Theme.AppCompat theme (or descendant) with this activity
   ```

3. **Compose 的 `by` 委托要显式导入**：
   ```kotlin
   import androidx.compose.runtime.getValue
   import androidx.compose.runtime.setValue
   ```
   缺了会报 `Type 'State<Float>' has no method 'getValue'`，看起来像版本问题，其实是没导入。

4. **Kotlin 大括号不配对会产生大量误导性错误**。
   会看到「局部函数不能用 private」「Unresolved reference」等一堆错误，
   真正的错误只有一行 `Syntax error: Expecting '}'`。**先找这一行**。

5. **`enableEdgeToEdge()` 之后每个屏幕要自己处理 inset**。
   当前实现放在 `HomeShell` 里，用
   `windowInsetsPadding(WindowInsets.safeDrawing.only(Top + Horizontal))`。
   **不要**放到全局 `AppRoot`，否则登录页的深色渐变会被裁出黑边。

6. **别给文本加 `maxLines` 又不给宽度预算**。中文会被硬截断成半句。
   英文长标题的问题更严重，会和右侧元素重叠。

7. **Row 里并排的两个 `Text` 必须都带 `weight`**，只给一个会挤掉另一个。

8. **属性 setter 和同名函数冲突**：
   ```kotlin
   var autoReport by mutableStateOf(false)   // 已生成 setAutoReport(Z)V
   fun setAutoReport(v: Boolean) { ... }     // ✗ Platform declaration clash
   fun updateAutoReport(v: Boolean) { ... }  // ✓ 改名
   ```

9. **不要按行号批量改源码**。用脚本按索引替换会损坏文件
   （出现过字母被吞、标识符被替换的情况）。要改就整文件重写，
   或者做严格有序的字面量替换。

10. **AGP 9.4.1 内置 Kotlin 支持**。`app/build.gradle.kts` 里只有
    `com.android.application` 和 `org.jetbrains.kotlin.plugin.compose` 两个插件，
    **不要**再加 `kotlin-android`，加了会冲突。

11. **`compileSdk 37` 对应的构建工具是 36.0.0**。装错版本会在
    `checkDebugAarMetadata` 阶段报一堆 `requires JDK` / `requires compileSdk` 错误。

---

## 八、排错表

| 现象 | 原因 | 解决 |
|---|---|---|
| Sync 失败提示找不到 SDK 37 | 没装 Platform 37 | SDK Manager 勾选 Android 37 |
| `Unsupported class file major version` | JDK 太旧 | `File → Settings → Build → Gradle → Gradle JDK` 改成 17 或 21 |
| 依赖下载超时 | 网络 | 挂代理，或在 `settings.gradle.kts` 的 repositories 前面加国内镜像 |
| 模拟器启动黑屏 | 显示驱动 | 改用 *Software - SwiftShader* 渲染 |
| 装了却闪退 | 签名冲突 | 先 `adb uninstall com.sewagetrace.app` 再装 |
| 中文不显示 | 系统语言 | 设置 → 语言 手动切中文 |
| 云端识别失败 `empty_content` | `max_tokens` 给小了 | 见第四节第 2 条 |
| 云端识别 401 | 令牌无效或已吊销 | 重新在网关 `/v1/admin/issue` 签发 |

---

## 九、想改什么，看哪里

| 需求 | 改这个文件 |
|---|---|
| 调整污染等级阈值 | `model/Models.kt`（R0–R4 区间）+ `assets/severity-rubric.json` |
| 调本机识别权重 | `ai/OnDeviceClassifier.kt` 里的维度系数 |
| 换云端模型或提示词 | `ai/CloudClassifier.kt` 的 `MODEL` 常量和 prompt |
| 改工单阶段或权重 | `assets/workflow.json` |
| 加上报去重规则 | `data/ReportFlow.kt` |
| 加排行榜算法 | `data/TicketService.kt` 的计分函数 |
| 改机构列表 | `assets/agencies.json` |
| 加新界面 | `ui/screens/` 新建文件 + `ui/Nav.kt` 加 `Screen` 子类 |
| 加新文案 | 两个 `strings.xml` 同时加 |

---

## 十、许可与署名

- 地图图例标注 `© OpenStreetMap contributors, ODbL`，正式版换真实瓦片时**必须保留署名**。
- 机构名称、标准引用均为演示占位，不代表任何真实机构。
- 本项目仅用于学习与技术演示。

---

有任何对不上的地方，先看第七节，多数坑都在那里。
