# AI 使用说明与核心提示词记录

本文档按温州理工学院《工业互联网应用系统后端技术》开放性考试任务书要求，如实记录本项目开发过程中使用的 AI 工具、应用模块、核心提示词原文、对应代码文件及本人独立审查与修改说明。

## 一、AI 工具使用概览

- **使用工具**：Antigravity (Google Deepmind AI 编程助手)
- **应用模块**：后端分层骨架搭建、Spring Security + JWT + RBAC 过滤器编写、SQLite 持久化建表与种子脚本设计、Vue 3 演示前端页面、架构图与课程设计文档生成。
- **合规声明**：本项目**未使用**任何现成全栈后台脚手架（如 RuoYi、JeecgBoot、Pig 等），所有认证、RBAC 权限控制与工单业务流转代码均为针对本课题独立编写并通过自动化集成测试逐项验证。

---

## 二、核心代码提示词原文与修改记录

### 提示词 1：数据库 9 表模型与一键建库脚本
- **提示词原文**：
  > 请围绕“工业设备智能运维与工单管理系统”设计持久化数据库建表脚本 `schema.sql` 与种子数据脚本 `data.sql`，要求包含 RBAC 标准 5 张表（支持单用户多角色、接口级权限）、服务端 JWT 黑名单表，以及工业设备、运维工单、设备点检记录 3 张业务表（总表数≥8），具备主键、外键与唯一约束，业务表含 `created_at` 和 `updated_at`，并预置 3 个角色的演示账号。
- **对应代码文件**：
  - `backend/src/main/resources/db/schema.sql`
  - `backend/src/main/resources/db/data.sql`
  - `backend/src/main/java/com/wzut/iiot/config/SeedPasswordInitializer.java`
- **本人修改与完善**：
  - 将 `INSERT` 改为幂等 `INSERT OR IGNORE`，避免重复启动导致主键冲突；
  - 补充了第二个操作员账号 `operator2`，专门用于现场演示和自动化测试中的“防水平越权”场景；
  - 新增 `SeedPasswordInitializer` 确保种子账号在首次启动时由 Spring Security `BCryptPasswordEncoder` 生成真实加盐哈希存储。

### 提示词 2：JWT 认证、服务端退出失效（401）与实时 RBAC 鉴权（403）
- **提示词原文**：
  > 请基于 Spring Boot 3 + Spring Security 6 + JJWT 编写无状态 JWT 认证过滤器与安全配置，要求：注册时校验用户名唯一且密码≥6位含字母和数字、新用户默认分配最低权限角色 OPERATOR；登录失败统一返回相同提示防枚举；退出登录在服务端写入黑名单并递增用户 token_version，确保旧 Token 访问接口返回 HTTP 401；每次请求从数据库实时加载用户角色和权限列表，配合 `@PreAuthorize` 强制校验接口权限（无权返回 403），管理员修改角色权限后即时生效。
- **对应代码文件**：
  - `backend/src/main/java/com/wzut/iiot/security/JwtTokenProvider.java`
  - `backend/src/main/java/com/wzut/iiot/security/JwtAuthenticationFilter.java`
  - `backend/src/main/java/com/wzut/iiot/security/SecurityConfig.java`
  - `backend/src/main/java/com/wzut/iiot/service/AuthService.java`
- **本人修改与完善**：
  - 增加了自定义 `AuthenticationEntryPoint` 与 `AccessDeniedHandler`，使 401 和 403 响应均严格返回统一 JSON 格式 `{code, message, data}`；
  - 在 `UserService.updateStatus` 中补充：管理员禁用用户时同步递增 `token_version`，让被禁用用户的旧 Token 立即失效。

### 提示词 3：跨角色工单状态流转与防水平越权校验
- **提示词原文**：
  > 请编写 `WorkOrderService` 与 `WorkOrderController`，实现工业运维工单的 CRUD、服务端分页与多条件筛选，以及“操作员提交(PENDING) → 工程师接单(IN_PROGRESS) → 完工验收(COMPLETED)/驳回(REJECTED)”跨角色状态流转；后端必须严格拒绝非法状态跳转并返回 400；普通用户修改或删除工单时必须校验 `creator_id == currentUser.id`，防止篡改 ID 越权操作他人数据（返回 403）。
- **对应代码文件**：
  - `backend/src/main/java/com/wzut/iiot/service/WorkOrderService.java`
  - `backend/src/main/java/com/wzut/iiot/controller/WorkOrderController.java`
  - `backend/src/main/java/com/wzut/iiot/common/GlobalExceptionHandler.java`
- **本人修改与完善**：
  - 在接单与完工流转中增加了事务级联动更新设备状态（接单置为 `FAULT`，完工恢复 `RUNNING`）；
  - 完善 `GlobalExceptionHandler` 对 `@Valid` 参数校验异常与数据库外键约束异常的友好提示，杜绝 Java 异常堆栈暴露。

### 提示词 4：端到端安全与业务自动化集成测试
- **提示词原文**：
  > 请使用 `SpringBootTest` 与 `MockMvc` 编写集成测试类，完整覆盖：弱密码注册拦截、登录失败统一提示、退出登录后旧 Token 返回 401、普通用户直调无权接口返回 403、管理员动态修改角色权限即时生效、防水平越权（operator2 操作 operator1 工单返回 403）以及跨角色工单状态流转与非法状态跳转拦截（返回 400）。
- **对应代码文件**：
  - `backend/src/test/java/com/wzut/iiot/IiotOmSecurityAndWorkflowTest.java`
- **本人修改与完善**：
  - 测试结束后自动清理临时创建的设备并还原 `OPERATOR` 初始权限，保证测试可反复幂等执行。
