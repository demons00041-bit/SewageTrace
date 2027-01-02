# UM RainPath — 提交材料复查、团队贡献证据与剩余缺口

> 复查日期：2027-01-02 18:20（Asia/Singapore）；PR #15 合并后更新，含 1 月 2 日采访录像与视频提交进展
> 依据文件：课程 brief 文本 `_assignment_dump.txt`（WIA2007 Mobile Application Development Group Project, 20%）、`AI修改要求.md`、`仓库修改要求.md`
> 复查对象：本地仓库 `D:\Project for Everything\Mobile phone Application\UM RainPath\UM-RainPath` 与 GitHub 远程 `demons00041-bit/UM-RainPath`（`master` 已合并 PR #14 “English” `1da1e56` 与 PR #15 `integration/merge-pr14`（合并提交 `51fecfa`，2027-01-01T11:43:15Z），后者把本地成果按方案 A 合入英文主线）
> 说明：本地成果已通过 PR #15（分支 `integration/merge-pr14`）合入 `master`。合并时 `README.md` 采用 PR #14 英文版并补译本地 4 处更新（730 strings、JDK 17+ / Temurin 25、AI Usage Log and Submission Documents 段、资源树 730 条）；`docs/References.md` 保留本地新增 §2A [29]–[33] 与映射表更新，并合入 PR #14 的英文修订（Sin Chew Daily 条目、Tip 示例、删除中文 in-text 示例、英文版 9 人报告链接）。`local.properties`、`_qa_tmp/` 与 Word 锁文件未提交。

---

## 1. 六人角色 / 任务表与证据

### 1.1 证据来源与口径

- **最终 PPT / 录制脚本**：`presentation/build_deck.py`（2026-12-29 16:24，生成最终 PPT）与 `presentation/OPERATOR-RUNBOOK.md`（16:51）。Block 分工：JIANGJUN 开场 + 收尾（NFR、AI 评估、反思）；SUN CHENGYANG → FR5；CAO LONGYANG → FR1；CHEN XUANZHU → FR2；ZHANGHANBO → FR3；XU ZIMAO → FR4。
- **Git（本地全部引用）**：`git log --all --no-merges` 截至 PR #14 合并时共 55 个非合并提交（不含 PR #15 的文档提交 `c632175` 与合并提交 `92d7223`）；按作者统计如下（`上杉`/`上衫` 同一邮箱 `demons00041@gmail.com`，为 JIANGJUN）。
- **GitHub**：PR #1–#14（代码/文档贡献）与 PR #15（本次合并本地成果）；contributors 6 个账号。
- **Trello**：工作区内未找到任何 Trello 导出/看板文件，因此证据全部以 Git/GitHub 为准。

### 1.2 角色 / 任务表（最终 PPT 分工 + Git 实际记录并列）

| 成员（GitHub） | 最终 PPT 角色 / Block / 讲解模块 | PPT 页（runbook / deck） | Git 非合并提交 | 增/删行 | 日期范围 | 主要 PR / commit | 证据说明 |
|---|---|---|---|---|---:|---|---|---|
| **JIANGJUN**（`demons00041-bit`；git `上杉`/`上衫`，demons00041@gmail.com） | Project Manager / Lead Architect；Block 1（0:00–0:55）开场与设计可用性 + Block 7（8:10–12:00）NFR-1/2、AI 评估、反思、UM 采纳 | 1–3、15–20 | 16 | +15,644 / −1,454 | 2026-10-17 .. 2026-12-31 | PR #11（`a7098df`，合并 `64ee992`）：NFR-1/NFR-2 加固、首次 AI 评估、对齐 SDG 13.3；`677a435` 初始 SewageTrace 演示、`a7ec14a` 相机采集与 UM 登录、`a08bef2` 真实 Google Sign-In 接入、`320a366` AI/NFR 超时与 CSV 评估、`1c7440e` 重命名 UM-RainPath、`bc72892` 文档 | 队长；架构、反向代理网关、核心代码与文档主力 |
| **SUN CHENGYANG**（`Chengysng`，24217342@siswa-old.um.edu.my / 237670955+Chengysng@users.noreply.github.com） | Auth & Privacy Developer；Block 2（0:55–2:55）：FR5 同意门 → Google 登录 → FR5.2/5.3 设置 | 4–6 / 3–5 | 3 | +623 / −80 | 2026-12-27 .. 2026-12-28 | PR #9（`137dae1`，合并 `cc3c981`）：映射 15 条 FR 与模拟器测试结果；PR #10（`e1c06f7`，合并 `bf7adb1`）：AI Usage Log 工作簿（示例 + 空白 Team Log）；PR #12（`d5c91a6`，合并 `010e801`）：Tasik Varsiti 演示路线、校园排行榜、重复上报反馈修复 | Git 证据以需求/测试文档、AI 日志模板与缺陷修复为主；FR5 讲解按最终 PPT |
| **CAO LONGYANG**（`CaoLongyang`，24211639@siswa.um.edu.my） | Forecast & Routing Developer；Block 3（2:55–4:10）：FR1 天气、通行度、安全路线 | 7–8 / 6–7 | 5 | +2,966 / −421 | 2026-11-17 .. 2026-12-23 | PR #1（`8a745ce`）：场景描述与人工等级；PR #2：`dbf491a` MapLibre + OpenFreeMap、`6f5b924` 校内单位优先/外部机构两层受理、`01f8acf` Room 持久化 + 地图标记 CRUD；PR #3（`1d121ec`）版本 1.2-demo | 实际代码为地图/标记/派单/Room 与采集；FR1 讲解按最终 PPT |
| **CHEN XUANZHU**（`zhuzi314`，Xuanzhu Chen，25059058@siswa.um.edu.my） | AI & Reporting Developer；Block 4（4:10–5:35）：FR2 拍照评估、人工确认、上报（录制文件 `block4-chen-xuanzhu.mp4`） | 9–10 / 8–9 | GitHub 1 个提交（PR #14，已并入 `master`） | +512 / −513（10 文件） | 2027-01-01 | PR #14 “English”（`9d244ad`，合并 `1da1e56`）：README、CHANGELOG、UM-RainPath/README、gateway/README、docs 的 Implementation/References/Requirements/SewageTrace-History、SOURCES.md 英文翻译；新增英文版 9 人测试报告 docx | **真实贡献证据 = PR #14（英文文档与翻译）**；FR2 源码的提交作者是 JIANGJUN / XU ZIMAO，详见 §1.3 |
| **ZHANGHANBO**（`Kimi-zhang649`，25065958@siswa.um.edu.my） | Mapping & Dispatch Developer；Block 5（5:35–6:50）：FR3 地图、标记、派单/提级 | 11–12 / 10–11 | 9 | +13 / −13 | 2026-12-29 | PR #13（`a98ca09`、`60ff750` 等 “Clean up legacy sewage labels”；`367c505` “Rename legacy sewage resource use”；`1ff01b4` “Sync Chinese footer version”） | Git 证据较薄（旧标签清理与文案同步）；FR3 讲解按最终 PPT |
| **XU ZIMAO**（`Ailov993`，ailov993.outlook.com / 24216617@siswa.um.edu.my） | Community & Testing Lead；Block 6（6:50–8:10）：FR4 贡献榜、清障进度、复核/申诉 | 13–14 / 12–13 | 22 | +5,887 / −1,953 | 2026-12-23 .. 2026-12-27 | PR #4–#8：`1fd5d74` 品牌与 EN/ZH 文案迁移；`d4e1ffb` Open-Meteo 与通行度/路线引擎；`f0a51f0` 天气条/动态 P0–P4 路段/安全路线；`ce94ab2` OSM 真实校园道路；`1f4feb0` 1 分钟实时同步 + Heavy Rain 测试；`d3fa396` 头像/片区/偏好；`3ad00d6` AI 分类器适配泥泞/积水道路；`320a366` ≤20 s 云端超时、照片质量拦截、CSV 评估日志；`105e2ea` 工单/榜单/登录同意修复 | 实际代码主力（FR1 天气路线、AI 分类器、UI/UX、Google 登录集成等）；FR4 讲解按最终 PPT |

> 口径说明：`git shortlog -sne --all`（含合并提交）显示 `上杉` 16 + `上衫` 12（JIANGJUN 合计 28）、`XU ZIMAO` 24、`Kimi-zhang649` 9、`CAO LONGYANG` 5、`Chengysng` 3；上表只统计非合并提交，行数按 `--shortstat` 累加。GitHub contributors 页面计数（29/9/9/5/3/1）与本地 `git log` 口径不同（GitHub 按默认分支且部分邮箱未关联账号），两者都真实可查，报告中引用时注明口径即可。

### 1.3 CHEN XUANZHU 的贡献证据（已核实部分）

**已核实的真实记录**

- GitHub 账号 `zhuzi314` 的资料名为 **Xuanzhu Chen**；PR #14 “English” 的作者邮箱 `25059058@siswa.um.edu.my`，与团队花名册 CHEN XUANZHU 对应。
- PR #14：2027-01-01T03:36:43Z 创建，03:42:57Z 由 `demons00041-bit` 合并（合并提交 `1da1e56`）；唯一提交 `9d244ad` “Add files via upload”；**10 个文件，+512 / −513 行**：9 份 README/CHANGELOG/docs 的英文翻译 + 新增 `docs/test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx`（英文版 9 人测试报告，48,667 B）。
- 合并后仓库 contributors 从 5 个账号变为 **6 个账号**，`zhuzi314` 在列（1 contribution）。
- 最终 PPT / runbook 给他的分工是 **Block 4 · AI & Reporting Developer · FR2 拍照评估、人工确认、上报（Slides 9–10，deck 8–9）**，并负责录制 `block4-chen-xuanzhu.mp4`。

**Git 中 FR2 源码的实际作者（不能写成 CHEN XUANZHU）**

- `ai/CloudClassifier.kt`：`上杉`（`a7098df` 2026-12-28、`1c7440e` 2026-12-29）、`XU ZIMAO`（`3ad00d6`、`320a366`、`07b4d9e` 等）。
- `ui/screens/DetectScreen.kt`、`data/ReportFlow.kt`：`上杉`、`XU ZIMAO`、`Chengysng`、`CAO LONGYANG`、`Kimi-zhang649`（`git log --follow`）。
- `zhuzi314` 名下没有任何 app 代码提交。**因此「把 JIANGJUN 的 FR2 源码说成 CHEN XUANZHU 写的」与 git 记录直接矛盾，本文件没有这样写。**

**可用于团队贡献章节的合规写法（三选一或组合）**

1. **以 PR #14 为主要证据**：写他为 “AI & Reporting Developer（FR2 讲解）兼英文文档与本地化负责人”，贡献为英文 README/CHANGELOG/docs 翻译与英文版 9 人测试报告（PR #14，10 文件，+512/−513，2027-01-01 合并）。
2. **如实补充非代码贡献**：若他实际参与过 FR2 的走查、测试、规则讨论或视频录制，由团队提供可核对的记录（评审意见、测试记录、Trello 卡、录制文件 `block4-chen-xuanzhu.mp4` 等），按事实写入。
3. **让他现在做可验证的 FR2 贡献**：由他本人在 `zhuzi314` 账号下提交一个真实 PR（例如 FR2 相关的测试、文档或小改动），合并后即可在报告里引用该 commit/PR。

---

## 2. 再次核查：缺口与提交材料

### 2.1 最终报告 8 个部分对照（brief P116–P148）

| 报告章节（分值） | 已有的素材 | 缺口 / 待办 |
|---|---|---|
| **1. Introduction and Problem Context（10）** | `README.md` §1（SDG 13、Target 13.3、校园问题背景）；`docs/References.md` §1–2（SDG/UM 政策、新闻） | 尚未写成报告正文；引用新闻/UM 数据的出处与许可需逐条落实 |
| **2a. Findings from User Study（10）** | 9 人测试反馈（本地中文 docx + `raw/` CSV/JSON/脚本；GitHub 有中英两份 docx）；2 段采访录像已于 1 月 2 日收到（1:24、1:22；私有存放，见 `docs/research/stakeholder-interviews/RECORDINGS-LOG.md`） | 新 4 题问卷无归档回复；2 段录像尚未转写，参与者代码/角色/语言/日期与同意确认待补；画面显示为学生用平板试用 app，是否属于利益相关者（UM 单位）访谈待团队确认；UM 部门直接参与证据仍缺 |
| **2b. Functional Requirements（15）** | `docs/Requirements-Specification.md`：5 模块 × 3 = 15 条 FR，Module 2（FR2.1–2.3）为 AI 模块，每条有 13.3 贡献说明；`Functional-Requirements.md` 同源 | 规格齐全，需压缩进报告 |
| **2c. Non-functional Requirements（5）** | 恰好 2 条：NFR-1 性能与离线、NFR-2 隐私与明示同意，均有 UM 场景理由与实测结果（`Non-Functional-Testing.md`） | 规格齐全；报告中注明已验证范围 |
| **3. Architecture and Design（10）** | `docs/Design-Document.md`：设计目标、系统架构、页面/导航、配色交互、数据设计、AI 架构与数据流、安全隐私、NFR 映射、局限与未来工作 | §9 有过时表述（云端引擎“未在 v2.1 AI 运行中评估”、可访问性“未做正式审计”）与最新证据不一致，写报告前需更新 |
| **4. System Implementation（20）** | `docs/Implementation-and-Testing-Evidence.md` §2 协同环境/编码规范、§3 源码片段、§4 UI 截图 | 报告正文 AI usage statement 尚未写；AI Usage Log 仍为 DRAFT 未签字 |
| **5. Testing and Validation（10）** | 51 JVM 单测；5/5 instrumentation；NFR-1 10 次 19.5 s 截止；NFR-2 隐私抓包；本地 AI 5/36 = 13.9%；云端 Sage-S2.1-Flash 36 图两轮一致（严格 21/36 = 58.3%、精确 16/29 = 55.2%、±1 25/29 = 86.2%、MAE 0.586，延迟最大 25.2 s，2/36 > 20 s）；deepseek-v4.1-flash 2000 max_tokens 空内容；模拟器/真机实测；模拟器真实 Google 登录成功；`docs/AI-Performance.md` | 报告成稿未写；**FR4.3 正向 `<30` 自动清除分支仍未验证**；15 条 FR 是否每条都有对应功能测试结论需逐条核对 |
| **6. Impact, Limitations, and Future Work（5）** | Design §9、AI-Performance Limitations、README §7 演示边界 | 无面向报告的整合段落（UM 影响、伦理/隐私/数据局限、采用路径） |
| **7. Team Roles and Contributions（10）** | 本文件 §1 的角色/任务表（最终 PPT + Git 证据）；`zhuzi314` 的 PR #14 为真实贡献证据；AI log 草稿 Part 2 有角色表 | 仍需写成正式 “Team Roles and Contributions” 文档/章节；AI log 草稿 Part 2 的角色（XU=FR1、CAO=FR3、ZHANG=FR4）与最终 PPT（XU=FR4、CAO=FR1、ZHANG=FR3）不一致，需按最终 PPT 修正；ZHANGHANBO 的 Git 证据较薄（仅标签清理 +13/−13）；SUN 的 Git 证据以文档/修复为主 |
| **8. References and academic writing（5）** | `docs/References.md`：APA 7th，含 SDG/政策/UM、新闻、§2A 同行评议 [29]–[33]、技术文档、访谈引用格式、章节映射 | 报告正文未写，格式/文风未落实（References 新版已随 PR #15 推送） |

**结论**：报告 8 节中，需求规格、设计、实现/测试证据、参考文献素材齐全；**最大缺口是最终报告本身尚未成稿**，其次是新问卷/访谈数据、Impact/Limitations 整合段落、团队贡献正式文档（第 6 人证据现可用 PR #14，但需按 §1.3 如实书写）。

### 2.2 GitHub 仓库应含文件 vs 远程现状（`master`，PR #15 合并后）

| 应包含 | GitHub 远程 `master`（PR #15 合并后） | 状态 / 说明 |
|---|---|---|
| 源码、`README.md`、`CHANGELOG.md`、`gateway/`、`scripts/`、`screenshots/`、`UM-RainPath/` | 有。README/docs 为 PR #14 英文版；README 已补本地更新英文版（730 strings、JDK 17+ / Temurin 25、AI Usage Log and Submission Documents 段、资源树 730 条） | 齐全 |
| **AI Usage Log** | `docs/AI-Usage-Log.xlsx`（Team Log 19 条草稿，37,762 B）；`docs/AI-Usage-Log-Appendix-2b-DRAFT.docx`（110,742 B）/`.md`；README “AI Usage Log and Submission Documents” 段 | 已推送；**仍为 DRAFT，未签字** |
| **Appendix 2(b) AI Use Declaration Form** | 有（草稿 docx 内含声明与 6 人签字表） | 未签字、未定稿 |
| 团队角色与贡献证据 | `docs/Submission-Readiness-Review.md` §1（本文件）；contributors 6 个账号（含 `zhuzi314` 1） | 已推送；仍需转成正式 Team Roles and Contributions 章节，并修正 AI log 草稿 Part 2 角色表 |
| 用户调研数据 | `docs/test-evidence/user-testing/`：中英两份 9 人报告 docx + `README.md` + `raw/`（CSV/JSON/脚本）；新 4 题双语问卷 `docs/research/UM-RainPath-User-Questionnaire-Bilingual.docx`；`docs/research/stakeholder-interviews/` 模板 + `RECORDINGS-LOG.md`（2 段录像，1:24 / 1:22，私有存放于 `UM RainPath/interview-recordings/2027-01-02/`，不在 git） | 已推送；新问卷回复 0 条；采访录像已收到但未转写、参与者信息与同意确认待补 |
| 需求规格 | `Requirements-Specification.md`、`Functional-Requirements.md`（英文） | 齐全 |
| 设计文档 | `Design-Document.md`（本地新版 32,598 B） | 已推送；§9 有过时表述待改 |
| 实现与测试证据 | `Implementation-and-Testing-Evidence.md`、`Non-Functional-Testing.md`、`AI-Performance.md`（更新版）；`test-evidence/` 全部目录：ai-eval、performance、privacy、timing、user-testing、v21-supplemental + unit-tests、cloud-ai-eval-2027-01-01、androidtest-2027-01-01、emulator-google-signin-2027-01-01、gh-release-emulator-2026-12-31、in-app-cloud-e2e-2027-01-01、real-device-tdt-m40-2026-12-31、real-google-gms-install-2027-01-01、real-google-phone-2027-01-01 | 已推送 |
| 参考文献 | `References.md`（本地新版 17,528 B + PR #14 英文修订） | 已推送 |
| 提交清单 | `Submission-Manifest.md`、`Submission-Readiness-Review.md` | 已推送 |
| Release APK | `v2.1` 仍为旧 demo-fallback APK（65,017,663 B，`669560…22E7CB`）；`v2.0` 更旧 | Google-enabled 重建（65,017,735 B，`2125E80C…2A96C`）未上传 |

### 2.3 未完成清单（按优先级）

**P0 — 直接影响提交**

1. **Final Report 成稿（仍未有文档）**：8 节、≤2500 词、≤15 页（不含附录）、12pt Times New Roman、双倍行距；截止 2027-01-10 12:00。
2. ✅ **视频 — 已完成**：已上传 YouTube（<https://youtu.be/R43bvK75hgM>，2027-01-01 上传）；提交证据 PDF 已于 2027-01-02 00:16 生成（`WIA2007_Occ3_Video_Submission/WIA 2007 Occ3 Group DeepSleep，Project：UM RainPath.pdf`，322,445 B），用户确认已提交。
3. **AI Usage Log 定稿**：19 条为重构摘要 + `[confirm]`，须六位成员逐条确认工具、日期、原始 prompt、采用/修改方式、验证方式；Appendix 2(b) 签字；不得提交 DRAFT 或 Sample 示例。**当前 docx 正在 Word 中打开（存在 `~$` 锁文件），不要用脚本重新生成覆盖。**
4. ✅ **推送本地成果到 GitHub — 已完成**：PR #15（`integration/merge-pr14`）已合并到 `master`，包含 AI log、Appendix 2(b)、新问卷、stakeholder 模板、9 个新证据目录、更新后的 docs/README/References/Manifest 与本文件。
5. **Team Roles and Contributions 正式文档**：用 §1 的表 + PR/commit 证据成文；修正 AI log 草稿 Part 2 与最终 PPT 的角色不一致；CHEN XUANZHU 用 PR #14 作为真实证据（见 §1.3），不要声称 FR2 源码为他所写。

**P1 — 报告评分相关**

6. **采访录像与用户研究数据**：✅ 2 段录像已收到并私有归档（`UM RainPath/interview-recordings/2027-01-02/`，元数据与 SHA-256 见 `docs/research/stakeholder-interviews/RECORDINGS-LOG.md`）。待办：① 转写 + 确认参与者代码/角色/语言/日期/同意范围 → 填 `records/P##-*.md`；② 确认这两段是用户测试还是利益相关者（UM 单位）访谈——画面显示为学生用平板试用 app；③ 新 4 题问卷回收并归档到 `docs/test-evidence/user-testing/`。
7. **报告引用与旧表述**：更新 Design §9；把云端评测两轮一致与延迟、模拟器真实 Google 登录、in-app 云端端到端写入报告；决定是否用 Google-enabled APK 替换 Release 资产。
8. **剩余未验证项**（写入 Limitations）：FR4.3 正向 `<30` 自动清除分支未验证；TD Tech M40 因无 GMS 未完成真实 Google 登录（模拟器已成功）；问卷/访谈数据未归档。
9. **Peer Evaluation**：每位组员各自提交，等讲师发布表格。

---

## 3. 附：本次复查使用的命令与数据来源

- 远程状态：`gh api repos/demons00041-bit/UM-RainPath`、`/branches`、`/contributors`、`/pulls?state=all`、`/compare/bc72892...9d244ad`、`/git/trees/master?recursive=1`
- 本地状态：`git status --porcelain`、`git diff --stat`、`git log --all --no-merges --format=... --shortstat`、`git shortlog -sne --all`、`git log --follow -- <FR2 files>`
- 角色来源：`presentation/build_deck.py`（第 4–9、178–189、257–433 行）、`presentation/OPERATOR-RUNBOOK.md`（第 12–20 行）
- 要求来源：`_assignment_dump.txt`（第 56–151 行）、`AI修改要求.md`、`仓库修改要求.md`
- 合并执行：`git fetch origin`（OpenSSL TLS backend）→ 分支 `integration/merge-pr14` → 本地成果提交 `c632175` → 合并 `origin/master` 并解决冲突提交 `92d7223` → PR #15 合并入 `master`
- 采访录像元数据：ffmpeg 探测（2 段：00:01:24.30 / 00:01:22.20，720×1280 HEVC + AAC），SHA-256 与私有存放路径见 `docs/research/stakeholder-interviews/RECORDINGS-LOG.md`；视频提交证据见 `WIA2007_Occ3_Video_Submission/`（工作区，不在仓库）
