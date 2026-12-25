# 工业设备智能运维与工单管理系统

> 温州理工学院《工业互联网应用系统后端技术》课程开放性考核（课程设计）项目  
> 前后端分离（Vue 3 + Spring Boot 3.4）· 持久化数据库（SQLite 9 表）· 完整 JWT 登录与退出失效 · 5 表 RBAC 细粒度权限控制 · 跨角色工单状态流转

---

## 1. 项目简介

- **题目名称**：基于 Spring Boot 3 与 Vue 3 的工业设备智能运维与工单管理系统
- **解决的问题**：针对制造企业生产车间设备台账分散、故障报修依赖人工口头/纸质传递、维修进度不可追溯、缺乏细粒度权限隔离与防越权校验等痛点，构建一套具备严格 RBAC 权限管理、完整认证安全闭环与跨角色工单状态流转的工业设备运维后端应用系统。
- **目标用户**：
  - **超级管理员（ADMIN）**：系统运维与安全管理员，负责用户管理、多角色分配及接口级权限动态配置；
  - **运维工程师（ENGINEER）**：设备维保技术人员，负责维护工业设备台账、接单处理报修工单、完工验收/驳回及录入设备点检记录；
  - **车间操作员（OPERATOR）**：一线产线操作人员（新注册默认角色），负责查看设备状态、提交故障报修工单及管理本人待接单工单。

---

## 2. 信息表

| 姓名 | 学号 | 班级 / 学院 | 负责模块 | 主要文件 / 目录 |
| :--- | :--- | :--- | :--- | :--- |
| 曾聪 | 24219144111 | 24计算机科学与技术四班 / 数据科学与人工智能学院 | 需求分析、数据库建模、JWT 认证、RBAC 权限控制、设备/工单/点检后端业务、Vue 3 演示端与文档 | `backend/`、`frontend/`、`docs/`、`figures/`、`README.md` |

---

## 3. 技术栈

| 层次 | 框架 / 组件 | 版本号 | 说明 |
| :--- | :--- | :--- | :--- |
| 运行环境 | JDK | 17+（编译目标 Java 17） | Spring Boot 3 要求 Java 17 及以上 |
| 后端框架 | Spring Boot | 3.4.5 | 严格 MVC 分层架构，独立自主编写 |
| 安全鉴权 | Spring Security + JJWT | Spring Security 6.4 / JJWT 0.12.6 | BCrypt 加盐哈希、无状态 JWT、`@PreAuthorize` 强鉴权 |
| ORM 框架 | MyBatis Spring Boot Starter | 3.0.4 | 清晰 SQL 控制与服务端物理分页 |
| 参数校验 | Jakarta Bean Validation | Spring Boot Validation | `@Valid` + `@NotBlank`/`@Pattern` 后端参数校验 |
| 持久化数据库 | SQLite (`sqlite-jdbc`) | 3.47.1.0 | 零配置持久化文件库 `backend/data/iiot_om.db`，附一键建库脚本 |
| 凭证失效机制 | 持久化黑名单表 + `token_version` | `sys_token_blacklist` | 服务端使退出后的旧 JWT 立即失效返回 HTTP 401（无需额外安装 Redis） |
| 接口文档 | SpringDoc OpenAPI (Swagger UI) | 2.8.6 | 自动生成交互式接口文档 `/swagger-ui.html` |
| 前端演示 | Vue 3 + Vite + Axios | Vue 3.5.13 / Vite 6.0.7 / Axios 1.7.9 | 前后端分离演示控制台 |
| 版本管理 | Git + GitHub | — | 完整代码与文档托管于 GitHub 公开仓库 |

---

## 4. 系统架构

### 4.1 系统总体架构图

![系统总体架构图](figures/fig_3_1_system_arch.png)

### 4.2 后端 MVC 分层与包结构说明

![后端 MVC 分层架构图](figures/fig_3_2_backend_layers.png)

```text
backend/src/main/java/com/wzut/iiot/
├── IiotOmApplication.java        # 启动入口，自动创建 ./data 持久化目录
├── common/                       # 统一响应体 Result<T>、PageResult<T>、BusinessException、GlobalExceptionHandler
├── config/                       # OpenApiConfig (Swagger)、SeedPasswordInitializer (BCrypt 种子密码初始化)
├── security/                     # SecurityConfig、JwtTokenProvider、JwtAuthenticationFilter、LoginUser
├── controller/                   # 接口层：仅做入参接收、@Valid 校验与 Result<VO> 返回
│   ├── AuthController.java       # 注册 / 登录 / 退出 / 当前用户权限
│   ├── UserController.java       # RBAC 用户管理（CRUD、启禁用、分配多角色）
│   ├── RoleController.java       # RBAC 角色与权限管理（动态分配权限即时生效）
│   ├── DeviceController.java     # 工业设备台账 CRUD + 分页筛选
│   ├── WorkOrderController.java  # 运维工单 CRUD + 跨角色状态流转 + 防水平越权
│   └── InspectionController.java # 设备点检记录 CRUD + 分页筛选
├── service/                      # 业务层：核心逻辑、事务控制、状态机校验、防水平越权校验
├── mapper/                       # 数据层：MyBatis 持久化接口与联表/分页 SQL
├── entity/                       # 数据库实体（严禁直接返回前端）
├── dto/                          # 请求入参 DTO（含 Bean Validation 注解）
└── vo/                           # 响应视图 VO（完全剥离 passwordHash 等敏感字段）
```

### 4.3 登录认证、携带 Token 到接口权限校验完整流程图

![登录认证与权限校验流程图](figures/fig_4_1_auth_flow.png)

---

## 5. RBAC 权限设计

### 5.1 角色列表

| 角色 ID | 角色编码 | 角色名称 | 职责定位 |
| :---: | :--- | :--- | :--- |
| 1 | `ADMIN` | 超级管理员 | 用户与角色全生命周期管理、接口级权限动态配置、全量业务监管 |
| 2 | `ENGINEER` | 运维工程师 | 工业设备台账维护、工单接单/完工验收/驳回流转、设备点检录入 |
| 3 | `OPERATOR` | 车间操作员 | 新用户注册默认角色；只读设备与点检、提交故障报修工单及管理本人待接单工单 |

### 5.2 「角色 × 权限」矩阵表

| 模块 | 权限标识 (`perm_code`) | 对应操作 | `ADMIN` | `ENGINEER` | `OPERATOR` |
| :--- | :--- | :--- | :---: | :---: | :---: |
| 用户管理 | `user:list` / `user:manage` | 分页查用户、增删改、启禁用、分配多角色 | ✅ | ❌ | ❌ |
| 角色管理 | `role:list` / `role:manage` | 角色增删改查、动态分配权限（即时生效） | ✅ | ❌ | ❌ |
| 设备台账 | `device:list` | 分页与多条件检索工业设备 | ✅ | ✅ | ✅ |
| 设备台账 | `device:create` / `device:update` | 新增 / 编辑工业设备台账 | ✅ | ✅ | ❌ |
| 设备台账 | `device:delete` | 删除工业设备 | ✅ | ❌ | ❌ |
| 运维工单 | `order:list` / `order:create` | 分页检索工单、提交故障报修工单 | ✅ | ✅ | ✅ |
| 运维工单 | `order:update` / `order:delete` | 修改/删除工单（普通用户限本人待接单） | ✅ | ❌ | ✅(仅本人) |
| 运维工单 | `order:accept` | 接单处理 (`PENDING -> IN_PROGRESS`) | ✅ | ✅ | ❌ |
| 运维工单 | `order:complete` / `order:reject` | 完工验收 / 驳回工单 | ✅ | ✅ | ❌ |
| 设备点检 | `inspection:list` | 分页查询设备点检记录 | ✅ | ✅ | ✅ |
| 设备点检 | `inspection:create` | 录入设备点检记录 | ✅ | ✅ | ❌ |
| 设备点检 | `inspection:delete` | 删除设备点检记录 | ✅ | ❌ | ❌ |

### 5.3 权限校验在代码中的实现位置

1. **安全过滤器链与 401/403 统一响应**：`backend/src/main/java/com/wzut/iiot/security/SecurityConfig.java`（启用 `@EnableMethodSecurity`）
2. **JWT 验签、服务端退出黑名单校验与实时查库加载权限**：`backend/src/main/java/com/wzut/iiot/security/JwtAuthenticationFilter.java`
3. **接口级强制权限校验**：`backend/src/main/java/com/wzut/iiot/controller/*Controller.java` 中每个业务方法上的 `@PreAuthorize("hasAuthority('...')")`
4. **防水平越权（数据归属校验）**：`backend/src/main/java/com/wzut/iiot/service/WorkOrderService.java` 的 `checkOwnership()` 方法

---

## 6. 数据库设计

### 6.1 数据库 ER 图

![数据库核心 ER 图](figures/fig_3_3_er_diagram.png)

### 6.2 数据表用途说明（共 9 张持久化表，满足 ≥ 8 张要求）

| 序号 | 表名 | 类别 | 用途说明 |
| :---: | :--- | :--- | :--- |
| 1 | `sys_user` | RBAC 表 | 用户表（唯一用户名、BCrypt 加盐密码哈希、启用状态、`token_version`） |
| 2 | `sys_role` | RBAC 表 | 角色表（`ADMIN` / `ENGINEER` / `OPERATOR` 等可扩展角色） |
| 3 | `sys_permission` | RBAC 表 | 接口/操作级细粒度权限表（18 项权限标识与 API 说明） |
| 4 | `sys_user_role` | RBAC 关联表 | 用户-角色多对多映射，支持单用户多角色 |
| 5 | `sys_role_permission` | RBAC 关联表 | 角色-权限多对多映射，支持动态配置并即时生效 |
| 6 | `sys_token_blacklist` | 安全辅助表 | 持久化已退出登录的 JWT `jti`，保障退出后旧凭证稳定返回 401 |
| 7 | `biz_device` | 业务表 1 | 工业设备台账（设备编号唯一约束、名称、型号、车间、运行状态、`created_at`/`updated_at`） |
| 8 | `biz_work_order` | 业务表 2 | 运维工单（与设备 1:N 关联、跨角色状态流转、`creator_id` 归属校验、`created_at`/`updated_at`） |
| 9 | `biz_inspection_log` | 业务表 3 | 设备点检记录（与设备 1:N 关联、温度与巡检结论、`created_at`/`updated_at`） |

建表脚本与种子数据脚本位于：
- `backend/src/main/resources/db/schema.sql`
- `backend/src/main/resources/db/data.sql`

---

## 7. 功能清单

### 已实现功能（按角色）
- **通用认证模块**：注册（用户名/邮箱唯一性 + 密码 ≥6 位含字母和数字 + 默认分配 `OPERATOR`）、BCrypt 加盐哈希存储、JWT 登录（带 2 小时过期时间、登录失败统一提示）、服务端退出失效（旧 Token 返回 401）、查询当前用户角色与权限列表（`GET /api/auth/me`）。
- **超级管理员（ADMIN）**：用户分页检索/增删改/禁用启用（禁用即失效旧 Token）/分配多角色；角色增删改查/动态分配接口级权限（保存即生效）；全量设备、工单与点检监管。
- **运维工程师（ENGINEER）**：工业设备台账新增/编辑/分页筛选；跨角色工单流转（接单 `PENDING -> IN_PROGRESS`、完工 `IN_PROGRESS -> COMPLETED`、驳回 `-> REJECTED`，联动设备运行状态，严格拒绝非法状态跳转）；录入设备点检记录。
- **车间操作员（OPERATOR）**：只读查询工业设备与点检记录；提交故障报修工单；仅允许修改/删除本人提交且处于 `PENDING` 状态的工单（篡改 ID 操作他人数据返回 403）。

### 已知局限 / 后续扩展方向
- 当前演示系统使用 SQLite 持久化数据库以实现零配置一键启动；生产高并发集群部署时可平滑切换至 MySQL 8.0 + Redis。
- 尚未接入真实工业现场 MQTT/Modbus 实时遥测硬件协议，当前通过点检与工单模块模拟运维闭环。

---

## 8. 接口文档

- **在线 Swagger UI**：启动后端后访问 [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)（点击右上角 **Authorize** 输入登录获取的 JWT 即可在线调试）
- **OpenAPI JSON**：[http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

| HTTP 方法 | 接口路径 | 权限标识 | 说明 |
| :---: | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | 匿名 | 注册新用户（后端校验密码复杂度，默认 `OPERATOR`） |
| `POST` | `/api/auth/login` | 匿名 | 登录签发 JWT（失败统一提示） |
| `POST` | `/api/auth/logout` | 已登录 | 服务端退出登录（黑名单 + `token_version` 递增） |
| `GET` | `/api/auth/me` | 已登录 | 查询当前用户角色与接口权限列表 |
| `GET/POST/PUT/DELETE` | `/api/users/**` | `user:list` / `user:manage` | 用户 CRUD、启禁用(`PATCH /{id}/status`)、分配多角色(`PUT /{id}/roles`) |
| `GET/POST/PUT/DELETE` | `/api/roles/**` | `role:list` / `role:manage` | 角色 CRUD、查权限(`GET /api/permissions`)、分配权限(`PUT /{id}/permissions`) |
| `GET/POST/PUT/DELETE` | `/api/devices/**` | `device:*` | 工业设备 CRUD + 服务端分页与关键词/状态筛选 |
| `GET/POST/PUT/DELETE` | `/api/work-orders/**` | `order:*` | 工单 CRUD + 服务端分页筛选 + 防水平越权校验 |
| `PATCH` | `/api/work-orders/{id}/accept` | `order:accept` | 工程师接单 (`PENDING -> IN_PROGRESS`) |
| `PATCH` | `/api/work-orders/{id}/complete` | `order:complete` | 工程师完工验收 (`IN_PROGRESS -> COMPLETED`) |
| `PATCH` | `/api/work-orders/{id}/reject` | `order:reject` | 工程师驳回 (`PENDING/IN_PROGRESS -> REJECTED`) |
| `GET/POST/DELETE` | `/api/inspections/**` | `inspection:*` | 设备点检记录分页查询、录入与删除 |

---

## 9. 本地运行步骤（15 分钟内一键跑通）

### 环境要求
- **JDK 17+**（推荐 JDK 17 或 21）
- **Maven 3.9+**
- **Node.js 18+** 与 **npm**

### 步骤 1：克隆仓库
```bash
git clone https://github.com/bryceiiii/iiot-om-workorder-system.git
cd iiot-om-workorder-system
```

### 步骤 2：一键建库并启动后端（端口 `8080`）
> 项目内置 SQLite 持久化数据库，首次启动自动执行 `schema.sql` 与 `data.sql` 一键建库并写入演示账号（持久化文件保存于 `backend/data/iiot_om.db`）。如需命令行手动重建数据库，可直接删除 `backend/data/iiot_om.db` 后重启，或执行 `sqlite3 backend/data/iiot_om.db < backend/src/main/resources/db/schema.sql && sqlite3 backend/data/iiot_om.db < backend/src/main/resources/db/data.sql`。

```bash
cd backend
mvn spring-boot:run
```
如需运行自动化端到端安全与状态流转测试：
```bash
mvn test
```

### 步骤 3：启动 Vue 3 前端演示端（端口 `5173`）
新开一个终端窗口：
```bash
cd frontend
npm install
npm run dev
```
打开浏览器访问 [http://localhost:5173](http://localhost:5173) 即可完整演示（页面已配置 `/api` 代理至 `http://localhost:8080`）。

---

## 10. 演示账号

| 角色 | 角色编码 | 用户名 | 密码 | 演示用途 |
| :--- | :--- | :--- | :--- | :--- |
| 超级管理员 | `ADMIN` | `admin` | `Admin123` | 用户管理、角色管理、动态修改权限即时生效 |
| 运维工程师 | `ENGINEER` | `engineer1` | `Eng12345` | 设备维护、工单接单/完工/驳回流转、录入点检 |
| 车间操作员 1 | `OPERATOR` | `operator1` | `Oper1234` | 提交工单、无权接口 403 验证、修改本人待接单工单 |
| 车间操作员 2 | `OPERATOR` | `operator2` | `Oper1234` | 尝试篡改 ID 修改/删除 `operator1` 工单（验证防水平越权 403） |

---

## 11. 第三方代码声明

- 本项目**未采用**若依（RuoYi）、JeecgBoot、Pig 等任何现成全栈后台脚手架；认证、RBAC 权限控制、防水平越权与跨角色工单流转业务代码均为自主编写。
- 项目仅通过 Maven 与 npm 声明式引入标准开源基础依赖库：Spring Boot、Spring Security、MyBatis、SQLite JDBC Driver、JJWT、SpringDoc OpenAPI、Vue 3、Vite、Axios。

---

## 12. AI 使用说明与核心提示词

本项目开发过程中使用 AI 工具辅助设计架构、编写样板代码与测试用例，并经本人逐行审查、修改与端到端测试验证。详细 AI 使用说明、核心提示词原文、对应代码文件及修改说明请查阅：[docs/prompts.md](docs/prompts.md)。

---

## 13. 系统真实运行效果截图

| 登录认证与演示账号切换 | 工业设备台账与服务端分页筛选 |
| :---: | :---: |
| ![登录界面](figures/screen_01_login.png) | ![设备台账](figures/screen_02_devices.png) |

| 运维工单与跨角色状态流转 | RBAC 角色与 18 项接口权限动态分配 |
| :---: | :---: |
| ![运维工单](figures/screen_03_workorders.png) | ![RBAC角色权限](figures/screen_04_rbac_roles.png) |

| 操作员越权新增设备后端强制返回 403 | SpringDoc / Swagger UI 在线接口文档 |
| :---: | :---: |
| ![403拦截实景](figures/screen_05_403_demo.png) | ![Swagger UI](figures/screen_06_swagger.png) |

