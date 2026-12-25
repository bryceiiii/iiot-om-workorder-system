import os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

OUT_DIR = r"C:\Users\Administrator\.gemini\antigravity\scratch\industrial-internet-course-design\figures"
os.makedirs(OUT_DIR, exist_ok=True)

# Configure Chinese font globally
plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False


def draw_box(ax, x, y, w, h, text, fc="#F0F4F8", ec="#2B6CB0", lw=1.6,
             fontsize=10, text_color="#1A202C", bold=False, radius=0.02, zorder=3,
             va="center", ha="center"):
    box = FancyBboxPatch(
        (x, y), w, h,
        boxstyle=f"round,pad=0.008,rounding_size={radius}",
        facecolor=fc, edgecolor=ec, linewidth=lw, zorder=zorder
    )
    ax.add_patch(box)
    ax.text(
        x + w / 2, y + h / 2, text,
        ha=ha, va=va, fontsize=fontsize, color=text_color,
        fontweight="bold" if bold else "normal", zorder=zorder + 1,
        linespacing=1.35
    )
    return box


def draw_arrow(ax, x1, y1, x2, y2, color="#4A5568", lw=1.5, ls="-",
               style="-|>", rad=0.0, label="", lx=None, ly=None,
               label_color="#2D3748", fontsize=8.5, zorder=4):
    arrow = FancyArrowPatch(
        (x1, y1), (x2, y2),
        arrowstyle=style,
        connectionstyle=f"arc3,rad={rad}",
        color=color, linewidth=lw, linestyle=ls,
        mutation_scale=13, zorder=zorder
    )
    ax.add_patch(arrow)
    if label:
        tx = (x1 + x2) / 2 if lx is None else lx
        ty = (y1 + y2) / 2 if ly is None else ly
        ax.text(
            tx, ty, label, ha="center", va="center",
            fontsize=fontsize, color=label_color, zorder=zorder + 2,
            bbox=dict(boxstyle="round,pad=0.18", fc="white", ec="none", alpha=0.88)
        )


def fig_2_1_user_roles():
    """图 2-1 目标用户及角色需求分析图（参考模板第8页思维导图风格）"""
    fig, ax = plt.subplots(figsize=(10.5, 5.4), dpi=300)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 5.4)
    ax.axis("off")

    # Root node
    draw_box(ax, 0.3, 2.2, 2.1, 1.0, "目标用户\n与核心角色",
             fc="#1A365D", ec="#1A365D", text_color="white", fontsize=12.5, bold=True, radius=0.12)

    roles = [
        {
            "name": "超级管理员\n(ADMIN)",
            "y": 4.05,
            "fc": "#E53E3E", "leaf_fc": "#FFF5F5", "leaf_ec": "#FEB2B2", "line": "#E53E3E",
            "items": [
                "用户管理：账号增删改查、禁用/启用、多角色分配",
                "角色与权限：角色 CRUD、接口级权限动态配置与即时生效",
                "系统全局监管：全量设备与工单审计、演示数据维护"
            ]
        },
        {
            "name": "运维工程师\n(ENGINEER)",
            "y": 2.30,
            "fc": "#DD6B20", "leaf_fc": "#FFFAF0", "leaf_ec": "#FBD38D", "line": "#DD6B20",
            "items": [
                "工业设备台账：设备录入、信息更新、状态维护与条件检索",
                "运维工单处理：接单(IN_PROGRESS)、完成验收或驳回工单",
                "设备点检记录：录入周期点检结果、关联设备历史维护台账"
            ]
        },
        {
            "name": "车间操作员\n(OPERATOR)",
            "y": 0.55,
            "fc": "#2B6CB0", "leaf_fc": "#EBF8FF", "leaf_ec": "#90CDF4", "line": "#2B6CB0",
            "items": [
                "基础认证与查询：账号注册(默认角色)、设备状态只读查看",
                "故障报修提交：创建运维工单(PENDING)、服务端分页查询",
                "本人数据管理：仅允许修改/删除本人待处理工单(防水平越权)"
            ]
        }
    ]

    for r in roles:
        ry = r["y"]
        draw_box(ax, 3.1, ry, 1.7, 0.82, r["name"],
                 fc=r["fc"], ec=r["fc"], text_color="white", fontsize=10.5, bold=True, radius=0.10)
        # Curve from root to role
        ax.plot([2.42, 2.75, 2.75, 3.08], [2.7, 2.7, ry + 0.41, ry + 0.41],
                color=r["line"], lw=2.0, zorder=2)

        # Leaves
        base_y = ry + 0.72
        for idx, item in enumerate(r["items"]):
            ly = base_y - idx * 0.46 - 0.16
            draw_box(ax, 5.35, ly, 4.45, 0.36, item,
                     fc=r["leaf_fc"], ec=r["leaf_ec"], lw=1.2,
                     text_color="#2D3748", fontsize=8.8, radius=0.06)
            ax.plot([4.82, 5.08, 5.08, 5.33], [ry + 0.41, ry + 0.41, ly + 0.18, ly + 0.18],
                    color=r["line"], lw=1.4, zorder=2)

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_2_1_user_roles.png"), dpi=300, bbox_inches="tight")
    plt.close()


def fig_3_1_system_arch():
    """图 3-1 系统总体架构图"""
    fig, ax = plt.subplots(figsize=(11, 5.6), dpi=300)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 5.6)
    ax.axis("off")

    # Background bands
    bands = [
        (0.2, 0.4, 2.0, 4.8, "#EDF2F7", "#CBD5E0", "客户端与前端展示层"),
        (2.6, 0.4, 5.2, 4.8, "#EBF8FF", "#90CDF4", "Spring Boot 3.x 后端服务层 (RESTful API)"),
        (8.2, 0.4, 2.6, 4.8, "#F0FFF4", "#9AE6B4", "数据存储与外部支撑"),
    ]
    for x, y, w, h, fc, ec, title in bands:
        box = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.05,rounding_size=0.12",
                             fc=fc, ec=ec, lw=1.4, zorder=1)
        ax.add_patch(box)
        ax.text(x + w / 2, y + h - 0.25, title, ha="center", va="center",
                fontsize=10.5, fontweight="bold", color="#2D3748", zorder=2)

    # Left: Browser & Vue 3
    draw_box(ax, 0.4, 3.3, 1.6, 1.2, "Web 浏览器\n(Chrome / Edge)\n\nPostman / curl\n接口验权测试",
             fc="white", ec="#4A5568", fontsize=9, radius=0.08)
    draw_box(ax, 0.4, 1.0, 1.6, 1.6, "Vue 3 前端应用\n(Vite + Axios)\n\n登录/注册页\n设备/工单演示\nRBAC管理界面",
             fc="#42B883", ec="#2F855A", text_color="white", fontsize=9, bold=True, radius=0.08)
    draw_arrow(ax, 1.2, 3.28, 1.2, 2.65, color="#2D3748", style="<->")

    # Middle: Spring Boot
    draw_box(ax, 2.85, 3.85, 4.7, 0.8,
             "Spring Security 安全过滤器链\nCORS 跨域配置  |  JwtAuthenticationFilter (401)  |  @PreAuthorize (403)",
             fc="#FED7D7", ec="#C53030", fontsize=8.8, bold=True, radius=0.08)

    draw_box(ax, 2.85, 2.75, 4.7, 0.82,
             "Controller 接口层 (RESTful + @Valid 参数校验 + DTO/VO 转换)\nAuth | User | Role | Device | WorkOrder | Inspection Controller",
             fc="#FEFCBF", ec="#B7791F", fontsize=8.0, radius=0.08)

    draw_box(ax, 2.85, 1.65, 4.7, 0.82,
             "Service 业务逻辑层 (事务控制 + 跨角色状态机 + 防水平越权校验)\nBCrypt 密码加密  |  工单状态流转校验  |  GlobalExceptionHandler 全局异常处理",
             fc="#C6F6D5", ec="#2F855A", fontsize=8.3, radius=0.08)

    draw_box(ax, 2.85, 0.65, 4.7, 0.72,
             "Mapper / Repository 数据访问层 (MyBatis-Plus + 服务端分页插件)\nRBAC 5表 Mapper  |  设备/工单/点检 业务表 Mapper",
             fc="#BEE3F8", ec="#2B6CB0", fontsize=8.5, radius=0.08)

    # Arrows inside Spring Boot
    draw_arrow(ax, 5.2, 3.83, 5.2, 3.60, color="#2D3748")
    draw_arrow(ax, 5.2, 2.73, 5.2, 2.50, color="#2D3748")
    draw_arrow(ax, 5.2, 1.63, 5.2, 1.40, color="#2D3748")

    # Arrow from Vue/Browser to Spring Boot
    draw_arrow(ax, 2.02, 1.9, 2.82, 4.15, color="#2B6CB0", lw=1.8, label="HTTP/JSON\nBearer", lx=2.30, ly=2.55, fontsize=7.6)
    draw_arrow(ax, 2.02, 4.05, 2.82, 4.25, color="#C53030", lw=1.4, ls="--", label="直调验证", lx=2.42, ly=4.42, fontsize=7.5)

    # Right: DB, Redis, External
    draw_box(ax, 8.45, 3.35, 2.1, 1.25, "MySQL 8.0 数据库\n(持久化存储)\n\nRBAC 5 张核心表\n业务 3 张核心表\nschema.sql / data.sql",
             fc="#2B6CB0", ec="#1A365D", text_color="white", fontsize=8.6, bold=True, radius=0.1)
    draw_box(ax, 8.45, 1.95, 2.1, 1.05, "Redis 缓存 (可选)\n\nJWT 退出黑名单\n用户权限缓存\n(TTL 与 Token 同步)",
             fc="#C53030", ec="#742A2A", text_color="white", fontsize=8.6, bold=True, radius=0.1)
    draw_box(ax, 8.45, 0.65, 2.1, 1.0, "外部开发与文档服务\n\nSpringDoc / Swagger UI\nGitHub / GitLab 仓库",
             fc="white", ec="#4A5568", fontsize=8.5, radius=0.08)

    # Arrows to right
    draw_arrow(ax, 7.58, 1.0, 8.42, 3.7, color="#2B6CB0", lw=1.6, style="<->", label="JDBC/SQL", lx=7.98, ly=2.65, fontsize=7.8)
    draw_arrow(ax, 7.58, 4.15, 8.42, 2.55, color="#C53030", lw=1.5, style="<->", label="黑名单校验", lx=8.0, ly=3.55, fontsize=7.5)
    draw_arrow(ax, 7.58, 3.05, 8.42, 1.15, color="#4A5568", lw=1.2, ls=":")

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_3_1_system_arch.png"), dpi=300, bbox_inches="tight")
    plt.close()


def fig_3_2_backend_layers():
    """图 3-2 后端 MVC 分层架构与包结构图"""
    fig, ax = plt.subplots(figsize=(10.5, 5.2), dpi=300)
    ax.set_xlim(0, 10.5)
    ax.set_ylim(0, 5.2)
    ax.axis("off")

    # Left cross-cutting concerns
    draw_box(ax, 0.3, 0.45, 2.3, 4.3,
             "横切关注点与公共基础设施\n\n"
             "• security/\n  SecurityConfig\n  JwtTokenProvider\n  JwtAuthFilter\n\n"
             "• common/\n  Result<T> 统一响应\n  GlobalExceptionHandler\n  ErrorCode 枚举\n\n"
             "• config/\n  MyBatisPlusConfig\n  SwaggerConfig",
             fc="#EDF2F7", ec="#4A5568", fontsize=8.6, radius=0.1, ha="center")

    # Right 4 layers
    layers = [
        (3.1, 3.75, 7.1, 1.0, "#EBF8FF", "#2B6CB0",
         "接口层 (controller/ + dto/ + vo/)",
         "仅负责路由映射、@Valid 请求参数校验、调用 Service 并封装 Result<VO> 返回；严禁直接返回 Entity"),
        (3.1, 2.45, 7.1, 1.0, "#F0FFF4", "#2F855A",
         "业务逻辑层 (service/ + service/impl/)",
         "核心业务编排、BCrypt 加密与登录认证、RBAC 权限动态加载、工单状态机流转校验、防水平越权数据归属校验"),
        (3.1, 1.15, 7.1, 1.0, "#FFFAF0", "#C05621",
         "数据访问层 (mapper/ + entity/)",
         "基于 MyBatis-Plus BaseMapper 与自定义联表 SQL 查询角色/权限，结合分页插件执行服务端物理分页"),
        (3.1, 0.25, 7.1, 0.62, "#FAF5FF", "#6B46C1",
         "持久化数据库 (MySQL 8.0) & 脚本 (resources/db/schema.sql, data.sql)",
         "8 张规范化表结构 + 外键/唯一约束 + 种子演示账号，支持一键初始化"),
    ]

    for x, y, w, h, fc, ec, title, desc in layers:
        draw_box(ax, x, y, w, h, f"{title}\n{desc}", fc=fc, ec=ec, fontsize=8.8, radius=0.08)

    # Vertical arrows
    draw_arrow(ax, 6.65, 3.73, 6.65, 3.48, color="#2D3748", lw=1.8, label="DTO", lx=7.1, ly=3.61, fontsize=8)
    draw_arrow(ax, 6.65, 2.43, 6.65, 2.18, color="#2D3748", lw=1.8, label="Entity", lx=7.15, ly=2.31, fontsize=8)
    draw_arrow(ax, 6.65, 1.13, 6.65, 0.90, color="#2D3748", lw=1.8, label="SQL", lx=7.1, ly=1.01, fontsize=8)

    # Cross-cutting arrows
    for ty in [4.25, 2.95, 1.65]:
        draw_arrow(ax, 2.63, ty, 3.07, ty, color="#718096", lw=1.4, ls="--")

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_3_2_backend_layers.png"), dpi=300, bbox_inches="tight")
    plt.close()


def draw_entity_table(ax, x, y, w, title, fields, header_fc="#2B6CB0", body_fc="white"):
    row_h = 0.25
    header_h = 0.34
    total_h = header_h + len(fields) * row_h
    # Body box
    rect = patches.Rectangle((x, y), w, total_h, facecolor=body_fc, edgecolor=header_fc, lw=1.4, zorder=3)
    ax.add_patch(rect)
    # Header box
    hrect = patches.Rectangle((x, y + total_h - header_h), w, header_h, facecolor=header_fc, edgecolor=header_fc, lw=1.4, zorder=4)
    ax.add_patch(hrect)
    ax.text(x + w / 2, y + total_h - header_h / 2, title, ha="center", va="center",
            fontsize=8.6, fontweight="bold", color="white", zorder=5)
    # Fields
    for idx, f in enumerate(fields):
        fy = y + total_h - header_h - (idx + 0.5) * row_h
        ax.text(x + 0.08, fy, f, ha="left", va="center", fontsize=7.6, color="#1A202C", zorder=5)
    return x, y, w, total_h


def fig_3_3_er_diagram():
    """图 3-3 数据库核心 ER 图（8张表）"""
    fig, ax = plt.subplots(figsize=(11.5, 6.4), dpi=300)
    ax.set_xlim(0, 11.5)
    ax.set_ylim(0, 6.4)
    ax.axis("off")

    # Section labels
    ax.text(3.1, 6.18, "RBAC 权限管理核心区（5 张表）", ha="center", va="center",
            fontsize=11, fontweight="bold", color="#2B6CB0")
    ax.text(8.9, 6.18, "工业设备智能运维业务区（3 张表）", ha="center", va="center",
            fontsize=11, fontweight="bold", color="#2F855A")

    # Dashed divider
    ax.plot([6.25, 6.25], [0.2, 6.0], color="#A0AEC0", lw=1.2, ls="--")

    # RBAC 5 tables
    draw_entity_table(ax, 0.25, 3.65, 2.25, "sys_user (用户表)", [
        "PK  id (BIGINT)",
        "UQ  username (VARCHAR)",
        "    password_hash (BCrypt)",
        "    status (TINYINT)",
        "    token_version (INT)",
        "    created_at / updated_at"
    ], header_fc="#2B6CB0")

    draw_entity_table(ax, 3.15, 4.15, 2.4, "sys_user_role (用户-角色)", [
        "PK  id (BIGINT)",
        "FK  user_id -> sys_user",
        "FK  role_id -> sys_role",
        "UQ  (user_id, role_id)"
    ], header_fc="#4A5568")

    draw_entity_table(ax, 0.25, 0.65, 2.25, "sys_role (角色表)", [
        "PK  id (BIGINT)",
        "UQ  role_code (VARCHAR)",
        "    role_name (VARCHAR)",
        "    description (VARCHAR)",
        "    created_at / updated_at"
    ], header_fc="#2B6CB0")

    draw_entity_table(ax, 3.15, 1.95, 2.4, "sys_role_permission", [
        "PK  id (BIGINT)",
        "FK  role_id -> sys_role",
        "FK  perm_id -> sys_permission",
        "UQ  (role_id, perm_id)"
    ], header_fc="#4A5568")

    draw_entity_table(ax, 3.15, 0.25, 2.4, "sys_permission (权限表)", [
        "PK  id (BIGINT)",
        "UQ  perm_code (VARCHAR)",
        "    perm_name (VARCHAR)",
        "    api_pattern (VARCHAR)"
    ], header_fc="#2B6CB0")

    # Business 3 tables
    draw_entity_table(ax, 6.6, 3.65, 2.25, "biz_device (工业设备表)", [
        "PK  id (BIGINT)",
        "UQ  device_code (VARCHAR)",
        "    device_name (VARCHAR)",
        "    workshop (VARCHAR)",
        "    status (RUNNING/FAULT)",
        "    created_at / updated_at"
    ], header_fc="#2F855A")

    draw_entity_table(ax, 9.1, 2.75, 2.25, "biz_work_order (运维工单)", [
        "PK  id (BIGINT)",
        "UQ  order_no (VARCHAR)",
        "FK  device_id -> biz_device",
        "FK  creator_id -> sys_user",
        "FK  assignee_id -> sys_user",
        "    status (状态流转)",
        "    fault_desc / remark",
        "    created_at / updated_at"
    ], header_fc="#C05621")

    draw_entity_table(ax, 6.6, 0.45, 2.35, "biz_inspection_log (点检记录)", [
        "PK  id (BIGINT)",
        "FK  device_id -> biz_device",
        "FK  inspector_id -> sys_user",
        "    result (NORMAL/ABNORMAL)",
        "    detail (TEXT)",
        "    created_at / updated_at"
    ], header_fc="#2F855A")

    # Relationship lines
    # sys_user 1:N sys_user_role
    draw_arrow(ax, 2.52, 4.75, 3.12, 4.75, color="#2B6CB0", style="-|>", label="1:N", lx=2.82, ly=4.95, fontsize=7.8)
    # sys_role 1:N sys_user_role (routed cleanly through middle gap x=2.82)
    ax.plot([2.52, 2.82, 2.82], [2.15, 2.15, 4.35], color="#2B6CB0", lw=1.5, zorder=2)
    draw_arrow(ax, 2.82, 4.35, 3.12, 4.35, color="#2B6CB0", style="-|>", label="1:N", lx=2.82, ly=3.25, fontsize=7.8)
    # sys_role 1:N sys_role_permission
    draw_arrow(ax, 2.52, 1.65, 3.12, 2.45, color="#2B6CB0", style="-|>", label="1:N", lx=2.82, ly=1.82, fontsize=7.8)
    # sys_permission 1:N sys_role_permission
    draw_arrow(ax, 4.35, 1.60, 4.35, 1.93, color="#2B6CB0", style="-|>", label="1:N", lx=4.68, ly=1.76, fontsize=7.8)

    # biz_device 1:N biz_work_order
    draw_arrow(ax, 8.87, 4.45, 9.08, 4.45, color="#2F855A", style="-|>", label="1:N", lx=8.98, ly=4.72, fontsize=7.8)
    # biz_device 1:N biz_inspection_log
    draw_arrow(ax, 7.72, 3.63, 7.72, 2.30, color="#2F855A", style="-|>", label="1:N", lx=8.02, ly=2.98, fontsize=7.8)

    # Cross-zone FK references from sys_user (routed cleanly around boxes)
    draw_arrow(ax, 2.52, 5.45, 9.5, 5.12, color="#DD6B20", lw=1.3, ls="--", rad=-0.10,
               label="creator_id / assignee_id (1:N)", lx=6.25, ly=5.72, label_color="#C05621", fontsize=7.8)
    # sys_user -> biz_inspection_log via clean corridor between y=3.55 and x=5.88
    ax.plot([2.52, 5.88, 5.88], [3.85, 3.85, 1.35], color="#319795", lw=1.3, ls="--", zorder=2)
    draw_arrow(ax, 5.88, 1.35, 6.58, 1.35, color="#319795", lw=1.3, ls="--",
               label="inspector_id (1:N)", lx=5.88, ly=2.95, label_color="#285E61", fontsize=7.6)

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_3_3_er_diagram.png"), dpi=300, bbox_inches="tight")
    plt.close()


def fig_4_1_auth_flow():
    """图 4-1 登录认证、携带 Token 到接口权限校验完整流程图"""
    fig, ax = plt.subplots(figsize=(11, 5.6), dpi=300)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 5.6)
    ax.axis("off")

    # Top flow: Login -> JWT
    draw_box(ax, 0.3, 4.25, 1.8, 0.95, "1. 用户登录\nPOST /api/auth/login\n(用户名+密码)",
             fc="#EBF8FF", ec="#2B6CB0", fontsize=8.5, bold=True, radius=0.08)
    draw_box(ax, 2.65, 4.25, 2.2, 0.95, "2. 密码与状态校验\nBCryptPasswordEncoder\n失败统一提示(防枚举)",
             fc="#FEFCBF", ec="#B7791F", fontsize=8.3, radius=0.08)
    draw_box(ax, 5.45, 4.25, 2.35, 0.95, "3. 签发 JWT Token\n含 userId / tokenVersion / exp\n返回 Token 与角色权限列表",
             fc="#C6F6D5", ec="#2F855A", fontsize=8.3, radius=0.08)
    draw_box(ax, 8.45, 4.25, 2.25, 0.95, "退出登录\nPOST /api/auth/logout\n加入黑名单/递增版本号",
             fc="#EDF2F7", ec="#4A5568", fontsize=8.3, radius=0.08)

    draw_arrow(ax, 2.12, 4.72, 2.62, 4.72)
    draw_arrow(ax, 4.88, 4.72, 5.42, 4.72, label="通过", lx=5.15, ly=4.95, fontsize=7.8)
    draw_arrow(ax, 7.82, 4.72, 8.42, 4.72, ls="--", label="主动注销", lx=8.12, ly=4.95, fontsize=7.6)

    # Bottom flow: Request with Token -> Filter -> PreAuthorize -> Ownership -> Response
    draw_box(ax, 0.3, 2.2, 1.9, 1.05, "4. 携带凭证请求业务\nAuthorization:\nBearer <JWT>",
             fc="#EBF8FF", ec="#2B6CB0", fontsize=8.5, bold=True, radius=0.08)
    draw_box(ax, 2.75, 2.2, 2.25, 1.05, "5. JwtAuthFilter 校验\n验签 + 过期时间 +\n黑名单 / tokenVersion",
             fc="#FED7D7", ec="#C53030", fontsize=8.3, bold=True, radius=0.08)
    draw_box(ax, 5.55, 2.2, 2.35, 1.05, "6. RBAC 权限实时校验\n查库加载最新角色权限\n@PreAuthorize 接口鉴权",
             fc="#FEEBC8", ec="#C05621", fontsize=8.3, bold=True, radius=0.08)
    draw_box(ax, 8.45, 2.2, 2.25, 1.05, "7. 业务与归属校验\n防水平越权(creator_id)\n状态机校验 -> 返回 VO",
             fc="#C6F6D5", ec="#2F855A", fontsize=8.3, bold=True, radius=0.08)

    # Error boxes at bottom
    draw_box(ax, 2.75, 0.45, 2.25, 0.9, "拦截并返回 HTTP 401\nUnauthorized\n(无效/过期/已退出 Token)",
             fc="#FFF5F5", ec="#E53E3E", text_color="#C53030", fontsize=8.3, bold=True, radius=0.08)
    draw_box(ax, 5.55, 0.45, 2.35, 0.9, "拦截并返回 HTTP 403\nForbidden\n(无该接口操作权限)",
             fc="#FFF5F5", ec="#E53E3E", text_color="#C53030", fontsize=8.3, bold=True, radius=0.08)
    draw_box(ax, 8.45, 0.45, 2.25, 0.9, "拦截并返回 403 / 400\n禁止越权操作他人数据\n或拒绝非法状态跳转",
             fc="#FFF5F5", ec="#DD6B20", text_color="#9C4221", fontsize=8.3, bold=True, radius=0.08)

    # Connect step 3 to step 4
    draw_arrow(ax, 6.62, 4.23, 1.25, 3.28, color="#2B6CB0", lw=1.4, ls="--",
               label="前端保存 Token 并在后续请求 Header 携带", lx=3.95, ly=3.75, fontsize=8)
    draw_arrow(ax, 2.22, 2.72, 2.72, 2.72)
    draw_arrow(ax, 5.02, 2.72, 5.52, 2.72, label="合法", lx=5.27, ly=2.95, fontsize=7.8)
    draw_arrow(ax, 7.92, 2.72, 8.42, 2.72, label="放行", lx=8.17, ly=2.95, fontsize=7.8)

    # Failure arrows
    draw_arrow(ax, 3.87, 2.18, 3.87, 1.38, color="#E53E3E", label="失效/未登录", lx=4.35, ly=1.78, label_color="#C53030", fontsize=7.8)
    draw_arrow(ax, 6.72, 2.18, 6.72, 1.38, color="#E53E3E", label="无权限", lx=7.12, ly=1.78, label_color="#C53030", fontsize=7.8)
    draw_arrow(ax, 9.57, 2.18, 9.57, 1.38, color="#DD6B20", label="越权/非法", lx=10.05, ly=1.78, label_color="#9C4221", fontsize=7.8)

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_4_1_auth_flow.png"), dpi=300, bbox_inches="tight")
    plt.close()


def fig_4_2_workorder_fsm():
    """图 4-2 工业设备运维工单跨角色状态流转图"""
    fig, ax = plt.subplots(figsize=(10.5, 4.6), dpi=300)
    ax.set_xlim(0, 10.5)
    ax.set_ylim(0, 4.6)
    ax.axis("off")

    # Start circle
    start = patches.Circle((0.65, 2.45), 0.22, facecolor="#2D3748", edgecolor="#2D3748", zorder=4)
    ax.add_patch(start)
    ax.text(0.65, 1.98, "开始", ha="center", va="center", fontsize=8.8, color="#2D3748")

    # States
    draw_box(ax, 1.75, 1.9, 2.1, 1.1, "PENDING\n(待接单)\n\n操作员可修改/删除本人单",
             fc="#EBF8FF", ec="#2B6CB0", lw=2.0, fontsize=9, bold=True, radius=0.14)
    draw_box(ax, 4.75, 1.9, 2.1, 1.1, "IN_PROGRESS\n(维修处理中)\n\n锁定工单，禁止操作员删改",
             fc="#FEFCBF", ec="#B7791F", lw=2.0, fontsize=9, bold=True, radius=0.14)
    draw_box(ax, 8.0, 3.15, 2.15, 1.0, "COMPLETED\n(已完成验收)\n终态：设备恢复 RUNNING",
             fc="#C6F6D5", ec="#2F855A", lw=2.0, fontsize=9, bold=True, radius=0.14)
    draw_box(ax, 8.0, 0.75, 2.15, 1.0, "REJECTED\n(已驳回)\n终态：记录驳回原因",
             fc="#FED7D7", ec="#C53030", lw=2.0, fontsize=9, bold=True, radius=0.14)

    # Valid transitions
    draw_arrow(ax, 0.89, 2.45, 1.72, 2.45, color="#2B6CB0", lw=1.8,
               label="操作员提交\norder:create", lx=1.28, ly=2.92, label_color="#2B6CB0", fontsize=7.8)
    draw_arrow(ax, 3.88, 2.45, 4.72, 2.45, color="#B7791F", lw=1.8,
               label="工程师接单\norder:accept", lx=4.3, ly=2.92, label_color="#975A16", fontsize=7.8)
    draw_arrow(ax, 6.88, 2.65, 7.98, 3.55, color="#2F855A", lw=1.8,
               label="工程师完工\norder:complete", lx=7.35, ly=3.45, label_color="#22543D", fontsize=7.8)
    draw_arrow(ax, 6.88, 2.25, 7.98, 1.35, color="#C53030", lw=1.8,
               label="工程师驳回\norder:reject", lx=7.35, ly=1.45, label_color="#9B2C2C", fontsize=7.8)

    # Illegal transition arrows (dashed red)
    draw_arrow(ax, 2.8, 3.05, 8.95, 4.2, color="#E53E3E", lw=1.4, ls="--", rad=-0.22,
               label="× 非法跳转：未接单直接完成 (后端拒绝并抛出 400 异常)", lx=5.8, ly=4.3, label_color="#C53030", fontsize=8.2)
    draw_arrow(ax, 8.8, 0.72, 2.8, 1.85, color="#E53E3E", lw=1.4, ls="--", rad=-0.18,
               label="× 非法跳转：终态工单禁止逆向修改或重复流转 (后端拒绝)", lx=5.5, ly=0.38, label_color="#C53030", fontsize=8.2)

    plt.tight_layout(pad=0.2)
    plt.savefig(os.path.join(OUT_DIR, "fig_4_2_workorder_fsm.png"), dpi=300, bbox_inches="tight")
    plt.close()


if __name__ == "__main__":
    fig_2_1_user_roles()
    fig_3_1_system_arch()
    fig_3_2_backend_layers()
    fig_3_3_er_diagram()
    fig_4_1_auth_flow()
    fig_4_2_workorder_fsm()
    print("All 6 figures generated successfully in:", OUT_DIR)
