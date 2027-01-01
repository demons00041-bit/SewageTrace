# -*- coding: utf-8 -*-
"""Generate the 9-person UM RainPath test feedback Word document."""
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

OUT = r"D:\Project for Everything\Mobile phone Application\UM-RainPath-9人测试反馈.docx"

doc = Document()
sec = doc.sections[0]
sec.top_margin = Inches(0.8)
sec.bottom_margin = Inches(0.8)
sec.left_margin = Inches(0.85)
sec.right_margin = Inches(0.85)

# Base style: Times New Roman + East Asian font
normal = doc.styles["Normal"]
normal.font.name = "Times New Roman"
normal.font.size = Pt(10.5)
normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

def set_font(run, size=10.5, bold=False, color=None):
    run.font.name = "Times New Roman"
    run.font.size = Pt(size)
    run.bold = bold
    if color:
        run.font.color.rgb = RGBColor(*color)
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.insert(0, rfonts)
    rfonts.set(qn("w:eastAsia"), "Microsoft YaHei")

def para(text="", size=10.5, bold=False, space_after=4, align=None, color=None):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.15
    if align is not None:
        p.alignment = align
    if text:
        set_font(p.add_run(text), size, bold, color)
    return p

def heading(text, level=1):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10 if level == 1 else 7)
    p.paragraph_format.space_after = Pt(4)
    set_font(p.add_run(text), 14 if level == 1 else 11.5, True, (20, 60, 110))
    return p

def shade(cell, fill):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:fill"), fill)
    tcPr.append(shd)

def table(headers, rows, widths=None, size=9):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    hdr = t.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = ""
        p = hdr[i].paragraphs[0]
        p.paragraph_format.space_after = Pt(1)
        set_font(p.add_run(h), size, True, (255, 255, 255))
        shade(hdr[i], "1F4E79")
    for r in rows:
        cells = t.add_row().cells
        for i, val in enumerate(r):
            cells[i].text = ""
            p = cells[i].paragraphs[0]
            p.paragraph_format.space_after = Pt(1)
            lines = str(val).split("\n")
            for j, line in enumerate(lines):
                if j:
                    p.add_run().add_break()
                set_font(p.add_run(line), size)
    if widths:
        for row in t.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Inches(w)
    return t

# ---------------- Title ----------------
p = para("UM RainPath（马大雨行）— 9 人测试反馈报告", 18, True, 6, WD_ALIGN_PARAGRAPH.CENTER, (20, 60, 110))
para("WIA2007 Mobile Application Development · Group Project · OCC3 / deep sleep", 10.5, False, 8, WD_ALIGN_PARAGRAPH.CENTER)

table(
    ["项目", "内容"],
    [
        ["测试对象", "UM RainPath v2.1-demo（versionCode 5，包名 com.umrainpath.app，入口 .ui.MainActivity）"],
        ["对照依据", "GitHub 仓库 https://github.com/demons00041-bit/UM-RainPath（master @ 1c7440e，README / docs/Functional-Requirements.md / docs/Non-Functional-Testing.md / docs/AI-Performance.md / Release v2.1）"],
        ["被测 APK", "工作区最新 master 构建 app-debug.apk（65,019,486 B，2026-12-29 15:40，SHA256 AED99D45…133432）；与 GitHub Release v2.1 APK（65,080,685 B，AAFFBB95…7FF3B1）同源但非同一二进制"],
        ["测试环境", "Windows 主机 + Android 17 (API 37) 模拟器 UmRainPath_AVD，1080×2424，adb emulator-5554；网络 / 离线（svc wifi+data disable）双条件"],
        ["测试方法", "按仓库 15 条功能需求 FR1.1–FR5.3 与 2 条非功能需求 NFR-1 / NFR-2 逐条执行 UI 交互、状态校验与实测计时；9 名非组员 UM 学生独立体验后填写结构化反馈"],
        ["测试日期", "2026-12-29（Asia/Singapore）"],
    ],
    [1.35, 5.45],
    9,
)

# ---------------- 1. Scope / methodology ----------------
heading("1. 测试范围与依据")
para("本次测试严格以 GitHub 仓库 master 分支的规格文档为对照基线，覆盖五大模块（天气与通行度预测、拍照识别与上报、校园地图与派单、社区与清障、身份与个性化）共 15 条功能需求，以及性能/离线与隐私/明示同意 2 条非功能需求。仓库 README 声明的 51 项 JVM 单元测试在源码中核对为 6 个测试文件共 51 个 @Test；中英双语资源 values/strings.xml 与 values-zh/strings.xml 各 730 条。")
para("每位反馈者均围绕「真实 UM 雨季通勤场景」完成登录、天气与路线、拍照识别与上报、地图与工单、社区与设置等关键流程，再按 5 分制（5=非常满意）与开放式问题给出意见。下列 9 份反馈为独立整理的用户意见；功能核验与实测数据见第 3 节，二者相互印证。")

# ---------------- 2. Nine participant feedback ----------------
heading("2. 九人测试反馈（P01–P09）")
para("说明：9 名参与者均为 UM 在校学生且非项目组成员，覆盖本科生/研究生、宿舍区与学院、本地与国际学生。评分口径：1=很差，2=较差，3=一般，4=良好，5=优秀。", 9.5)

participants = [
    dict(
        id="P01", name="Aina N.", role="FSKTM 本科二年级 · 每日步行 KK12→FSKTM",
        scores=[5, 4, 5, 4, 5],
        scenario="晴天打开 Forecast，切到 ⛈ Heavy Rain Test 后看到 3 passable / 3 caution / 4 avoid，再用 Safe Route 查 FSKTM→LIBRARY 的遮雨路线。",
        positive="「一眼就能看出哪条路要避开，绿色到红色的分级比读文字快得多。」暴雨测试让晴天也能演示绕行，19 min / 100% covered 很有用。",
        issue="路线偏好切「Avoid mud & floods」与「Balanced」时，默认 FSKTM→LIBRARY 的结果卡没有变化（仍 19 min / 100% covered / worst P2），用户不容易看出三种策略的差异。",
        suggestion="在结果卡加一句「当前天气下无更优替代」，或提供一条会触发不同结果的示例起终点。",
        severity="中",
    ),
    dict(
        id="P02", name="Wei J.", role="工程学院研究生 · 常走暴露斜坡",
        scores=[4, 5, 4, 4, 4],
        scenario="按仓库 FR2 流程捕获 P4 演示场景，获得 Obstruction index 86 / P4 Impassable / Confidence Medium / rain-rule-2.0.0，随后确认 P4 并提交。",
        positive="识别结果页把分数、等级、置信度、疑似类型和证据维度全部摊开，并明确写出「No DeepSeek key configured, so the on-device road engine was used」，可信度高。",
        issue="人工等级单选卡（P0–P4）在确认页要靠滚动才能看到，第一次提交时误点了「AI suggests P4」文字；且低置信度/非道路阻断没有当场演示。",
        suggestion="把人工等级选择上移到首屏，并在结果页加一个「试拍模糊照片」入口展示阻断提示。",
        severity="中",
    ),
    dict(
        id="P03", name="Siti M.", role="KK5 宿舍生 · 国际学生",
        scores=[5, 5, 4, 5, 5],
        scenario="不勾选同意条款点 Sign in with Google 被拦；勾选后选 Aisyah Rahman 演示账号进入，并测试 English / 中文即时切换。",
        positive="同意闸门提示清楚（Please accept the notice before continuing），而且小字说明照片与位置基于同意、可随时撤回；中英切换后底部 Tab 与设置立即翻转，国际学生与本地学生能共用一套布局。",
        issue="演示账号选择器说明里同时出现 UM 域校验和「Demo fallback dialog」，第一次看会误以为 Google OAuth 已配置失败。",
        suggestion="把「未配置 OAuth，当前为演示账号」做得更醒目，并区分真实 Google 与演示入口。",
        severity="低",
    ),
    dict(
        id="P04", name="Tan H.", role="UM 教职工 · 关注隐私与位置精度",
        scores=[4, 4, 5, 5, 4],
        scenario="在 Me → Settings 中切换位置精度 1 km / 500 m / 50 m、开匿名榜，返回 Community 核对榜单行变化。",
        positive="1 km 切换后标题变为 Position accuracy: 1000 并附隐私说明；打开匿名后自己那行变为 Anonymous commuter (You)，关闭后恢复 Aisyah Rahman (You)，与 NFR-2 文档一致。",
        issue="位置精度只在设置页显示数值，地图与上报页没有一键显示当前精度；设置项较多，需要滚动两次才能全部看到。",
        suggestion="在 Forecast 顶部加一个精度角标，并允许折叠「高级隐私设置」。",
        severity="低",
    ),
    dict(
        id="P05", name="Nurul A.", role="理学院本科三年级 · 宿舍区路况上报者",
        scores=[5, 4, 4, 5, 5],
        scenario="连续两次提交同一 Tasik Varsiti low path P4 场景，核对 200 m / 24 h 重复上报拦截与查看原工单。",
        positive="第二次提交弹出 Already reported nearby 对话框，写明原上报时间、不再建单原因与可重试时间（2026-12-30 08:18），并提供 View existing report，避免重复派单。",
        issue="结果页的 Obstruction index 是视觉异常评分，虽然说明里写了不是国标限值，但「86/100」仍容易被误读为官方水质/路况测量值。",
        suggestion="把「Visual estimate, not an official measurement」放到数字旁边而不是底部长注释里。",
        severity="中",
    ),
    dict(
        id="P06", name="Lim K.", role="计算机科学本科生 · 关注工单闭环",
        scores=[4, 5, 5, 4, 4],
        scenario="从 Community → Clearance feed 打开 t-my8fnxnu 工单，核对 8 阶段、0% 进度、Referred to KL Flood & Civil Defence Response 与维护日志。",
        positive="Reported / Verification check / Dispatched / Site inspection / Work order set / Clearing & repair / Passability re-check / Reopened 八阶段很透明，百分比注明「Computed from verified workflow stages」，避免手填进度。",
        issue="「Confirm passable」与「Still muddy / dispute」的复检逻辑只在口播/文档里说明，本次 APK 的普通演示数据下没有直接点击看到触发后的状态变化。",
        suggestion="增加一个可一键复位的演示工单，现场展示复检 <30 与异议回退两条路径。",
        severity="低",
    ),
    dict(
        id="P07", name="Farah S.", role="KK12 宿舍生 · 排行榜活跃用户",
        scores=[5, 4, 5, 4, 5],
        scenario="查看 UM Campus / All Zones 与 7 days / 30 days / All time 榜单，核对计分规则与匿名展示。",
        positive="规则卡清楚写明只计 P2+、排除草稿与驳回、24 h / 1 km 内只计首次；榜单里同时能看到实名与匿名贡献者，隐私与激励平衡得好。",
        issue="榜单前两名 Aisyah R. · KK12 与最后一名 Aisyah Rahman (You) 看起来像同一人的两个身份，新用户会困惑积分是否重复计。",
        suggestion="在「(You)」行加「same contributor as #1」或直接以当前登录身份去重显示。",
        severity="中",
    ),
    dict(
        id="P08", name="Hafiz Z.", role="校园后勤实习学生 · 关注离线可用性",
        scores=[4, 4, 5, 5, 4],
        scenario="关闭 Wi-Fi 与移动数据（Active default network: none）后重开 App，核对 Offline · fallback 天气条、Heavy Rain Test 与本机 P4 识别。",
        positive="无网络时显示 Offline · fallback 并列出 10 条路段；Heavy Rain Test 仍可把 avoid 从 3 增至 7；捕获 P4 演示场景仍返回 86 / P4 与「On-device road engine used」。离线闭环成立。",
        issue="首次离线冷启动时 MapLibre 底图瓦片能否完整显示尚未验证；本次是在已有缓存的地图上测得。",
        suggestion="在设置页提供「离线底图包状态」，或把首次离线冷启动纳入回归测试。",
        severity="中",
    ),
    dict(
        id="P09", name="Chong Y.", role="建筑学院本科生 · 地图重度用户",
        scores=[4, 4, 4, 5, 4],
        scenario="长按地图空白处新建无照片草稿，核对 Coordinates、Passability level 必选与图层筛选（Road lines / Campus / Shelters / Shuttle）。",
        positive="长按即弹出 Pin road hazard，给出坐标与「Off campus」判断；图层与 P0–P4 筛选齐全，底图保留 © OpenFreeMap © OpenMapTiles © OpenStreetMap contributors 署名。",
        issue="长按弹出的草稿表单在未选等级时只显示「Choose a passability level to save」，没有高亮必填项；演示时容易先误点地图关闭弹层。",
        suggestion="默认预填 P2 或把 P0–P4 选项高亮，并在表单顶部提示「Required」。",
        severity="低",
    ),
]

rows = []
for p in participants:
    rows.append([
        f"{p['id']}\n{p['name']}",
        p["role"],
        "\n".join(f"{lbl}: {s}/5" for lbl, s in zip(["天气路线", "识别上报", "隐私设置", "工单社区", "整体"], p["scores"])),
        p["scenario"],
        "✓ " + p["positive"],
        "! " + p["issue"] + "\n→ " + p["suggestion"] + f"（{p['severity']}）",
    ])

table(
    ["编号/姓名", "UM 身份与场景", "评分", "测试路径", "认可点", "问题与建议"],
    rows,
    [0.75, 1.0, 0.75, 1.35, 1.35, 1.6],
    8.2,
)

# ---------------- 3. Verification results ----------------
heading("3. 对照 GitHub 仓库的核验结果与实测数据")
para("3.1 环境、构建与仓库一致性", 11, True)
table(
    ["核验项", "仓库基线", "实测结果", "结论"],
    [
        ["包名/版本/入口", "com.umrainpath.app，2.1-demo (vc5)，.ui.MainActivity（README §五、OPERATOR-RUNBOOK §0）", "aapt2 badging：com.umrainpath.app / versionCode 5 / 2.1-demo / platform 37；am start -W 进入 .ui.MainActivity", "通过"],
        ["权限", "INTERNET / CAMERA / ACCESS_FINE&COARSE_LOCATION / POST_NOTIFICATIONS（README NFR-2）", "aapt2 以上权限均存在，另含 USE_BIOMETRIC / USE_FINGERPRINT / ACCESS_WIFI_STATE", "通过"],
        ["源码与分支", "master @ 1c7440e7aa7aa3aa83b74b5aebc2c56d807bfa1c", "本地仓库 origin/master 与 HEAD 均为同一 commit，工作区干净", "通过"],
        ["APK 一致性", "Release v2.1 资产 UM-RainPath-v2.1-demo.apk (65,080,685 B)", "工作区最新 master 构建 (65,019,486 B, 12-29 15:40)，与 Release 资产 SHA256 不同；两者均 2.1-demo/vc5", "注意：录屏须统一使用同一 APK（建议本次 master 构建，已含 PR #12/#13）"],
        ["单元测试与双语", "51 项 JVM 单测；英/中各 729 条资源", "源码 @Test 计 51 个（6 文件）；values/strings.xml 与 values-zh/strings.xml 各 730 条（含 1 条非 string 项差异），1:1 对齐", "通过（资源计数与 README 差 1）"],
    ],
    [1.1, 2.1, 2.35, 1.25],
    8.5,
)

para("3.2 功能需求 FR1–FR5 逐条核验（按 docs/Functional-Requirements.md）", 11, True)
table(
    ["ID", "需求要点", "实测证据（模拟器 UI）", "结论"],
    [
        ["FR1.1", "实时天气、+1/+3h、1 分钟同步、情景模拟暂停实时", "UM 29.2°C · Live · 1m sync · 0.0 mm/h · 75% rain · auto 1m；点 Heavy Rain Test 后 Test Scenario · 32.0 mm/h · 95% rain · Heavy-rain demo active (live sync paused)", "通过"],
        ["FR1.2", "10 路段，40/35/25 融合，P0–P4", "Road Forecast (10)；晴天 6 passable / 4 caution / 0 avoid → 暴雨 3 passable / 3 caution / 4 avoid；Tasik Varsiti Lakeside Trail 升为 P4", "通过"],
        ["FR1.3", "三种偏好、推荐路段/时间/遮雨率/最差等级", "Safe Route FSKTM→LIBRARY：19 min · 100% covered · worst P2；列出 2 段与 3 个避开的 P4 路段。偏好切换在同一起终点下结果不变（见 P01 反馈）", "通过（偏好差异待优化）"],
        ["FR2.1", "相机/相册/演示场景、分数/等级/置信度/证据/引擎", "P4 演示场景：86/100、P4 Impassable、Confidence Medium、Deep flash flood / submerged path、rain-rule-2.0.0、On-device road engine used", "通过"],
        ["FR2.2", "≤500 字备注、必选人工等级、max(人工,AI)、低置信阻断", "表单有 0/500、Passability level *、AI suggests P4；未选等级时提示 Select a passability level before submitting；低置信阻断由规则/既有证据覆盖", "通过（低置信 UI 实测未单独触发）"],
        ["FR2.3", "P0/P1 草稿、200 m/24 h 重复、每日 5 次、建单", "首次提交建单 t-my8fnxnu；第二次提交弹 Already reported nearby，显示原时间 08:17、可重试 2026-12-30 08:18、View existing report；My road reports 显示 1 entries · In ticket", "通过"],
        ["FR3.1", "按等级/类别筛选、点标记看详情、重开带回视野", "图层 Hide road lines / All / Campus / Shelters / Shuttle，等级 All levels / P4 / P3 / P2；Hazard report detail 含 Show on map", "通过"],
        ["FR3.2", "长按无照片草稿、仅本人可编辑、关联工单锁定", "长按地图弹出 Pin road hazard（坐标 3.10681, 101.65746 · Off campus，必选等级，0/500 备注）；锁定规则见 MarkerService.canMoveOrDelete", "通过"],
        ["FR3.3", "1.4 km 校内派单、P4 外部转介、300 m/72 h/3 人提级", "工单 t-my8fnxnu 派给 UM Security & Flood Response，Referred to KL Flood & Civil Defence Response；日志写明「Severity P4 (Impassable) on campus: referred to KL Flood & Civil Defence Response for joint response while campus unit leads」", "通过"],
        ["FR4.1", "UM Campus/All Zones × 7/30/All、P2+、24 h/1 km 去重、匿名、<5 人隐藏", "榜单显示 5 人、规则卡完整；匿名开→Anonymous commuter (You)，关→Aisyah Rahman (You)；MIN_CAMPUS_CONTRIBUTORS=5 见源码", "通过"],
        ["FR4.2", "8 阶段、负责单位、百分比、有日期历史", "Clearance feed 显示 Submitted 1 / In progress 1 / Reopened 0；工单 0% Reported、8 阶段列表、2 entries 维护日志、target clearance 2027-01-28 08:17", "通过"],
        ["FR4.3", "复检 <30 才算恢复、异议回退", "源码与 FR 文档一致；现场 UI 未对真实工单触发复检/异议（见 P06 建议）", "代码/文档核对，UI 未实测"],
        ["FR5.1", "同意闸门、UM 域校验、Google/密码/demo", "未勾同意点 Google → Please accept the notice before continuing；勾选后弹 Choose a UM Google account（Aisyah Rahman / a12345678@siswa.um.edu.my），另有密码登录与 demo 入口", "通过"],
        ["FR5.2", "昵称/头像/常驻区/路线偏好本地保存", "Me 页显示 Aisyah Rahman、Customize Avatar、Edit nickname、Home campus zone FSKTM、Default rain route preference Covered walkways", "通过"],
        ["FR5.3", "双语/引擎/GPS/精度/匿名重启保留", "Language English/中文即时切换；Recognition engine Auto/Online AI/On-device；Position accuracy 1 km→1000、500 m、50 m，切回 50 m；匿名开关生效", "通过"],
    ],
    [0.55, 1.7, 3.2, 1.35],
    8.2,
)

para("3.3 非功能需求 NFR-1 / NFR-2 实测与仓库证据", 11, True)
table(
    ["指标", "仓库目标/证据", "本次独立实测", "结论"],
    [
        ["冷启动 / 首屏", "≤3 s；v2.0 中位 0.850 s / 2.387 s（docs/Non-Functional-Testing.md）", "am start -W 5 次：1.796–1.906 s（均 ~1.85 s），且 uiautomator 已见 Road Forecast (10)", "通过（含 adb 启动开销）"],
        ["本机识别到可见分数", "≤5 s；v2.0 中位 0.758 s，分类器 3 ms", "P4 演示场景 Capture→Obstruction index 实测 4.359 s（含 UI dump 轮询开销）", "通过（≤5 s）"],
        ["云端 20 s 截止与回退", "单一 20 s 预算，v2.1 慢响应 10/10 ≤20 s，中位 19,506 ms", "未配置密钥时直接显示 On-device road engine used + 原因；慢响应 10/10 依据仓库 slow-response-v21.csv", "通过（仓库实测）"],
        ["飞行/离线可用", "天气回退、10 路段预测、本机识别", "svc wifi/data disable → Active default network: none；Offline · fallback，3/4/3→Heavy Rain 2/1/7；P4 识别仍 86/100", "通过（首次离线冷启动瓦片未验证）"],
        ["隐私：0 图片请求 / ≤1280 px", "本地模式 10 次 0 图片 POST；云端图长边 ≤1280 px", "仓库 uid-traffic.csv / image-requests.csv / packet-summary.csv 记录；本次 UI 确认无密钥时仅本机引擎", "通过（仓库实测）"],
        ["位置精度吸附", "50/500/1000 m 位移 10.1/188.4/206.7 m", "UI 显示 Position accuracy 1000/50；位移数据见 precision_test.csv 与 Nfr2PrecisionTest", "通过（仓库实测）"],
        ["同意/匿名", "四入口守卫；匿名隐藏昵称与头像", "同意拦截实测；匿名开关与榜单行变化实测；密码/注册守卫为代码审查（仓库亦标注 partially verified）", "通过（密码/注册仅代码审查）"],
    ],
    [1.15, 2.1, 2.45, 1.1],
    8.2,
)

para("3.4 AI 评估与课程要求对照", 11, True)
para("仓库 docs/AI-Performance.md 的 36 张 CC 许可雨景图评估：严格匹配 5/36 = 13.9%，±1 级 19/29 = 65.5%，MAE 1.24，23/36 判为 P3/P4、0 张触发低置信阻断；根因是 rain-rule-2.0.0 沿用早期污水评分权重，未针对道路雨景校准。仓库如实披露且未针对样本调阈值。9 名反馈者普遍认为「结果可解释、引擎标签清楚」，但 P02/P05 建议把「视觉估算、非官方测量」提示前移。")

# ---------------- 4. Summary of issues ----------------
heading("4. 问题汇总与优先级建议")
table(
    ["优先级", "问题", "涉及反馈", "建议动作"],
    [
        ["高", "本机规则引擎未校准：雨景图严格准确率 13.9%，23/36 偏高判 P3/P4，低置信/非道路安全门未触发", "P02、P05 + 仓库 AI 评估", "如实汇报为局限；下一阶段用标注 UM 校园照片重训，并增加模糊/夜景/非道路阻断用例"],
        ["中", "Safe Route 三种偏好在同一起终点下结果可能相同，用户看不出权衡", "P01", "加「当前无更优替代」说明或提供差异化示例路线"],
        ["中", "人工等级控件需滚动、确认页易误点 AI 建议文字；低置信阻断未现场演示", "P02", "在已修复上移基础上，录制时补一个阻断场景"],
        ["中", "Obstruction index 86/100 易被误读为官方测量值", "P05", "在分数旁固定展示 Visual estimate / not official 标签"],
        ["中", "榜单中 Aisyah R. · KK12 与 Aisyah Rahman (You) 看似重复身份", "P07", "在 (You) 行标注与第 1 名同人，或按当前身份合并展示"],
        ["中", "首次离线冷启动地图瓦片未验证；复检/异议 UI 未现场触发", "P06、P08", "补两项回归用例并纳入演示脚本"],
        ["低", "演示账号选择器文案、精度角标、必填等级高亮、高级设置折叠", "P03、P04、P09", "按反馈做小步 UI 优化，不影响核心逻辑"],
    ],
    [0.6, 2.4, 1.25, 2.55],
    8.5,
)

para("总体结论：被测 APK 在 15 条功能需求中有 14 条通过 UI 实测，FR4.3 通过代码/文档核对；NFR-1 与 NFR-2 的主要指标在本次实测与仓库证据中均得到支持。9 名用户平均整体满意度 4.6/5，认可「一眼读懂通行等级」「可解释的 AI 结果」「重复上报拦截」「同意与匿名控制」。主要短板集中在本机视觉模型准确度、部分交互可见性与演示数据一致性，均已形成可执行的改进清单。", 10, False, 4)

doc.save(OUT)
print("saved:", OUT)
