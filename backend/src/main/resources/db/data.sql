-- ============================================================
-- 工业设备智能运维与工单管理系统 - 种子数据脚本 (data.sql)
-- 说明：幂等初始化（INSERT OR IGNORE），每个角色均提供演示账号
-- 演示账号密码（均采用 BCrypt 加盐哈希存储）：
--   admin     / Admin123  (超级管理员 ADMIN)
--   engineer1 / Eng12345  (运维工程师 ENGINEER)
--   operator1 / Oper1234  (车间操作员 OPERATOR)
--   operator2 / Oper1234  (车间操作员 OPERATOR - 用于防水平越权验证)
-- ============================================================

-- 1. 初始化 3 个角色
INSERT OR IGNORE INTO sys_role (id, role_code, role_name, description) VALUES
(1, 'ADMIN',    '超级管理员', '拥有系统用户管理、角色权限动态配置与全量业务监管权限'),
(2, 'ENGINEER', '运维工程师', '负责工业设备台账维护、运维工单接单/完工/驳回流转及设备点检录入'),
(3, 'OPERATOR', '车间操作员', '新注册用户默认角色；可查看设备、提交故障报修工单及管理本人待处理工单');

-- 2. 初始化 18 项接口/操作级权限
INSERT OR IGNORE INTO sys_permission (id, perm_code, perm_name, module, api_pattern) VALUES
(1,  'user:list',         '查询用户列表',     '用户管理', 'GET /api/users'),
(2,  'user:manage',       '用户增删改与分配角色', '用户管理', 'POST/PUT/PATCH/DELETE /api/users/**'),
(3,  'role:list',         '查询角色与权限列表', '角色管理', 'GET /api/roles, GET /api/permissions'),
(4,  'role:manage',       '角色增删改与分配权限', '角色管理', 'POST/PUT/DELETE /api/roles/**'),
(5,  'device:list',       '查询工业设备',     '设备台账', 'GET /api/devices/**'),
(6,  'device:create',     '新增工业设备',     '设备台账', 'POST /api/devices'),
(7,  'device:update',     '编辑工业设备',     '设备台账', 'PUT /api/devices/{id}'),
(8,  'device:delete',     '删除工业设备',     '设备台账', 'DELETE /api/devices/{id}'),
(9,  'order:list',        '查询运维工单',     '运维工单', 'GET /api/work-orders/**'),
(10, 'order:create',      '提交报修工单',     '运维工单', 'POST /api/work-orders'),
(11, 'order:update',      '修改报修工单',     '运维工单', 'PUT /api/work-orders/{id}'),
(12, 'order:delete',      '删除报修工单',     '运维工单', 'DELETE /api/work-orders/{id}'),
(13, 'order:accept',      '工单接单处理',     '运维工单', 'PATCH /api/work-orders/{id}/accept'),
(14, 'order:complete',    '工单完工验收',     '运维工单', 'PATCH /api/work-orders/{id}/complete'),
(15, 'order:reject',      '工单驳回处理',     '运维工单', 'PATCH /api/work-orders/{id}/reject'),
(16, 'inspection:list',   '查询点检记录',     '设备点检', 'GET /api/inspections/**'),
(17, 'inspection:create', '录入点检记录',     '设备点检', 'POST /api/inspections'),
(18, 'inspection:delete', '删除点检记录',     '设备点检', 'DELETE /api/inspections/{id}');

-- 3. 角色-权限初始分配
-- ADMIN: 全部 18 项权限
INSERT OR IGNORE INTO sys_role_permission (role_id, perm_id) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),(1,16),(1,17),(1,18);

-- ENGINEER: 设备查增改 + 工单查增/接单/完工/驳回 + 点检查增
INSERT OR IGNORE INTO sys_role_permission (role_id, perm_id) VALUES
(2,5),(2,6),(2,7),(2,9),(2,10),(2,13),(2,14),(2,15),(2,16),(2,17);

-- OPERATOR: 设备只读 + 工单查/提交/修改本人/删除本人 + 点检只读
INSERT OR IGNORE INTO sys_role_permission (role_id, perm_id) VALUES
(3,5),(3,9),(3,10),(3,11),(3,12),(3,16);

-- 4. 初始化 4 个演示账号 (BCrypt 哈希将在首次启动由 DataInitializer 校验或直接写入标准 BCrypt 哈希)
INSERT OR IGNORE INTO sys_user (id, username, password_hash, nickname, email, status, token_version) VALUES
(1, 'admin',     '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cR7b4b8mV8K/0N0K0k0k0k0k0k0k', '系统管理员',   'admin@wzut.edu.cn',     1, 1),
(2, 'engineer1', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cR7b4b8mV8K/0N0K0k0k0k0k0k0k', '张工（运维）', 'engineer1@wzut.edu.cn', 1, 1),
(3, 'operator1', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cR7b4b8mV8K/0N0K0k0k0k0k0k', '李师傅（一车间）', 'operator1@wzut.edu.cn', 1, 1),
(4, 'operator2', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cR7b4b8mV8K/0N0K0k0k0k0k0k', '王师傅（二车间）', 'operator2@wzut.edu.cn', 1, 1);

-- 5. 用户-角色绑定
INSERT OR IGNORE INTO sys_user_role (user_id, role_id) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 3);

-- 6. 初始化工业设备台账
INSERT OR IGNORE INTO biz_device (id, device_code, device_name, model, workshop, status) VALUES
(1, 'DEV-CNC-001', '五轴联动数控加工中心',   'DMG-MORI-5X', '一车间A区', 'RUNNING'),
(2, 'DEV-ROB-002', '六轴工业焊接机械臂',     'FANUC-M20iD', '一车间B区', 'FAULT'),
(3, 'DEV-PLC-003', '西门子产线主控 PLC 柜',  'S7-1500',     '二车间总控', 'RUNNING'),
(4, 'DEV-CMP-004', '螺杆式变频空气压缩机',   'ATLAS-GA55',  '动力车间',   'RUNNING'),
(5, 'DEV-INJ-005', '全电动精密注塑成型机',   'HAITIAN-ZE',  '二车间C区', 'MAINTENANCE');

-- 7. 初始化工业运维工单（演示不同状态与归属）
INSERT OR IGNORE INTO biz_work_order (id, order_no, device_id, title, fault_desc, priority, status, creator_id, assignee_id, handle_remark) VALUES
(1, 'WO20261223001', 1, '主轴冷却液流量偏低告警', '加工中心连续运行 3 小时后冷却液压力下降至阈值以下，请检查循环泵。', 'HIGH',   'PENDING',     3, NULL, ''),
(2, 'WO20261223002', 2, '焊接机械臂 J3 轴伺服过载', '执行弧焊轨迹时 J3 轴报伺服电流过载停机，已紧急复位待检修。',         'URGENT', 'IN_PROGRESS', 3, 2,    '已现场拆检减速机，正在更换编码器线束'),
(3, 'WO20261223003', 3, 'PLC 扩展模拟量模块偶发丢包', '二车间温度传感通道 4 偶尔出现数值跳变，需核查屏蔽接地。',            'MEDIUM', 'PENDING',     4, NULL, ''),
(4, 'WO20261223004', 4, '空压机排气温度偏高',         '排气温度达到 95°C，清洗油冷散热器并更换润滑油后恢复正常。',          'MEDIUM', 'COMPLETED',   4, 2,    '已清洗散热器并更换机油，试机 1 小时温度稳定在 76°C');

-- 8. 初始化设备点检记录
INSERT OR IGNORE INTO biz_inspection_log (id, device_id, inspector_id, result, temperature, detail) VALUES
(1, 1, 2, 'NORMAL',   42.5, '主轴温升正常，导轨润滑充足，气压表读数 0.65MPa'),
(2, 2, 2, 'ABNORMAL', 68.2, 'J3 轴伺服电机外壳温度偏高，伴随轻微异响，已转工单 WO20261223002 处理'),
(3, 3, 2, 'NORMAL',   36.0, 'PLC 机柜散热风扇运行平稳，24V 电源输出电压 24.02V'),
(4, 4, 2, 'NORMAL',   76.0, '空压机维修后复检正常，无渗油与异常振动');
