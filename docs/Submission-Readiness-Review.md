# UM RainPath — 提交材料复查、PR #14 合并方案与团队贡献证据

> 复查日期：2027-01-01 19:30（Asia/Singapore）
> 依据文件：课程 brief 文本 `_assignment_dump.txt`（WIA2007 Mobile Application Development Group Project, 20%）、`AI修改要求.md`、`仓库修改要求.md`
> 复查对象：本地仓库 `D:\Project for Everything\Mobile phone Application\UM RainPath\UM-RainPath`（HEAD `bc72892` + 未提交改动）与 GitHub 远程 `demons00041-bit/UM-RainPath`（`master` = `1da1e56`，已合并 PR #14 “English”）
> 说明：本文件只记录事实与方案，未执行 git commit / push / merge。

---

## 1. 本地成果 vs 远程 PR #14：差异与冲突合并方案

### 1.1 远程 PR #14 改了什么

- 作者：`zhuzi314`（GitHub 资料名 **Xuanzhu Chen**，提交邮箱 `25059058@siswa.um.edu.my`）
- 提交：`9d244ad` “Add files via upload”，2027-01-01T03:36:43Z 建 PR，03:42:57Z 由 `demons00041-bit` 合并为 `1da1e56`（父提交 `bc72892` + `9d244ad`）
- 规模：**10 个文件，+512 / −513 行**，全部是英文翻译/英文文档，另加一份英文版 9 人测试报告 docx：

| 文件 | 增/删 | 内容 |
|---|---|---|
| `README.md` | +145 / −145 | 中文 README 逐行译为英文 |
| `CHANGELOG.md` | +68 / −68 | 译为英文 |
| `UM-RainPath/README.md` | +66 / −66 | 译为英文 |
| `gateway/README.md` | +66 / −66 | 译为英文 |
| `docs/Implementation-and-Testing-Evidence.md` | +7 / −7 | 译为英文 |
| `docs/References.md` | +4 / −5 | 译为英文 |
| `docs/Requirements-Specification.md` | +1 / −1 | 译为英文 |
| `docs/SewageTrace-History.md` | +152 / −152 | 译为英文 |
| `docs/test-evidence/v21-supplemental/ai-um/SOURCES.md` | +3 / −3 | 译为英文 |
| `docs/test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx` | 新增 | 英文版 9 人测试报告（与本地中文 `UM-RainPath-9人测试反馈.docx` 并存） |

合并后 GitHub contributors 变为 **6 个账号**：`demons00041-bit` 29、`Kimi-zhang649` 9、`Ailov993` 9、`CaoLongyang` 5、`Chengysng` 3、`zhuzi314` 1。

### 1.2 本地未提交改动（23 项：7 个已修改 + 16 个未跟踪）

已修改（`git diff --stat`）：

| 文件 | 本地改动 | 语言 |
|---|---|---|
| `README.md` | +13 / −2：730 strings、JDK 17+（Temurin 25 验证）、新增「AI 使用记录与提交清单」段、目录基线 | 中文 |
| `docs/AI-Performance.md` | +51：云端 API 评测两轮结果、复测延迟、in-app 端到端等 | 英文 |
| `docs/AI-Usage-Log.xlsx` | 26,380 → 37,762 B：Team Log 填 19 条（J-01..04、S-01..03、X-01..03、C-01..03、CAO-01..03、Z-01..03） | 英文 |
| `docs/Design-Document.md` | +8：纯文字流程 / ER / 云端 / 端到端描述 | 英文 |
| `docs/References.md` | +38：新增 §2A 同行评议论文 [29]–[33] 及引用位置建议 | 英文 |
| `docs/research/UM-RainPath-User-Questionnaire-Bilingual.docx` | 55,482 → 37,561 B：改为用前/试用/用后 4 题双语问卷 | 中英双语 |
| `docs/test-evidence/README.md` | +42：新证据目录索引 | 英文 |

未跟踪（仅本地）：

- `docs/AI-Usage-Log-Appendix-2b-DRAFT.docx`（现 110,742 B，19:03 被 Word/WPS 保存过，71 段、25 表，内容校验仍含新问卷措辞、无旧 “10-question questionnaire” 措辞）与 `docs/AI-Usage-Log-Appendix-2b-DRAFT.md`
- `docs/Submission-Manifest.md`（37,162 B）
- `docs/research/stakeholder-interviews/`（README、CONSENT-INFORMATION、INTERVIEW-GUIDE、TEMPLATE-INTERVIEW-RECORD）
- `docs/test-evidence/` 下 9 个新目录：`unit-tests`、`cloud-ai-eval-2027-01-01`、`androidtest-2027-01-01`、`emulator-google-signin-2027-01-01`、`gh-release-emulator-2026-12-31`、`in-app-cloud-e2e-2027-01-01`、`real-device-tdt-m40-2026-12-31`、`real-google-gms-install-2027-01-01`、`real-google-phone-2027-01-01`
- `docs/test-evidence/user-testing/README.md` 与 `docs/test-evidence/user-testing/raw/`（9 人反馈 CSV/JSON/脚本）
- `docs/research/~$-RainPath-User-Questionnaire-Bilingual.docx`（Word 锁文件，问卷正在被打开；**不要提交**）

### 1.3 冲突预判

| 文件 | 本地 | 远程 PR #14 | 结果 |
|---|---|---|---|
| `README.md` | 改（中文 + AI 段） | 改（英文翻译） | **冲突**：中文 vs 英文，需选语言并移植本地 4 处更新 |
| `docs/References.md` | 改（+§2A [29]–[33]） | 改（英文翻译） | **冲突**：取英文翻译 + 追加 §2A |
| `docs/Implementation-and-Testing-Evidence.md` | 未改 | 改（英文） | 自动合并，取远程英文 |
| `docs/Requirements-Specification.md` | 未改 | 改（英文） | 自动合并，取远程英文 |
| `CHANGELOG.md`、`UM-RainPath/README.md`、`gateway/README.md`、`docs/SewageTrace-History.md`、`SOURCES.md` | 未改 | 改（英文） | 自动合并，取远程英文 |
| 英文版 9 人报告 docx | 无 | 新增 | 自动带入，保留 |
| `docs/AI-Performance.md`、`docs/Design-Document.md`、`docs/test-evidence/README.md`、`docs/AI-Usage-Log.xlsx`、问卷 docx | 改 | 未改 | 保留本地 |
| 全部未跟踪文件 | 新增 | 无 | 保留本地 |

另：本地 `origin/master` 引用尚未 fetch，仍指向 `bc72892`；本地分支 `master` 没有领先/落后计数显示，实际远程已多 1 个合并提交。

### 1.4 中/英文取舍：推荐方案 A（英文为仓库主语言）

**推荐理由**：课程 brief、视频、final report 均为英文；PR #14 已把旧版 README/docs 全部翻成英文；本地新增的 docs（AI-Performance、Design、References、test-evidence README、AI log 草稿、Submission-Manifest、stakeholder 模板）本身已是英文或中英双语；只有 `README.md` 正文和 AI log 草稿 Part 2 标题是中文。若保留中文 README 而丢弃英文翻译，仓库会变成中英混杂，与英文报告不一致。

**方案 A 操作步骤（英文为主）**

1. 备份：把当前工作区改动备份到 `_qa_tmp/backup/pre-merge-<时间>/`（或 `git stash push -u`，但未跟踪目录较多，建议先整目录复制）。
2. `git fetch origin`；从远程新建集成分支：`git switch -c integration/merge-pr14 origin/master`（`1da1e56`，英文版为基底）。
3. 移植本地改动：
   - `README.md`：保留远程英文 README；把本地 4 处更新译成英文补上：729→730 strings、JDK 17+（Temurin 25 验证）、新增 “AI Usage Log and submission documents” 段（链接 AI-Usage-Log-Appendix-2b-DRAFT.md/.docx、AI-Usage-Log.xlsx、Submission-Manifest.md、unit-tests README、stakeholder-interviews README）。如想保留中文版，另存 `README.zh-CN.md` 并在英文 README 顶部加语言链接。
   - `docs/References.md`：取远程英文版，追加本地 §2A（[29]–[33]，内容本身已是英文）和头部 Crossref 核验说明，核对编号连续。
   - `docs/Implementation-and-Testing-Evidence.md`、`docs/Requirements-Specification.md`：直接取远程英文版（本地未改）。
   - `docs/AI-Performance.md`、`docs/Design-Document.md`、`docs/test-evidence/README.md`：本地英文改动直接保留。
   - `docs/research/UM-RainPath-User-Questionnaire-Bilingual.docx`：用本地新 4 题双语版覆盖远程旧版；保留远程新增的英文版 9 人报告 docx。
   - 复制全部未跟踪交付物（AI log docx/md、Submission-Manifest.md、stakeholder-interviews/、9 个证据目录、user-testing README + raw/）。
4. **不要提交**：`local.properties`（已 git-ignore）、`_qa_tmp/`、`docs/research/~$-RainPath-User-Questionnaire-Bilingual.docx`（先关闭 Word 再删锁文件）、任何 API key / keystore / `_qa_tmp/cloud/` 凭据文件。
5. 在集成分支提交（一次或分主题多次提交均可），推送并开 PR 合并；确认无误后再考虑把 Release `v2.1` 资产替换为 Google-enabled 重建 APK（65,017,735 B，SHA-256 `2125E80C…2A96C`）。
6. 验证：README 内相对链接全部可解析；`git status` 干净；GitHub 页面能预览 docx；密钥扫描无命中。

**方案 B（中文为主，不推荐）**：冲突文件保留本地中文版，只接收远程未冲突的英文文件（CHANGELOG、UM-RainPath/README、gateway/README、SewageTrace-History、英文报告 docx 等）。结果：仓库中英混杂，PR #14 的英文 README/References 翻译被覆盖丢弃。

**方案 C（双语，折中）**：按方案 A 合并，同时把中文 README 保存为 `README.zh-CN.md`（可选再把 `docs/` 中文原稿放 `docs/zh/`）。工作量略增，适合想同时保留中英文档的团队。

---

## 2. 六人角色 / 任务表与证据

### 2.1 证据来源与口径

- **最终 PPT / 录制脚本**：`presentation/build_deck.py`（2026-12-29 16:24，生成最终 PPT）与 `presentation/OPERATOR-RUNBOOK.md`（16:51）。Block 分工：JIANGJUN 开场 + 收尾（NFR、AI 评估、反思）；SUN CHENGYANG → FR5；CAO LONGYANG → FR1；CHEN XUANZHU → FR2；ZHANGHANBO → FR3；XU ZIMAO → FR4。
- **Git（本地全部引用）**：`git log --all --no-merges`，共 55 个非合并提交；按作者统计如下（`上杉`/`上衫` 同一邮箱 `demons00041@gmail.com`，为 JIANGJUN）。
- **GitHub**：PR #1–#14；contributors 6 个账号。
- **Trello**：工作区内未找到任何 Trello 导出/看板文件，因此证据全部以 Git/GitHub 为准。

### 2.2 角色 / 任务表（最终 PPT 分工 + Git 实际记录并列）

| 成员（GitHub） | 最终 PPT 角色 / Block / 讲解模块 | PPT 页（runbook / deck） | Git 非合并提交 | 增/删行 | 日期范围 | 主要 PR / commit | 证据说明 |
|---|---|---|---|---|---:|---|---|---|
| **JIANGJUN**（`demons00041-bit`；git `上杉`/`上衫`，demons00041@gmail.com） | Project Manager / Lead Architect；Block 1（0:00–0:55）开场与设计可用性 + Block 7（8:10–12:00）NFR-1/2、AI 评估、反思、UM 采纳 | 1–3、15–20 | 16 | +15,644 / −1,454 | 2026-10-17 .. 2026-12-31 | PR #11（`a7098df`，合并 `64ee992`）：NFR-1/NFR-2 加固、首次 AI 评估、对齐 SDG 13.3；`677a435` 初始 SewageTrace 演示、`a7ec14a` 相机采集与 UM 登录、`a08bef2` 真实 Google Sign-In 接入、`320a366` AI/NFR 超时与 CSV 评估、`1c7440e` 重命名 UM-RainPath、`bc72892` 文档 | 队长；架构、反向代理网关、核心代码与文档主力 |
| **SUN CHENGYANG**（`Chengysng`，24217342@siswa-old.um.edu.my / 237670955+Chengysng@users.noreply.github.com） | Auth & Privacy Developer；Block 2（0:55–2:55）：FR5 同意门 → Google 登录 → FR5.2/5.3 设置 | 4–6 / 3–5 | 3 | +623 / −80 | 2026-12-27 .. 2026-12-28 | PR #9（`137dae1`，合并 `cc3c981`）：映射 15 条 FR 与模拟器测试结果；PR #10（`e1c06f7`，合并 `bf7adb1`）：AI Usage Log 工作簿（示例 + 空白 Team Log）；PR #12（`d5c91a6`，合并 `010e801`）：Tasik Varsiti 演示路线、校园排行榜、重复上报反馈修复 | Git 证据以需求/测试文档、AI 日志模板与缺陷修复为主；FR5 讲解按最终 PPT |
| **CAO LONGYANG**（`CaoLongyang`，24211639@siswa.um.edu.my） | Forecast & Routing Developer；Block 3（2:55–4:10）：FR1 天气、通行度、安全路线 | 7–8 / 6–7 | 5 | +2,966 / −421 | 2026-11-17 .. 2026-12-23 | PR #1（`8a745ce`）：场景描述与人工等级；PR #2：`dbf491a` MapLibre + OpenFreeMap、`6f5b924` 校内单位优先/外部机构两层受理、`01f8acf` Room 持久化 + 地图标记 CRUD；PR #3（`1d121ec`）版本 1.2-demo | 实际代码为地图/标记/派单/Room 与采集；FR1 讲解按最终 PPT |
| **CHEN XUANZHU**（`zhuzi314`，Xuanzhu Chen，25059058@siswa.um.edu.my） | AI & Reporting Developer；Block 4（4:10–5:35）：FR2 拍照评估、人工确认、上报（录制文件 `block4-chen-xuanzhu.mp4`） | 9–10 / 8–9 | GitHub 1 个提交（本地未 fetch） | +512 / −513（10 文件） | 2027-01-01 | PR #14 “English”（`9d244ad`，合并 `1da1e56`）：README、CHANGELOG、UM-RainPath/README、gateway/README、docs 的 Implementation/References/Requirements/SewageTrace-History、SOURCES.md 英文翻译；新增英文版 9 人测试报告 docx | **真实贡献证据 = PR #14（英文文档与翻译）**；FR2 源码的提交作者是 JIANGJUN / XU ZIMAO，详见 §2.3 |
| **ZHANGHANBO**（`Kimi-zhang649`，25065958@siswa.um.edu.my） | Mapping & Dispatch Developer；Block 5（5:35–6:50）：FR3 地图、标记、派单/提级 | 11–12 / 10–11 | 9 | +13 / −13 | 2026-12-29 | PR #13（`a98ca09`、`60ff750` 等 “Clean up legacy sewage labels”；`367c505` “Rename legacy sewage resource use”；`1ff01b4` “Sync Chinese footer version”） | Git 证据较薄（旧标签清理与文案同步）；FR3 讲解按最终 PPT |
| **XU ZIMAO**（`Ailov993`，ailov993.outlook.com / 24216617@siswa.um.edu.my） | Community & Testing Lead；Block 6（6:50–8:10）：FR4 贡献榜、清障进度、复核/申诉 | 13–14 / 12–13 | 22 | +5,887 / −1,953 | 2026-12-23 .. 2026-12-27 | PR #4–#8：`1fd5d74` 品牌与 EN/ZH 文案迁移；`d4e1ffb` Open-Meteo 与通行度/路线引擎；`f0a51f0` 天气条/动态 P0–P4 路段/安全路线；`ce94ab2` OSM 真实校园道路；`1f4feb0` 1 分钟实时同步 + Heavy Rain 测试；`d3fa396` 头像/片区/偏好；`3ad00d6` AI 分类器适配泥泞/积水道路；`320a366` ≤20 s 云端超时、照片质量拦截、CSV 评估日志；`105e2ea` 工单/榜单/登录同意修复 | 实际代码主力（FR1 天气路线、AI 分类器、UI/UX、Google 登录集成等）；FR4 讲解按最终 PPT |

> 口径说明：`git shortlog -sne --all`（含合并提交）显示 `上杉` 16 + `上衫` 12（JIANGJUN 合计 28）、`XU ZIMAO` 24、`Kimi-zhang649` 9、`CAO LONGYANG` 5、`Chengysng` 3；上表只统计非合并提交，行数按 `--shortstat` 累加。GitHub contributors 页面计数（29/9/9/5/3/1）与本地 `git log` 口径不同（GitHub 按默认分支且部分邮箱未关联账号），两者都真实可查，报告中引用时注明口径即可。

### 2.3 CHEN XUANZHU 的贡献证据（已核实部分）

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

## 3. 再次核查：缺口与提交材料

### 3.1 最终报告 8 个部分对照（brief P116–P148）

| 报告章节（分值） | 已有的素材 | 缺口 / 待办 |
|---|---|---|
| **1. Introduction and Problem Context（10）** | `README.md` §1（SDG 13、Target 13.3、校园问题背景）；`docs/References.md` §1–2（SDG/UM 政策、新闻） | 尚未写成报告正文；引用新闻/UM 数据的出处与许可需逐条落实 |
| **2a. Findings from User Study（10）** | 9 人测试反馈（本地中文 docx + `raw/` CSV/JSON/脚本；GitHub 有中英两份 docx） | 新 4 题问卷无归档回复；利益相关者访谈仅模板、访谈视频制作中且 GitHub 未找到；UM 部门直接参与证据缺失 |
| **2b. Functional Requirements（15）** | `docs/Requirements-Specification.md`：5 模块 × 3 = 15 条 FR，Module 2（FR2.1–2.3）为 AI 模块，每条有 13.3 贡献说明；`Functional-Requirements.md` 同源 | 规格齐全，需压缩进报告 |
| **2c. Non-functional Requirements（5）** | 恰好 2 条：NFR-1 性能与离线、NFR-2 隐私与明示同意，均有 UM 场景理由与实测结果（`Non-Functional-Testing.md`） | 规格齐全；报告中注明已验证范围 |
| **3. Architecture and Design（10）** | `docs/Design-Document.md`：设计目标、系统架构、页面/导航、配色交互、数据设计、AI 架构与数据流、安全隐私、NFR 映射、局限与未来工作 | §9 有过时表述（云端引擎“未在 v2.1 AI 运行中评估”、可访问性“未做正式审计”）与最新证据不一致，写报告前需更新 |
| **4. System Implementation（20）** | `docs/Implementation-and-Testing-Evidence.md` §2 协同环境/编码规范、§3 源码片段、§4 UI 截图 | 报告正文 AI usage statement 尚未写；AI Usage Log 仍为 DRAFT 未签字 |
| **5. Testing and Validation（10）** | 51 JVM 单测；5/5 instrumentation；NFR-1 10 次 19.5 s 截止；NFR-2 隐私抓包；本地 AI 5/36 = 13.9%；云端 Sage-S2.1-Flash 36 图两轮一致（严格 21/36 = 58.3%、精确 16/29 = 55.2%、±1 25/29 = 86.2%、MAE 0.586，延迟最大 25.2 s，2/36 > 20 s）；deepseek-v4.1-flash 2000 max_tokens 空内容；模拟器/真机实测；模拟器真实 Google 登录成功；`docs/AI-Performance.md` | 报告成稿未写；**FR4.3 正向 `<30` 自动清除分支仍未验证**；15 条 FR 是否每条都有对应功能测试结论需逐条核对 |
| **6. Impact, Limitations, and Future Work（5）** | Design §9、AI-Performance Limitations、README §7 演示边界 | 无面向报告的整合段落（UM 影响、伦理/隐私/数据局限、采用路径） |
| **7. Team Roles and Contributions（10）** | 本文件 §2 的角色/任务表（最终 PPT + Git 证据）；`zhuzi314` 的 PR #14 为真实贡献证据；AI log 草稿 Part 2 有角色表 | 仍需写成正式 “Team Roles and Contributions” 文档/章节；AI log 草稿 Part 2 的角色（XU=FR1、CAO=FR3、ZHANG=FR4）与最终 PPT（XU=FR4、CAO=FR1、ZHANG=FR3）不一致，需按最终 PPT 修正；ZHANGHANBO 的 Git 证据较薄（仅标签清理 +13/−13）；SUN 的 Git 证据以文档/修复为主 |
| **8. References and academic writing（5）** | `docs/References.md`：APA 7th，含 SDG/政策/UM、新闻、§2A 同行评议 [29]–[33]、技术文档、访谈引用格式、章节映射 | GitHub 远程仍是旧版（11,716 B，本地 17,528 B 未推送）；报告正文未写，格式/文风未落实 |

**结论**：报告 8 节中，需求规格、设计、实现/测试证据、参考文献素材齐全；**最大缺口是最终报告本身尚未成稿**，其次是新问卷/访谈数据、Impact/Limitations 整合段落、团队贡献正式文档（第 6 人证据现可用 PR #14，但需按 §2.3 如实书写）。

### 3.2 GitHub 仓库应含文件 vs 远程现状（`master` `1da1e56`）

| 应包含 | GitHub 远程 | 本地（未提交/未推送） |
|---|---|---|
| 源码、`README.md`、`CHANGELOG.md`、`gateway/`、`scripts/`、`screenshots/`、`UM-RainPath/` | 有（英文版 README/docs，PR #14） | 本地中文 README + 新改动 |
| **AI Usage Log** | `docs/AI-Usage-Log.xlsx` 旧版 26,380 B（Team Log 空）；README 无 AI Usage Log 段 | xlsx 19 条（37,762 B）；README「AI 使用记录与提交清单」段；`AI-Usage-Log-Appendix-2b-DRAFT.docx`（110,742 B）/`.md` |
| **Appendix 2(b) AI Use Declaration Form** | 无 | 仅草稿 docx 内声明 + 6 人签字表，未签字 |
| 团队角色与贡献证据 | 无专门文档；contributors 6 个账号（含 `zhuzi314` 1） | 无独立文档；本文件 §2 为整理稿 |
| 用户调研数据 | `docs/test-evidence/user-testing/` 中英两份 9 人报告 docx；问卷旧版 55,482 B | `user-testing/README.md` + `raw/`；新 4 题问卷 37,561 B；`stakeholder-interviews/` 模板；**访谈视频不在 GitHub** |
| 需求规格 | `Requirements-Specification.md`、`Functional-Requirements.md`（英文） | 本地更新未推送 |
| 设计文档 | `Design-Document.md` 旧版 26,619 B | 本地新版 32,598 B 未推送 |
| 实现与测试证据 | `Implementation-and-Testing-Evidence.md`、`Non-Functional-Testing.md`、`AI-Performance.md`（旧版）；`test-evidence/{ai-eval,performance,privacy,timing,user-testing,v21-supplemental}` | 本地更新文档 + 9 个新证据目录未推送 |
| 参考文献 | `References.md` 旧版 11,716 B | 本地新版 17,528 B 未推送 |
| 提交清单 | 无 | `Submission-Manifest.md` 仅本地 |
| Release APK | `v2.1` 旧 demo-fallback APK（65,017,663 B，`669560…22E7CB`）；`v2.0` 更旧 | Google-enabled 重建（65,017,735 B，`2125E80C…2A96C`，签名 SHA-1 `DA:5F:D1:…:CC`）未上传 |

### 3.3 未完成清单（按优先级）

**P0 — 直接影响提交**

1. **Final Report 成稿**：8 节、≤2500 词、≤15 页（不含附录）、12pt Times New Roman、双倍行距；截止 2027-01-10 12:00。
2. **视频**：10–15 分钟，截止 2027-01-03 12:00，制作中。
3. **AI Usage Log 定稿**：19 条为重构摘要 + `[confirm]`，须六位成员逐条确认工具、日期、原始 prompt、采用/修改方式、验证方式；Appendix 2(b) 签字；不得提交 DRAFT 或 Sample 示例。**当前 docx 正在 Word 中打开（存在 `~$` 锁文件），不要用脚本重新生成覆盖。**
4. **推送本地成果到 GitHub**：按 §1.4 方案 A 先合并 PR #14 英文版，再提交 AI log、Appendix 2(b)、新问卷、stakeholder 模板、9 个新证据目录、更新后的 docs/README/References/Manifest。
5. **Team Roles and Contributions 正式文档**：用 §2 的表 + PR/commit 证据成文；修正 AI log 草稿 Part 2 与最终 PPT 的角色不一致；CHEN XUANZHU 用 PR #14 作为真实证据（见 §2.3），不要声称 FR2 源码为他所写。

**P1 — 报告评分相关**

6. **访谈视频与用户研究数据**：确认访谈视频上传位置（远程 `master`/`English`、Releases、issues 均无视频）；新 4 题问卷回收并归档到 `docs/test-evidence/user-testing/`。
7. **报告引用与旧表述**：更新 Design §9；把云端评测两轮一致与延迟、模拟器真实 Google 登录、in-app 云端端到端写入报告；决定是否用 Google-enabled APK 替换 Release 资产。
8. **剩余未验证项**（写入 Limitations）：FR4.3 正向 `<30` 自动清除分支未验证；TD Tech M40 因无 GMS 未完成真实 Google 登录（模拟器已成功）；问卷/访谈数据未归档。
9. **Peer Evaluation**：每位组员各自提交，等讲师发布表格。

---

## 4. 附：本次复查使用的命令与数据来源

- 远程状态：`gh api repos/demons00041-bit/UM-RainPath`、`/branches`、`/contributors`、`/pulls?state=all`、`/compare/bc72892...9d244ad`、`/git/trees/master?recursive=1`
- 本地状态：`git status --porcelain`、`git diff --stat`、`git log --all --no-merges --format=... --shortstat`、`git shortlog -sne --all`、`git log --follow -- <FR2 files>`
- 角色来源：`presentation/build_deck.py`（第 4–9、178–189、257–433 行）、`presentation/OPERATOR-RUNBOOK.md`（第 12–20 行）
- 要求来源：`_assignment_dump.txt`（第 56–151 行）、`AI修改要求.md`、`仓库修改要求.md`
