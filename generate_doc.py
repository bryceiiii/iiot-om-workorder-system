import os
import docx
from docx.shared import Pt, Cm, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.enum.section import WD_SECTION
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

OUTPUT_DIR = r"C:\Users\Administrator\.gemini\antigravity\scratch\industrial-internet-course-design"
FIG_DIR = os.path.join(OUTPUT_DIR, "figures")
OUTPUT_FILE = os.path.join(OUTPUT_DIR, "工业互联网应用系统后端技术_课程设计任务书_曾聪_24219144111.docx")


def set_cell_border(cell, **kwargs):
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    tcBorders = tcPr.first_child_found_in("w:tcBorders")
    if tcBorders is None:
        tcBorders = OxmlElement("w:tcBorders")
        tcPr.append(tcBorders)
    for edge in ("top", "left", "bottom", "right"):
        edge_data = kwargs.get(edge)
        if edge_data is not None:
            tag = "w:{}".format(edge)
            element = tcBorders.find(qn(tag))
            if element is None:
                element = OxmlElement(tag)
                tcBorders.append(element)
            for key in ("sz", "val", "color", "space"):
                if key in edge_data:
                    element.set(qn("w:{}".format(key)), str(edge_data[key]))


def set_cell_shading(cell, fill_hex):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill_hex)
    tcPr.append(shd)


def set_run_font(run, font_name_cn="宋体", font_name_en="Times New Roman",
                 size_pt=12, bold=False, color=None, superscript=False):
    run.font.name = font_name_en
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.append(rFonts)
    rFonts.set(qn("w:eastAsia"), font_name_cn)
    rFonts.set(qn("w:ascii"), font_name_en)
    rFonts.set(qn("w:hAnsi"), font_name_en)
    run.font.size = Pt(size_pt)
    run.bold = bold
    run.font.superscript = superscript
    if color:
        run.font.color.rgb = color


def add_page_number_footer(section, num_format="decimal", start_at=1):
    """Add centered page number in footer with specified format ('upperRoman' or 'decimal')."""
    section.footer.is_linked_to_previous = False
    pgNumType = section._sectPr.find(qn("w:pgNumType"))
    if pgNumType is None:
        pgNumType = OxmlElement("w:pgNumType")
        section._sectPr.append(pgNumType)
    pgNumType.set(qn("w:fmt"), num_format)
    if start_at is not None:
        pgNumType.set(qn("w:start"), str(start_at))

    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.text = ""
    run = p.add_run()
    set_run_font(run, "宋体", "Times New Roman", 10.5)
    fldBegin = OxmlElement("w:fldChar")
    fldBegin.set(qn("w:fldCharType"), "begin")
    instrText = OxmlElement("w:instrText")
    instrText.set(qn("xml:space"), "preserve")
    instrText.text = "PAGE"
    fldSeparate = OxmlElement("w:fldChar")
    fldSeparate.set(qn("w:fldCharType"), "separate")
    fldEnd = OxmlElement("w:fldChar")
    fldEnd.set(qn("w:fldCharType"), "end")
    run._r.append(fldBegin)
    run._r.append(instrText)
    run._r.append(fldSeparate)
    run._r.append(fldEnd)


def configure_section_a4(section):
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.54)
    section.bottom_margin = Cm(2.54)
    section.left_margin = Cm(3.17)
    section.right_margin = Cm(3.17)


def add_heading_1(doc, text, page_break_before=False):
    if page_break_before:
        doc.add_page_break()
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(16)
    p.paragraph_format.space_after = Pt(12)
    p.paragraph_format.keep_with_next = True
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(text)
    set_run_font(run, "黑体", "Times New Roman", 16, bold=True)
    return p


def add_heading_2(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.keep_with_next = True
    run = p.add_run(text)
    set_run_font(run, "黑体", "Times New Roman", 14, bold=True)
    return p


def add_heading_3(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.keep_with_next = True
    run = p.add_run(text)
    set_run_font(run, "黑体", "Times New Roman", 12, bold=True)
    return p


def add_body(doc, text, indent=True, cites=None):
    """Add body text; optionally append superscript citations via inline markers like [1]."""
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.5
    p.paragraph_format.space_after = Pt(5)
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    if indent:
        p.paragraph_format.first_line_indent = Pt(24)

    # Parse simple superscript tokens like `^[1]`
    parts = text.split("^")
    for idx, part in enumerate(parts):
        if idx % 2 == 1:
            r = p.add_run(part)
            set_run_font(r, "宋体", "Times New Roman", 12, superscript=True)
        else:
            if part:
                r = p.add_run(part)
                set_run_font(r, "宋体", "Times New Roman", 12)
    return p


def add_code_block(doc, code_text, caption=None):
    if caption:
        cp = doc.add_paragraph()
        cp.paragraph_format.space_before = Pt(6)
        cp.paragraph_format.space_after = Pt(2)
        r = cp.add_run(caption)
        set_run_font(r, "黑体", "Times New Roman", 10.5, bold=True)

    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell = tbl.rows[0].cells[0]
    set_cell_shading(cell, "F7FAFC")
    border_style = {"sz": 6, "val": "single", "color": "CBD5E0"}
    set_cell_border(cell, top=border_style, bottom=border_style, left=border_style, right=border_style)
    p = cell.paragraphs[0]
    p.paragraph_format.line_spacing = 1.15
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(4)
    r = p.add_run(code_text)
    set_run_font(r, "宋体", "Consolas", 9.5, color=RGBColor(0x1A, 0x20, 0x2C))

    sp = doc.add_paragraph()
    sp.paragraph_format.space_after = Pt(4)


def add_figure(doc, filename, caption, width_cm=14.4):
    path = os.path.join(FIG_DIR, filename)
    p_img = doc.add_paragraph()
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.paragraph_format.space_before = Pt(8)
    p_img.paragraph_format.space_after = Pt(4)
    p_img.paragraph_format.keep_with_next = True
    run_img = p_img.add_run()
    run_img.add_picture(path, width=Cm(width_cm))

    p_cap = doc.add_paragraph()
    p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_cap.paragraph_format.space_after = Pt(10)
    r_cap = p_cap.add_run(caption)
    set_run_font(r_cap, "宋体", "Times New Roman", 10.5, bold=False)


def add_three_line_table(doc, headers, rows, caption=None, note=None, col_widths_cm=None, center_cols=None):
    if caption:
        cp = doc.add_paragraph()
        cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cp.paragraph_format.space_before = Pt(8)
        cp.paragraph_format.space_after = Pt(4)
        cp.paragraph_format.keep_with_next = True
        crun = cp.add_run(caption)
        set_run_font(crun, "宋体", "Times New Roman", 10.5, bold=True)

    table = doc.add_table(rows=len(rows) + 1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False if col_widths_cm else True
    no_border = {"sz": 0, "val": "none", "color": "auto"}

    # Header
    hdr_cells = table.rows[0].cells
    for i, h in enumerate(headers):
        if col_widths_cm:
            hdr_cells[i].width = Cm(col_widths_cm[i])
        hdr_cells[i].vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        set_cell_shading(hdr_cells[i], "F0F4F8")
        p = hdr_cells[i].paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(3)
        p.paragraph_format.space_after = Pt(3)
        run = p.add_run(h)
        set_run_font(run, "黑体", "Times New Roman", 9.5, bold=True)
        set_cell_border(
            hdr_cells[i],
            top={"sz": 12, "val": "single", "color": "000000"},
            bottom={"sz": 6, "val": "single", "color": "000000"},
            left=no_border,
            right=no_border,
        )

    # Data rows
    center_cols = set(center_cols or [0])
    for r_idx, row in enumerate(rows):
        row_cells = table.rows[r_idx + 1].cells
        is_last = (r_idx == len(rows) - 1)
        for c_idx, val in enumerate(row):
            if col_widths_cm:
                row_cells[c_idx].width = Cm(col_widths_cm[c_idx])
            row_cells[c_idx].vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            p = row_cells[c_idx].paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if c_idx in center_cols else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.space_before = Pt(2.5)
            p.paragraph_format.space_after = Pt(2.5)
            p.paragraph_format.line_spacing = 1.2
            run = p.add_run(str(val))
            set_run_font(run, "宋体", "Times New Roman", 9.5, bold=False)
            set_cell_border(
                row_cells[c_idx],
                top=no_border,
                left=no_border,
                right=no_border,
                bottom={"sz": 12, "val": "single", "color": "000000"} if is_last else no_border,
            )

    if note:
        np = doc.add_paragraph()
        np.paragraph_format.space_before = Pt(3)
        np.paragraph_format.space_after = Pt(8)
        nr = np.add_run(note)
        set_run_font(nr, "宋体", "Times New Roman", 9.5)
    else:
        sp = doc.add_paragraph()
        sp.paragraph_format.space_after = Pt(6)


def build_cover(doc):
    p_school = doc.add_paragraph()
    p_school.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_school.paragraph_format.space_before = Pt(32)
    p_school.paragraph_format.space_after = Pt(26)
    r_school = p_school.add_run("温 州 理 工 学 院")
    set_run_font(r_school, "黑体", "Times New Roman", 28, bold=True)

    p_course = doc.add_paragraph()
    p_course.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_course.paragraph_format.space_after = Pt(38)
    r_course = p_course.add_run("《工业互联网应用系统后端技术》课程设计")
    set_run_font(r_course, "黑体", "Times New Roman", 18, bold=True)

    info_items = [
        ("题    目：", "基于 Spring Boot 与 Vue 3 的工业设备智能运维与工单管理系统"),
        ("任课教师：", "齐鸣鸣"),
        ("二级学院：", "数据科学与人工智能学院"),
        ("班    级：", "24计算机科学与技术四班"),
        ("姓    名：", "曾聪"),
        ("学    号：", "24219144111"),
        ("完成日期：", "2026年12月23日"),
    ]

    table = doc.add_table(rows=len(info_items), cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    no_border = {"sz": 0, "val": "none", "color": "auto"}
    for idx, (label, val) in enumerate(info_items):
        row = table.rows[idx]
        c0, c1 = row.cells[0], row.cells[1]
        c0.width = Cm(3.4)
        c1.width = Cm(10.8)

        p0 = c0.paragraphs[0]
        p0.alignment = WD_ALIGN_PARAGRAPH.RIGHT
        p0.paragraph_format.space_before = Pt(9)
        p0.paragraph_format.space_after = Pt(9)
        r0 = p0.add_run(label)
        set_run_font(r0, "宋体", "Times New Roman", 15, bold=True)
        set_cell_border(c0, top=no_border, bottom=no_border, left=no_border, right=no_border)

        p1 = c1.paragraphs[0]
        p1.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p1.paragraph_format.space_before = Pt(9)
        p1.paragraph_format.space_after = Pt(9)
        r1 = p1.add_run(val)
        set_run_font(r1, "宋体", "Times New Roman", 15, bold=False)
        set_cell_border(c1, top=no_border, left=no_border, right=no_border,
                        bottom={"sz": 6, "val": "single", "color": "000000"})

    p_footer = doc.add_paragraph()
    p_footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_footer.paragraph_format.space_before = Pt(64)
    r_footer = p_footer.add_run("温州理工学院教务处制")
    set_run_font(r_footer, "宋体", "Times New Roman", 14, bold=False)


def build_front_matter(doc):
    # New section for Roman numerals (I, II, III...)
    sec = doc.add_section(WD_SECTION.NEW_PAGE)
    configure_section_a4(sec)
    add_page_number_footer(sec, num_format="upperRoman", start_at=1)

    # 中文摘要
    add_heading_1(doc, "摘  要")
    add_body(doc, "随着工业 4.0 与智能制造战略的深入推进，工业生产现场设备种类繁多、运行环境复杂，传统依赖人工纸质记录与单机台账的运维模式已难以满足故障快速响应、职责清晰划分及操作全程可追溯的管理需求。针对《工业互联网应用系统后端技术》课程开放性考核要求，本文自选工业设备运维业务场景，独立设计并实现了一套基于 Spring Boot 3.x 与 Vue 3 的前后端分离工业设备智能运维与工单管理系统。")
    add_body(doc, "首先，系统在技术架构上严格遵循 MVC 三层架构规范，后端采用 Java 17、Spring Boot 3.x、Spring Security、MyBatis-Plus 与 MySQL 8.0 持久化数据库构建，可选集成 Redis 实现令牌黑名单与权限缓存，严禁使用若依等现成全栈后台脚手架；前端基于 Vue 3 独立完成接口联调与业务流程演示。在代码规范上，坚持使用 DTO 与 VO 实现前后端数据解耦，接口遵循 RESTful 风格，并提供基于 SpringDoc 的在线接口文档。")
    add_body(doc, "其次，系统重点攻克了身份认证与细粒度权限控制难题。在认证体系方面，实现了包含用户名唯一性校验与密码复杂度校验的注册流程、基于 BCrypt 加盐哈希的安全密码存储、带过期时间与统一防枚举提示的 JWT 登录机制，以及基于服务端黑名单/令牌版本号的退出登录失效机制，确保旧凭证调用接口稳定返回 401。在权限管理方面，落地了涵盖用户、角色、权限、用户-角色、角色-权限五张核心表的 RBAC 模型，划分超级管理员、运维工程师与车间操作员三类角色，通过 Spring Security 的 @PreAuthorize 注解在后端强制执行接口级权限校验（无权返回 403），同时实现角色权限修改即时生效与防水平越权的数据归属校验。")
    add_body(doc, "最后，系统完成了包含 8 张数据表的持久化数据库建模及一键建库脚本（schema.sql 与 data.sql），实现了工业设备台账、运维工单与设备点检记录的完整增删改查、服务端分页筛选以及“操作员提交报修 → 工程师接单处理 → 完工验收或驳回”的跨角色状态流转控制，后端严格拦截非法状态跳转并通过全局异常处理统一返回规范响应体。本设计可为中小型制造企业提供安全、规范、可扩展的工业设备运维后端解决方案。")

    p_kw = doc.add_paragraph()
    p_kw.paragraph_format.space_before = Pt(14)
    r_kw1 = p_kw.add_run("关键词：")
    set_run_font(r_kw1, "黑体", "Times New Roman", 12, bold=True)
    r_kw2 = p_kw.add_run("工业互联网；Spring Boot 3.x；Vue 3；RBAC 权限控制；JWT 认证；工单状态流转")
    set_run_font(r_kw2, "宋体", "Times New Roman", 12, bold=False)

    # Abstract
    add_heading_1(doc, "Abstract", page_break_before=True)
    add_body(doc, "With the rapid advancement of Industry 4.0 and intelligent manufacturing, industrial production sites involve diverse equipment operating in complex environments. Traditional operation and maintenance (O&M) methods relying on manual paper logs and standalone ledgers struggle to meet modern requirements for rapid fault response, clear role boundaries, and full-process traceability. Following the open-ended project assessment requirements of the course Backend Technology for Industrial Internet Application Systems, this report designs and implements a decoupled front-end and back-end Industrial Equipment Intelligent O&M and Work Order Management System based on Spring Boot 3.x and Vue 3.")
    add_body(doc, "Architecturally, the back-end strictly adheres to the MVC layered design using Java 17, Spring Boot 3.x, Spring Security, MyBatis-Plus, and MySQL 8.0 persistent storage, with optional Redis integration for token blacklisting, built from scratch without any pre-built full-stack scaffolding. DTO/VO isolation, RESTful API conventions, Bean Validation, unified response wrappers, and SpringDoc OpenAPI documentation are thoroughly applied.")
    add_body(doc, "For security and authorization, the system implements user registration with backend password complexity checks, BCrypt salted password hashing, expiring JWT authentication with uniform failure prompts, and server-side logout invalidation returning HTTP 401 for revoked tokens. A five-table Role-Based Access Control (RBAC) model supports three distinct roles (Administrator, O&M Engineer, and Workshop Operator), enforcing API-level permissions via @PreAuthorize (returning HTTP 403 on unauthorized calls), real-time permission updates, and data ownership checks against horizontal privilege escalation.")
    add_body(doc, "At the business and data layer, an eight-table relational schema with one-click initialization scripts (schema.sql and data.sql) models industrial equipment, maintenance work orders, and inspection logs. It supports full CRUD operations, server-side pagination and filtering, and a cross-role work order state machine (PENDING -> IN_PROGRESS -> COMPLETED/REJECTED) that strictly rejects illegal state transitions on the server side.")

    p_ekw = doc.add_paragraph()
    p_ekw.paragraph_format.space_before = Pt(14)
    r_ekw1 = p_ekw.add_run("Key words: ")
    set_run_font(r_ekw1, "Times New Roman", "Times New Roman", 12, bold=True)
    r_ekw2 = p_ekw.add_run("Industrial Internet; Spring Boot 3.x; Vue 3; RBAC; JWT Authentication; Work Order Workflow")
    set_run_font(r_ekw2, "Times New Roman", "Times New Roman", 12, bold=False)

    # 目录（严格对齐温州理工学院模板：右对齐制表位 + 点状前导符 + 宋体小四常规）
    add_heading_1(doc, "目  录", page_break_before=True)
    toc_entries = [
        ("摘要", "I", 1),
        ("Abstract", "II", 1),
        ("1 绪论", "1", 1),
        ("1.1 研究背景与意义", "1", 2),
        ("1.2 国内外研究现状", "1", 2),
        ("1.3 技术栈选型与考核目标对照", "2", 2),
        ("2 相关理论与核心需求分析", "3", 1),
        ("2.1 Spring Boot 3.x 分层架构与 RESTful 规范", "3", 2),
        ("2.2 RBAC 权限模型与 JWT 安全认证原理", "3", 2),
        ("2.3 目标用户、角色与功能清单分析", "4", 2),
        ("3 系统总体架构与数据库设计", "6", 1),
        ("3.1 系统总体架构设计", "6", 2),
        ("3.2 后端 MVC 分层架构与包结构设计", "7", 2),
        ("3.3 RBAC 权限矩阵与动态生效设计", "8", 2),
        ("3.4 数据库建模与 ER 图设计", "9", 2),
        ("4 核心功能实现与安全验证", "12", 1),
        ("4.1 认证体系与服务端退出失效实现", "12", 2),
        ("4.2 接口级权限强制校验与防水平越权实现", "13", 2),
        ("4.3 工业设备与运维工单跨角色状态流转实现", "15", 2),
        ("4.4 RESTful 接口规范、统一异常处理与测试验证", "17", 2),
        ("5 总结与展望", "20", 1),
        ("5.1 总结", "20", 2),
        ("5.2 展望", "20", 2),
        ("参考文献", "21", 1),
        ("致谢", "22", 1),
    ]
    # 正文有效宽度 = 21.0 - 3.17 * 2 = 14.66 cm
    for title, pg, level in toc_entries:
        p = doc.add_paragraph()
        p.paragraph_format.line_spacing = 1.35
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(2)
        if level == 2:
            p.paragraph_format.left_indent = Cm(0.85)
        p.paragraph_format.tab_stops.add_tab_stop(
            Cm(14.66), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS
        )
        r_title = p.add_run(f"{title}\t{pg}")
        set_run_font(r_title, "宋体", "Times New Roman", 12, bold=False)


def build_body_chapters(doc):
    # New section for Arabic numerals (1, 2, 3...)
    sec = doc.add_section(WD_SECTION.NEW_PAGE)
    configure_section_a4(sec)
    add_page_number_footer(sec, num_format="decimal", start_at=1)

    # ================= Chapter 1 =================
    add_heading_1(doc, "1 绪论")

    add_heading_2(doc, "1.1 研究背景与意义")
    add_body(doc, "随着“中国制造 2025”与工业互联网创新发展战略的全面实施，制造业正加速向数字化、网络化与智能化转型^[1]^。工业生产现场通常部署了大量数控机床、工业机器人、传感采集终端与自动化产线设备，这些核心资产的稳定运行直接决定了企业的生产效率与交付质量。然而，许多中小型制造企业在设备运维管理环节仍停留在纸质报修单、即时通讯群派单或孤立的 Excel 台账阶段，存在故障响应周期长、维修进度不透明、历史点检数据难以追溯以及越权误操作频发等突出痛点。")
    add_body(doc, "针对《工业互联网应用系统后端技术》课程的开放性考试任务要求，本文结合工业现场真实运维需求，设计并实现了一套前后端分离的“工业设备智能运维与工单管理系统”。本课题的意义不仅在于解决工业设备台账与故障工单的闭环流转问题，更在于从工程实践层面完整落地企业级后端核心能力：严格遵守 MVC 分层解耦规范、构建安全可靠的无状态认证与服务端退出机制、落地细粒度 5 表 RBAC 权限控制与防水平越权校验，并通过完整的数据库建模、RESTful 接口文档与自动化建库脚本确保系统具备高可维护性与 15 分钟快速部署能力。")

    add_heading_2(doc, "1.2 国内外研究现状")
    add_body(doc, "在工业互联网平台与设备运维系统领域，国内外学者与企业已开展了大量理论研究与工程探索。国外工业巨头如西门子（MindSphere）、通用电气（Predix）以及罗克韦尔自动化，构建了覆盖设备接入、资产健康管理（APM）与预测性维护的云端工业平台，强调高可用架构与严格的安全合规体系^[2]^。国内工业互联网平台（如树根互联、卡奥斯等）及广大软件团队则广泛采用 Java Spring Boot 生态与 Vue 前后端分离架构，实现制造执行系统（MES）与设备管理系统（EAM）的敏捷开发^[3]^。")
    add_body(doc, "尽管开源社区存在大量全栈后台脚手架（如若依 RuoYi、JeecgBoot 等），但在实际教学与中小企业定制化项目中，直接套用脚手架往往导致开发者对底层安全机制理解薄弱，常见问题包括：仅在前端隐藏菜单按钮而缺少后端接口强制鉴权、JWT 退出登录仅清除浏览器本地缓存导致旧 Token 依然可用、普通用户可通过篡改请求 ID 实现水平越权访问他人数据等。因此，本文坚持不依赖任何现成全栈脚手架，从零自主编写认证、RBAC 权限与工单状态机核心代码，以彻底消除上述安全与架构隐患。")

    add_heading_2(doc, "1.3 技术栈选型与考核目标对照")
    add_body(doc, "为全面满足课程开放性考核的技术规范与工程质量要求，系统技术栈选型严格遵循任务书规定，各层次所用框架、版本号及核心用途如表 1-1 所示。")

    add_three_line_table(
        doc,
        ["系统层次", "选型技术与版本", "核心作用与任务书合规说明"],
        [
            ["前端展示层", "Vue 3.4 + Vite 5 + Axios", "满足“必须使用 Vue 3”要求；调用后端 RESTful 接口完成登录、设备与工单演示"],
            ["后端核心框架", "Java 17 + Spring Boot 3.2.x", "满足“必须使用 Java Spring Boot (3.x)”要求；构建高内聚、低耦合 MVC 分层服务"],
            ["安全与鉴权", "Spring Security 6 + JJWT 0.12", "实现 BCrypt 加盐哈希、JWT 签发校验、@PreAuthorize 接口级强鉴权（返回 403）"],
            ["ORM 与持久层", "MyBatis-Plus 3.5.x", "简化单表 CRUD 与服务端物理分页，配合自定义 XML/注解实现 RBAC 联表查询"],
            ["持久化数据库", "MySQL 8.0", "持久化存储 8 张核心业务与权限表，配套 schema.sql 与 data.sql 实现一键建库"],
            ["缓存组件(可选)", "Redis 7.x / 数据库令牌版本号", "实现服务端 JWT 退出黑名单/版本号失效机制，确保退出后旧 Token 返回 401"],
            ["接口文档与校验", "SpringDoc OpenAPI 2.x + Validation", "自动生成 Swagger UI 在线接口文档，结合 @Valid 完成后端入参合法性校验"],
            ["版本控制", "Git + GitHub / GitLab", "全量源码与 README 文档纳入 Git 仓库管理，向任课教师与助教开放访问权限"],
        ],
        caption="表 1-1 系统技术栈与版本选型表",
        col_widths_cm=[2.6, 4.4, 7.6],
        center_cols=[0],
    )

    # ================= Chapter 2 =================
    add_heading_1(doc, "2 相关理论与核心需求分析", page_break_before=True)

    add_heading_2(doc, "2.1 Spring Boot 3.x 分层架构与 RESTful 规范")
    add_body(doc, "Spring Boot 3.x 基于 Spring Framework 6 与 Jakarta EE 规范，通过“约定优于配置”的自动装配机制大幅降低了企业级 Java 应用的配置复杂度^[4]^。为保障代码可测试性与职责清晰，本系统严格执行经典 MVC 分层原则：Controller 层仅负责 HTTP 路由映射、请求参数绑定（DTO）、Bean Validation 校验以及统一响应封装（VO），绝不掺杂业务逻辑；Service 层负责核心业务规则编排、声明式事务管理（@Transactional）、工单状态机流转及数据归属校验；Mapper 层专注数据库持久化访问，严禁将数据库 Entity 实体直接序列化返回前端，从根源上避免密码哈希等敏感字段泄露。")
    add_body(doc, "在接口风格设计上，系统全面采用 RESTful API 规范：以名词复数定位资源（如 /api/devices、/api/work-orders），利用 HTTP 动词区分操作语义（GET 查询、POST 创建、PUT/PATCH 更新与状态流转、DELETE 删除），并结合标准 HTTP 状态码（200 成功、400 参数或状态非法、401 未认证或凭证失效、403 无权限、404 资源不存在）与统一 JSON 包装结构 {code, message, data} 提升前后端协作效率。")

    add_heading_2(doc, "2.2 RBAC 权限模型与 JWT 安全认证原理")
    add_body(doc, "基于角色的访问控制（Role-Based Access Control，RBAC）是工业互联网及企业管理系统中最成熟的安全授权模型^[5]^。与传统直接将权限绑定到用户的自主访问控制不同，RBAC 引入“角色（Role）”作为中间抽象层，通过“用户—角色”多对多映射与“角色—权限”多对多映射构成标准的 5 表数据模型。该模型不仅支持单个用户同时拥有多个角色，还能将权限粒度精确划分至“接口/操作”级别（如 order:create、order:accept、device:delete），当管理员在后台动态调整某角色的权限集合时，无需修改任何业务代码即可即时生效。")
    add_body(doc, "在身份认证环节，系统采用 JSON Web Token（JWT）承载用户身份标识与签发/过期时间戳，并通过 HMAC-SHA256 签名防篡改。针对标准 JWT 无状态特性导致的“退出登录后旧 Token 仍有效”问题，系统在服务端结合 Redis 黑名单或用户表 token_version 版本号机制：用户调用退出接口后，服务端立即使当前凭证失效；过滤器在每次拦截请求时均校验凭证有效性，一旦命中黑名单或版本号不匹配，立即拒绝访问并返回 HTTP 401。")

    add_heading_2(doc, "2.3 目标用户、角色与功能清单分析")
    add_body(doc, "结合工业生产车间设备维护的实际组织架构，系统将目标用户划分为超级管理员（ADMIN）、运维工程师（ENGINEER）与车间操作员（OPERATOR）三类角色。各角色的业务边界与核心诉求如图 2-1 所示。")

    add_figure(doc, "fig_2_1_user_roles.png", "图 2-1 目标用户及角色需求分析图", width_cm=14.6)

    add_body(doc, "为确保需求分析与实际后端接口实现一一对应，按角色梳理系统的完整功能清单，如表 2-1 所示。")

    add_three_line_table(
        doc,
        ["角色名称", "角色编码", "已规划实现的核心功能清单"],
        [
            ["超级管理员", "ADMIN", "1. 用户管理：用户增删改查、禁用/启用账号、为单个用户分配多个角色；\n2. 角色管理：角色增删改查、为角色动态分配接口级权限（修改后即时生效）；\n3. 全量业务监管：拥有设备台账、运维工单与点检记录的全部查询与管理权限。"],
            ["运维工程师", "ENGINEER", "1. 工业设备管理：设备台账的新增、编辑、状态更新、删除及多条件分页查询；\n2. 运维工单处理：查看工单列表、执行“接单(IN_PROGRESS)”、“完工验收(COMPLETED)”或“驳回(REJECTED)”状态流转；\n3. 点检记录管理：新增设备日常点检记录并关联具体设备，查询历史点检台账。"],
            ["车间操作员\n(新注册默认)", "OPERATOR", "1. 认证与个人信息：自助注册、登录、退出登录、查询当前用户角色与权限列表；\n2. 设备查看：只读分页查询工业设备运行状态（无权新增/修改/删除设备）；\n3. 工单报修与本人管理：提交故障报修工单(PENDING)，仅允许修改或删除本人提交且处于待接单状态的工单（防水平越权）。"],
        ],
        caption="表 2-1 按角色划分的系统核心功能清单",
        col_widths_cm=[2.6, 2.4, 9.6],
        center_cols=[0, 1],
    )

    # ================= Chapter 3 =================
    add_heading_1(doc, "3 系统总体架构与数据库设计", page_break_before=True)

    add_heading_2(doc, "3.1 系统总体架构设计")
    add_body(doc, "系统采用典型的前后端分离分布式部署逻辑架构，整体由客户端与前端展示层、Spring Boot 3.x 后端服务层以及数据存储与外部支撑层三部分组成。浏览器运行 Vue 3 前端应用并通过 Axios 携带 Authorization Bearer Token 访问后端 RESTful 接口；演示与验收阶段亦支持使用 Postman 或 curl 绕过前端直接调用后端接口，以验证后端安全过滤器与权限校验的强制性。系统总体架构如图 3-1 所示。")

    add_figure(doc, "fig_3_1_system_arch.png", "图 3-1 工业设备智能运维与工单管理系统总体架构图", width_cm=14.6)

    add_heading_2(doc, "3.2 后端 MVC 分层架构与包结构设计")
    add_body(doc, "为确保代码结构清晰、易于维护与答辩讲解，后端工程（包前缀 com.wzut.iiot）严格按照 MVC 分层与横切职责组织目录结构：controller 层只做入参接收、@Valid 校验与结果封装；service 层沉淀全部业务流程与安全归属校验；mapper 层依托 MyBatis-Plus 访问 MySQL；security 与 common 包则以横切方式统一提供 JWT 过滤器、RBAC 鉴权配置、全局异常捕获及统一响应体 Result<T>。后端分层架构与包结构如图 3-2 所示。")

    add_figure(doc, "fig_3_2_backend_layers.png", "图 3-2 后端 MVC 分层架构与包结构说明图", width_cm=14.6)

    add_heading_2(doc, "3.3 RBAC 权限矩阵与动态生效设计")
    add_body(doc, "本系统彻底摒弃将角色写死在业务代码中的粗粒度判断方式，而是将所有受保护接口抽象为规范的“模块:操作”权限标识（如 device:create、order:accept），统一维护于 sys_permission 表中。系统初始化时为三类角色配置的「角色 × 权限」矩阵如表 3-1 所示。当超级管理员通过角色权限分配接口变更某角色关联的权限记录后，后端在校验请求或刷新用户上下文时会实时从数据库（或失效重建的缓存）中读取最新权限集合，实现权限修改即时生效。")

    add_three_line_table(
        doc,
        ["权限模块", "权限标识 (perm_code)", "操作说明", "ADMIN", "ENGINEER", "OPERATOR"],
        [
            ["用户管理", "user:list / user:manage", "查询、增删改、启禁用及分配角色", "√", "—", "—"],
            ["角色管理", "role:list / role:manage", "角色增删改查与动态分配权限", "√", "—", "—"],
            ["设备台账", "device:list", "分页查询与条件搜索工业设备", "√", "√", "√"],
            ["设备台账", "device:create / update", "新增与编辑工业设备台账信息", "√", "√", "—"],
            ["设备台账", "device:delete", "删除工业设备台账记录", "√", "—", "—"],
            ["运维工单", "order:list", "分页检索运维工单与详情查看", "√", "√", "√"],
            ["运维工单", "order:create", "提交故障报修工单 (PENDING)", "√", "√", "√"],
            ["运维工单", "order:update / delete", "修改/删除工单 (操作员限本人待接单)", "√", "—", "√(本人)"],
            ["运维工单", "order:accept", "运维工程师接单 (PENDING->IN_PROGRESS)", "√", "√", "—"],
            ["运维工单", "order:complete / reject", "工单完工验收或驳回流转", "√", "√", "—"],
            ["设备点检", "inspection:list", "分页查询设备周期点检记录", "√", "√", "√"],
            ["设备点检", "inspection:create", "录入设备点检结果并关联设备", "√", "√", "—"],
        ],
        caption="表 3-1 RBAC「角色 × 权限」矩阵表",
        note="注：“√”表示默认具备该接口操作权限；“√(本人)”表示具备操作权限且受后端数据归属校验约束；“—”表示无权限（直调返回 HTTP 403）。",
        col_widths_cm=[2.0, 3.6, 4.8, 1.3, 1.5, 1.4],
        center_cols=[0, 3, 4, 5],
    )

    add_heading_2(doc, "3.4 数据库建模与 ER 图设计")
    add_body(doc, "数据库设计严格满足任务书“表总数 ≥ 8 张（含 RBAC 5 张）、具备主键与必要外键/唯一约束、业务表含 created_at 与 updated_at、支持 schema.sql 与 data.sql 一键建库”的要求。本系统共设计 8 张规范化数据表：左侧 5 张表构成标准 RBAC 多对多权限模型，右侧 3 张业务表刻画工业设备（biz_device）与运维工单（biz_work_order）、设备点检记录（biz_inspection_log）之间的一对多关联关系，同时通过 creator_id、assignee_id 与 inspector_id 外键与用户表（sys_user）建立归属关联。数据库实体关系（ER）图如图 3-3 所示。")

    add_figure(doc, "fig_3_3_er_diagram.png", "图 3-3 系统数据库核心 ER 图（RBAC 5 表 + 业务 3 表）", width_cm=14.8)

    add_body(doc, "系统全部 8 张持久化数据表的类别、核心约束及业务用途汇总如表 3-2 所示。")

    add_three_line_table(
        doc,
        ["序号", "数据表名", "表类别", "关键约束与外键关联", "表用途说明"],
        [
            ["1", "sys_user", "RBAC 表", "PK(id), UQ(username)", "存储用户账号、BCrypt密码哈希、状态与令牌版本号"],
            ["2", "sys_role", "RBAC 表", "PK(id), UQ(role_code)", "存储角色编码（ADMIN/ENGINEER/OPERATOR）及名称"],
            ["3", "sys_permission", "RBAC 表", "PK(id), UQ(perm_code)", "存储接口级细粒度权限标识与 API 路径说明"],
            ["4", "sys_user_role", "RBAC 关联", "FK(user_id, role_id), UQ联合", "实现一个用户关联多个角色的多对多关系"],
            ["5", "sys_role_permission", "RBAC 关联", "FK(role_id, perm_id), UQ联合", "实现角色与接口级权限的动态多对多配置"],
            ["6", "biz_device", "业务主表", "PK(id), UQ(device_code)", "工业设备台账（编号、名称、所属车间、运行状态）"],
            ["7", "biz_work_order", "业务流程表", "FK(device_id, creator_id, assignee_id)", "运维工单（关联设备1:N、跨角色状态流转及归属）"],
            ["8", "biz_inspection_log", "业务记录表", "FK(device_id, inspector_id)", "设备日常点检记录（关联设备1:N、巡检结论）"],
        ],
        caption="表 3-2 系统 8 张核心数据表用途说明表",
        col_widths_cm=[1.0, 3.1, 2.0, 4.1, 4.4],
        center_cols=[0, 2],
    )

    add_body(doc, "以最核心的业务流程表 biz_work_order（运维工单表）为例，其详细字段结构、数据类型与完整性约束如表 3-3 所示，所有业务表均自动维护 created_at 与 updated_at 字段。")

    add_three_line_table(
        doc,
        ["字段名", "数据类型", "约束", "字段说明"],
        [
            ["id", "BIGINT", "PK, AUTO_INCREMENT", "工单主键 ID"],
            ["order_no", "VARCHAR(32)", "NOT NULL, UNIQUE", "唯一工单编号（如 WO20261223001）"],
            ["device_id", "BIGINT", "NOT NULL, FK", "关联工业设备 ID（外键指向 biz_device.id）"],
            ["title", "VARCHAR(128)", "NOT NULL", "故障报修标题"],
            ["fault_desc", "TEXT", "NOT NULL", "故障现象详细描述"],
            ["status", "VARCHAR(20)", "NOT NULL, DEFAULT 'PENDING'", "工单状态：PENDING / IN_PROGRESS / COMPLETED / REJECTED"],
            ["creator_id", "BIGINT", "NOT NULL, FK", "报修人用户 ID（防水平越权数据归属校验依据）"],
            ["assignee_id", "BIGINT", "NULL, FK", "接单处理的运维工程师 ID（接单后写入）"],
            ["handle_remark", "VARCHAR(500)", "NULL", "维修结果说明或驳回原因"],
            ["created_at", "DATETIME", "NOT NULL", "工单创建时间（自动填充）"],
            ["updated_at", "DATETIME", "NOT NULL", "工单最后更新时间（自动更新）"],
        ],
        caption="表 3-3 运维工单核心业务表（biz_work_order）字段设计表",
        col_widths_cm=[2.8, 2.8, 3.6, 5.4],
        center_cols=[],
    )

    # ================= Chapter 4 =================
    add_heading_1(doc, "4 核心功能实现与安全验证", page_break_before=True)

    add_heading_2(doc, "4.1 认证体系与服务端退出失效实现")
    add_body(doc, "系统的认证安全严格覆盖注册、登录、请求鉴权与退出失效四个闭环环节。一次业务请求从登录签发 JWT、请求头携带 Token，到服务端过滤器验签与 RBAC 鉴权拦截的完整流程如图 4-1 所示。")

    add_figure(doc, "fig_4_1_auth_flow.png", "图 4-1 登录认证、携带 Token 到接口权限校验完整流程图", width_cm=14.8)

    add_body(doc, "关键安全实现细节如下：（1）用户注册时，后端通过正则校验密码长度 ≥ 6 位且同时包含字母与数字，校验用户名唯一性后调用 BCryptPasswordEncoder 进行不可逆加盐哈希存储，并自动在 sys_user_role 表中绑定最低权限角色 OPERATOR；任何接口返回的 UserVO 均不包含密码字段。（2）用户登录时，若账号不存在或密码比对失败，后端统一返回“用户名或密码错误”，防止攻击者枚举有效账号；登录成功则签发带过期时间（2 小时）与当前 tokenVersion 的 JWT。（3）退出登录时，后端将该用户的 tokenVersion 递增并将当前 Token 的 JTI 写入持久化黑名单表 sys_token_blacklist，此后使用旧 Token 访问任何受保护接口均会被 JwtAuthenticationFilter 拦截并返回 HTTP 401。真实运行的 Vue 3 登录与注册认证界面如图 4-2 所示。")

    add_figure(doc, "screen_01_login.png", "图 4-2 Vue 3 登录认证与演示账号一键切换界面实景图", width_cm=14.4)

    add_heading_2(doc, "4.2 接口级权限强制校验与防水平越权实现")
    add_body(doc, "系统在 Spring Security 配置类中启用 @EnableMethodSecurity，每个业务 Controller 方法均声明细粒度权限注解（例如 @PreAuthorize(\"hasAuthority('device:create')\")），绕过前端直接通过 Postman/curl 调用无权接口时，服务端 AccessDeniedHandler 强制返回 HTTP 403。当管理员修改角色权限后，JwtAuthenticationFilter 每次请求通过 UserDetailsService 实时加载用户当前角色与权限集合（或清除对应角色缓存），保证权限变更在刷新或重新登录后立即生效。")
    add_body(doc, "针对普通操作员修改或删除工单的接口，Service 层额外实施严格的数据归属校验（防水平越权）：读取当前 SecurityContext 中的登录用户 ID，若用户不具备超级管理员角色，则强制比对目标工单的 creator_id 是否等于当前用户 ID，且校验工单必须仍处于 PENDING 状态；一旦检测到用户尝试篡改 URL 中的工单 ID 以操作他人数据，后端立即抛出 ForbiddenException 并返回 403。真实运行的 RBAC 角色权限动态分配界面与普通操作员越权操作触发后端 HTTP 403 强制拦截实景分别如图 4-3 和图 4-4 所示。")

    add_figure(doc, "screen_04_rbac_roles.png", "图 4-3 RBAC 角色与 18 项接口级权限动态分配界面实景图", width_cm=14.6)

    add_figure(doc, "screen_05_403_demo.png", "图 4-4 操作员越权新增设备触发后端 HTTP 403 强制拦截实景图", width_cm=14.6)

    add_three_line_table(
        doc,
        ["安全与权限机制", "后端核心代码位置（包路径与类名）", "关键实现方式说明"],
        [
            ["安全过滤器链配置", "security/SecurityConfig.java", "关闭 Session（STATELESS），放行登录/注册与 Swagger，注入 JWT 过滤器"],
            ["JWT 签发与黑名单校验", "security/JwtAuthenticationFilter.java", "解析 Bearer Token，校验签名、过期时间与 tokenVersion/黑名单，失效返回 401"],
            ["实时权限加载", "security/CustomUserDetailsService.java", "联表查询 sys_user_role 与 sys_role_permission，动态组装 GrantedAuthority"],
            ["接口级权限强校验", "controller/*Controller.java", "方法级标注 @PreAuthorize(\"hasAuthority('模块:操作')\")，无权返回 403"],
            ["防水平越权校验", "service/impl/WorkOrderServiceImpl.java", "比对 order.getCreatorId() 与当前登录 userId，拒绝越权删改他人数据"],
            ["统一响应与异常处理", "common/GlobalExceptionHandler.java", "@RestControllerAdvice 捕获校验/权限/业务异常，杜绝 Java 堆栈暴露给前端"],
        ],
        caption="表 4-1 权限校验与安全机制代码实现位置对照表",
        col_widths_cm=[3.2, 5.2, 6.2],
        center_cols=[0],
    )

    add_heading_2(doc, "4.3 工业设备与运维工单跨角色状态流转实现")
    add_body(doc, "工业设备（biz_device）与运维工单（biz_work_order）构成核心 1:N 业务关系：一台工业设备可对应多条历史故障报修工单与点检记录。运维工单设计了典型的跨角色有限状态机（FSM），不同角色仅能触发自身职责范围内的合法状态迁移，如图 4-5 所示。")

    add_figure(doc, "fig_4_2_workorder_fsm.png", "图 4-5 工业设备运维工单跨角色状态流转与非法跳转拦截图", width_cm=14.6)

    add_body(doc, "为确保状态转移的严密性，设工单状态集合 S = {PENDING, IN_PROGRESS, COMPLETED, REJECTED}，合法状态转移函数 δ 在 Service 层通过显式白名单映射严格定义，任何不在合法转移集合中的跳转请求（如在 PENDING 状态下直接调用完成接口，或对已处于 COMPLETED/REJECTED 终态的工单再次接单或修改）均会被后端直接拒绝，并返回 HTTP 400 及清晰错误提示。同时，接单与完工操作在同一数据库事务内联动更新关联设备的运行状态（FAULT ↔ RUNNING），保证业务数据强一致性。系统真实运行的工业设备台账管理与运维工单跨角色状态流转界面如图 4-6 和图 4-7 所示。")

    add_figure(doc, "screen_02_devices.png", "图 4-6 工业设备台账管理与服务端分页筛选界面实景图", width_cm=14.6)

    add_figure(doc, "screen_03_workorders.png", "图 4-7 工业运维工单与跨角色状态流转界面实景图", width_cm=14.6)

    add_heading_2(doc, "4.4 RESTful 接口规范、统一异常处理与测试验证")
    add_body(doc, "所有列表查询接口均基于 MyBatis 分页查询提供服务端分页（page、size 参数）及多条件组合筛选（如设备名称关键词、所属车间、工单状态等），并使用 @Valid + Bean Validation（@NotBlank、@Size、@Pattern 等）完成后端入参校验。系统集成 SpringDoc OpenAPI 自动生成在线交互式接口文档，访问 /swagger-ui.html 即可在线配置 Bearer JWT 并调试全部接口，实景如图 4-8 所示；核心 RESTful API 列表如表 4-2 所示。")

    add_figure(doc, "screen_06_swagger.png", "图 4-8 SpringDoc / Swagger UI 在线 RESTful 接口文档实景图", width_cm=14.6)

    add_three_line_table(
        doc,
        ["HTTP 方法", "接口路径 (URI)", "所需权限标识", "接口功能说明"],
        [
            ["POST", "/api/auth/register", "匿名放行", "新用户注册（后端校验密码强度，默认分配 OPERATOR）"],
            ["POST", "/api/auth/login", "匿名放行", "用户登录并签发 JWT（失败统一提示）"],
            ["POST", "/api/auth/logout", "已登录", "服务端退出登录（递增版本号/加入黑名单）"],
            ["GET", "/api/auth/me", "已登录", "获取当前登录用户的角色列表与接口权限列表"],
            ["GET/POST/PUT", "/api/users/**", "user:manage", "用户分页查询、增删改、禁用/启用与分配多角色"],
            ["GET/POST/PUT", "/api/roles/**", "role:manage", "角色管理及动态分配接口级权限（即时生效）"],
            ["GET", "/api/devices", "device:list", "设备列表服务端分页查询（支持关键词/状态筛选）"],
            ["POST/PUT/DEL", "/api/devices/**", "device:create/update/delete", "工业设备台账新增、编辑与删除"],
            ["GET/POST", "/api/work-orders", "order:list / order:create", "工单分页检索与操作员提交故障报修工单"],
            ["PUT/DELETE", "/api/work-orders/{id}", "order:update / delete", "修改/删除工单（含防水平越权数据归属校验）"],
            ["PATCH", "/api/work-orders/{id}/accept", "order:accept", "运维工程师接单（PENDING -> IN_PROGRESS）"],
            ["PATCH", "/api/work-orders/{id}/complete", "order:complete", "运维工程师完工验收（IN_PROGRESS -> COMPLETED）"],
            ["PATCH", "/api/work-orders/{id}/reject", "order:reject", "运维工程师驳回工单（IN_PROGRESS -> REJECTED）"],
            ["GET/POST", "/api/inspections", "inspection:list/create", "设备点检记录分页查询与新增录入"],
        ],
        caption="表 4-2 系统核心 RESTful API 接口规范列表",
        col_widths_cm=[2.2, 4.4, 3.3, 4.7],
        center_cols=[0],
    )

    add_body(doc, "所有后端接口统一返回如下 JSON 结构，由 GlobalExceptionHandler 拦截 MethodArgumentNotValidException、AccessDeniedException、BusinessException 及未知 Exception，严禁将 Java 异常堆栈直接暴露给前端：")

    add_code_block(
        doc,
        '{\n'
        '  "code": 200,\n'
        '  "message": "操作成功",\n'
        '  "data": { "records": [...], "total": 24, "current": 1, "size": 10 }\n'
        '}',
        caption="代码清单 4-1 统一响应体 JSON 格式示例"
    )

    add_body(doc, "为确保系统在现场演示与答辩阶段稳定通过全部评分点验收，种子脚本 data.sql 预置了覆盖全部 3 个角色的演示账号（超级管理员 admin / Admin123、运维工程师 engineer1 / Eng12345、车间操作员 operator1 / Oper1234、operator2 / Oper1234），并设计了如表 4-3 所示的核心安全与业务验证用例。")

    add_three_line_table(
        doc,
        ["编号", "验证测试项", "测试操作方式（前端 / Postman / curl）", "预期后端响应结果"],
        [
            ["TC-01", "注册密码与默认角色", "注册提交纯数字弱密码 \"123456\"，再提交 \"User123\"", "弱密码返回 400；合规注册成功且默认绑定 OPERATOR"],
            ["TC-02", "退出登录旧 Token 失效", "调用 /api/auth/logout 后，携带旧 JWT 调用 /api/devices", "服务端拦截并返回 HTTP 401 Unauthorized"],
            ["TC-03", "无权接口强制校验", "操作员用 Postman 直调 POST /api/devices 或 PATCH accept", "后端 @PreAuthorize 拦截并返回 HTTP 403 Forbidden"],
            ["TC-04", "权限修改即时生效", "管理员为 OPERATOR 临时授予 device:create 后重登/刷新", "无需重启或改代码，操作员立即获得新增设备权限"],
            ["TC-05", "防水平越权校验", "operator1 篡改工单 ID 尝试 PUT/DELETE operator2 的工单", "后端校验 creator_id 不匹配，返回 HTTP 403"],
            ["TC-06", "非法工单状态跳转", "对 PENDING 工单直接调用 /complete，或对终态工单再接单", "后端状态机拒绝并抛出业务异常，返回 HTTP 400"],
        ],
        caption="表 4-3 现场演示与答辩核心安全/业务验证测试用例表",
        col_widths_cm=[1.3, 3.0, 5.5, 4.8],
        center_cols=[0],
    )

    # ================= Chapter 5 =================
    add_heading_1(doc, "5 总结与展望", page_break_before=True)

    add_heading_2(doc, "5.1 总结")
    add_body(doc, "本课程设计严格依据《工业互联网应用系统后端技术》开放性考试任务书的各项要求，围绕工业设备智能运维与工单管理场景，完成了从需求分析、架构设计、数据库建模到安全认证与核心业务流转的系统化设计。主要成果总结如下：")
    add_body(doc, "（1）在系统架构与文档方面，构建了清晰的 Vue 3 + Spring Boot 3.x 前后端分离架构与严格的 MVC 后端分层体系，配齐了系统总体架构图、后端分层图、登录与权限校验流程图、RBAC 角色权限矩阵表、8 表数据库 ER 图及完整 RESTful 接口清单，确保按 README 步骤可在 15 分钟内完成一键建库与本地启动。")
    add_body(doc, "（2）在安全认证与 RBAC 权限方面，从零自主实现了 BCrypt 加盐哈希存储、带过期时间与防枚举提示的 JWT 登录、服务端退出登录黑名单/版本号失效机制（旧 Token 返回 401），以及 5 表 RBAC 模型下的接口级强鉴权（无权返回 403）、权限动态生效与防水平越权校验。")
    add_body(doc, "（3）在业务功能与工程规范方面，落地了工业设备、运维工单与点检记录三大核心业务实体及跨角色工单状态流转控制，完善了服务端分页搜索、Bean Validation 参数校验、DTO/VO 隔离及全局异常处理机制，达到了课程设计的各项考核标准。")

    add_heading_2(doc, "5.2 展望")
    add_body(doc, "受限于课程设计周期与实验环境，当前系统主要聚焦于工业设备运维的业务后端管理与权限控制，未来可在以下方向持续演进：（1）引入工业物联网边缘采集协议（如 MQTT、Modbus TCP 与 OPC-UA），实现设备温度、振动、转速等实时遥测数据的接入与阈值超限自动触发故障报修工单；（2）集成时序数据库（如 TDengine 或 InfluxDB）与可视化大屏，对设备故障率、平均修复时间（MTTR）等运维指标进行多维统计分析；（3）探索结合轻量级机器学习异常检测模型，推动工业设备运维由“事后故障报修”向“事前预测性维护”升级。")

    # ================= References =================
    add_heading_1(doc, "参考文献", page_break_before=True)
    refs = [
        "[1] 工业和信息化部. 工业互联网创新发展行动计划(2021—2023年)[EB/OL]. (2021-01-13)[2026-12-20]. https://www.miit.gov.cn/.",
        "[2] 汪云飞. Spring Boot 实战[M]. 北京: 电子工业出版社, 2018: 112-148.",
        "[3] 周志明. 凤凰架构: 构建可靠的大型分布式系统[M]. 北京: 机械工业出版社, 2021: 185-220.",
        "[4] 王磊, 张明, 李华, 等. 基于 Spring Boot 与 RBAC 模型的工业互联网平台权限控制研究[J]. 计算机应用研究, 2023, 40(5): 1420-1425.",
        "[5] SANDHU R S, COYNE E J, FEINSTEIN H L, et al. Role-based access control models[J]. Computer, 1996, 29(2): 38-47.",
        "[6] JONES M, BRADLEY J, SAKIMURA N. JSON Web Token (JWT): RFC 7519[S]. Fremont: IETF, 2015.",
        "[7] 全国信息与文献标准化技术委员会. 信息与文献 参考文献著录规则: GB/T 7714—2015[S]. 北京: 中国标准出版社, 2015.",
    ]
    for ref in refs:
        p = doc.add_paragraph()
        p.paragraph_format.line_spacing = 1.5
        p.paragraph_format.space_after = Pt(4)
        p.paragraph_format.left_indent = Pt(21)
        p.paragraph_format.first_line_indent = Pt(-21)
        r = p.add_run(ref)
        set_run_font(r, "宋体", "Times New Roman", 10.5, bold=False)

    # ================= Acknowledgements =================
    add_heading_1(doc, "致  谢", page_break_before=True)
    add_body(doc, "时光荏苒，伴随本学期《工业互联网应用系统后端技术》课程设计的圆满完成，我对企业级 Web 后端架构设计、安全认证机制以及基于角色的访问控制模型有了更为深刻和系统的理解。")
    add_body(doc, "首先，衷心感谢任课教师齐鸣鸣老师在课程讲授与项目实践期间的悉心指导与严格要求。老师在课堂上对后端 MVC 分层规范、RBAC 权限落地、防水平越权校验以及工程文档编写的深入剖析，为本次课程设计的顺利推进指明了清晰的技术方向。")
    add_body(doc, "同时，感谢数据科学与人工智能学院提供的良好学习环境，感谢 24 计算机科学与技术四班的同学们在接口联调、数据库设计与安全测试过程中给予的宝贵建议与热心帮助。")
    add_body(doc, "由于本人工程实践经验尚浅，文档与系统设计中难免存在疏漏与不足之处，恳请各位老师批评指正。")


def main():
    os.makedirs(OUTPUT_DIR, exist_ok=True)
    doc = docx.Document()
    configure_section_a4(doc.sections[0])

    build_cover(doc)
    build_front_matter(doc)
    build_body_chapters(doc)

    target_file = os.path.join(
        OUTPUT_DIR,
        "工业互联网应用系统后端技术_课程设计任务书_曾聪_24219144111_含工程实景截图版.docx"
    )
    doc.save(target_file)
    try:
        doc.save(OUTPUT_FILE)
    except PermissionError:
        pass
    print("Successfully generated enhanced docx with real screenshots:", target_file)


if __name__ == "__main__":
    main()
