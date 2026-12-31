# UM RainPath（马大雨行）· 开发交接说明

面向马来亚大学（UM）雨季校园出行的 Android 演示应用（包名 `com.umrainpath.app`）：实时/模拟天气 + 众包路况融合预测 10 条 UM 校园路段通行度（P0–P4）→ 2D/3D 地图避泥/遮雨路线推荐 → 拍照 AI 识别泥泞积水并上报校内排障 → 社区护航榜与个人自定义头像/常驻区/出行偏好。

完整的需求、架构、NFR 实测与 AI 评估见仓库根目录文档：

- [README.md](../README.md) — 项目总览与代码目录
- [docs/Requirements-Specification.md](../docs/Requirements-Specification.md) — 需求规格（5 模块 × 3 FR + 2 NFR）
- [docs/Functional-Requirements.md](../docs/Functional-Requirements.md) — 功能需求
- [docs/Design-Document.md](../docs/Design-Document.md) — 架构与设计文档（UI、配色、数据库、AI 架构）
- [docs/Implementation-and-Testing-Evidence.md](../docs/Implementation-and-Testing-Evidence.md) — 实现与测试证据
- [docs/Non-Functional-Testing.md](../docs/Non-Functional-Testing.md) — NFR 测试证据
- [docs/AI-Performance.md](../docs/AI-Performance.md) — AI 性能评估
- [docs/References.md](../docs/References.md) — 参考文献与引用指南
- [CHANGELOG.md](../CHANGELOG.md) — v2.0–v2.1 版本变更

---

## 一、环境与构建

| 项目 | 版本 / 说明 |
|---|---|
| Android Studio | Narwhal 及以上（需支持 **AGP 9.4.1**） |
| JDK | 17 或 21 |
| Android SDK | **Platform 37** + Build-Tools 36.0.0（`compileSdk = 37`、`targetSdk = 37`） |
| 模拟器 / 设备 | API 26 及以上，推荐 API 35/36 |

用 Android Studio 打开**本目录**（同时包含 `settings.gradle.kts` 和 `app/` 的那一层）。首次 Sync 会生成 `local.properties`、下载 Gradle 9.6.0 与依赖。

```bash
# Windows
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest

# macOS / Linux
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

产物：`app/build/outputs/apk/debug/app-debug.apk`。

可选：在 `local.properties` 中加入 `GOOGLE_WEB_CLIENT_ID=xxx.apps.googleusercontent.com` 以启用真实 Google 登录；未配置时自动降级为本地演示账号选择器。`local.properties`、`gateway/.env` 与任何真实 API 密钥都不得提交进仓库。

---

## 二、当前产品范围

| 主导航 Tab | 功能 |
|---|---|
| **路况预测 Forecast**（默认首页） | Open-Meteo 实时/短临天气自动同步（约每 1 分钟）+ 一键暴雨测试与 +1h/+3h 预测；MapLibre 2D/3D 真实 OSM 道路 P0–P4 彩色路段线；避泥/遮雨路线规划；避雨点、校巴站、维护单位；地图标记增删改查 |
| **路况上报 Report** | 相机实拍/相册导入或演示场景 → AI 识别泥泞/积水阻碍指数（P0–P4）与置信度 → 场景描述与人工等级确认 → 上报并联动路段预测 |
| **社区 Community** | 校园护航贡献榜（自定义头像/匿名）、我的清障工单进度、现场拍照复核与全校路况动态 |
| **我的 Me** | 自定义头像、昵称、常驻校片区、雨天出行偏好、强降雨提醒、中英双语/AI 引擎/定位与隐私设置、UM 雨天避险与应急联络指南 |

账号支持 Google 登录、已注册校邮箱（`学号@siswa.um.edu.my` / `账号@um.edu.my`）+ 密码，以及演示账号。

---

## 三、代码结构

```text
UM-RainPath/
├─ app/src/main/
│  ├─ java/com/umrainpath/app/
│  │  ├─ MainActivity.kt / UmRainPathApp.kt   应用入口
│  │  ├─ model/Models.kt                      数据模型、P0–P4 等级、天气/路网/路线/工单模型
│  │  ├─ ai/
│  │  │  ├─ OnDeviceClassifier.kt             本机规则引擎 rain-rule-2.0.0
│  │  │  ├─ CloudClassifier.kt                DeepSeek 云端视觉（端到端 ≤20 s 超时回退）
│  │  │  ├─ AutoClassifier.kt                 自动模式：云端优先，失败回退本机
│  │  │  ├─ EvalLogger.kt                     本地评估日志（私有目录，零上传）
│  │  │  ├─ CameraCapture.kt                  相机拍摄 + 相册导入
│  │  │  └─ DemoPhotoFactory.kt               演示场景合成图
│  │  ├─ data/
│  │  │  ├─ WeatherService.kt / OsmRoadService.kt / UmOsmWaypoints.kt
│  │  │  ├─ PassabilityEngine.kt              通行度预测 + 避泥/遮雨路线
│  │  │  ├─ DemoRepo.kt / ReportFlow.kt / TicketService.kt
│  │  │  ├─ AvatarStore.kt / Settings.kt / SecretStore.kt / StatsService.kt
│  │  │  └─ db/                               Room v3 数据库与映射
│  │  └─ ui/                                  AppViewModel、Nav、screens、components、theme
│  ├─ res/values/strings.xml                  英文文案
│  ├─ res/values-zh/strings.xml               中文文案（与英文 1:1，当前各 729 条）
│  └─ assets/                                 校园设施、P0–P4 评分规则、清障流程与模型说明 JSON
└─ (仓库根目录) gateway/                       Node.js 云端识别反代网关及自测
```

**架构一句话**：单 Activity + Jetpack Compose Material 3，`AppViewModel` 持有状态，`DemoRepo` 为单例仓库并自动落库 Room v3。

---

## 四、关键实现约束

- **AI 模式三档**：自动（默认，云端优先、失败回退本机并显示原因）、仅本机（零网络请求）、仅云端（失败报错不回退）。
- **云端调用**：`CloudClassifier` 连接、读响应头、读响应体共用同一墙钟，总预算 ≤20 s；图片压缩到长边 ≤1280 px 后再 base64；图片只能放在 `user` 消息的 `content` 数组里；`max_tokens` 给足（当前 2000），否则可能返回空内容。
- **密钥安全**：客户端不保存第三方 `sk-` 密钥，只保存网关签发的 `st:` 设备令牌（Keystore 加密存储）；反代网关代码在根目录 `gateway/`。
- **位置隐私**：定位精度 50 m / 500 m / 1 km 在写库前对坐标做网格吸附（`data/CoarseLocation.kt`）。
- **中英双语**：`values/strings.xml` 与 `values-zh/strings.xml` key 必须一一对应；用户可见文案统一走 string resource。
- **免责声明**：应用为校园雨季通行辅助演示，不构成官方气象预警、交通管制或法定结论；界面的免责说明不要删除。

---

## 五、常见排错

| 现象 | 原因 | 解决 |
|---|---|---|
| Sync 失败提示找不到 SDK 37 | 未安装 Platform 37 | SDK Manager 勾选 Android 37 与 Build-Tools 36.0.0 |
| `Unsupported class file major version` | JDK 太旧 | Gradle JDK 改为 17 或 21 |
| 依赖下载超时 | 网络 | 配置代理或镜像仓库 |
| 装了却闪退 | 签名冲突 | 先 `adb uninstall com.umrainpath.app` 再安装 |
| 云端识别失败 `empty_content` | `max_tokens` 太小 | 检查 `CloudClassifier` 的 `max_tokens` |
| 云端识别 401 | 令牌无效或已吊销 | 重新由网关签发设备令牌 |
| 中文不显示 | 系统语言 | 在应用设置中手动切换中文 |

---

## 六、许可与署名

- 地图底图需保留 `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors`（ODbL）署名。
- 校内单位联系方式与演示工单数据仅用于教学展示，不代表马来亚大学官方渠道。
- 本项目仅限 WIA2007 课程学习与技术演示使用。

> 项目演进：早期 v1.0–v1.2 曾以 SewageTrace 为主题，自 v2.0 起全面转型为 UM RainPath；该段历史仅归档于 [docs/SewageTrace-History.md](../docs/SewageTrace-History.md)。
