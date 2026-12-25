-- ============================================================
-- 工业设备智能运维与工单管理系统 - 数据库建表脚本 (schema.sql)
-- 数据库：SQLite 持久化数据库（共 9 张表：RBAC 5 张 + 令牌黑名单 1 张 + 业务 3 张）
-- ============================================================

PRAGMA foreign_keys = ON;

-- 1. 用户表 (RBAC)
CREATE TABLE IF NOT EXISTS sys_user (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(64)  NOT NULL DEFAULT '',
    email         VARCHAR(100) UNIQUE,
    status        INTEGER      NOT NULL DEFAULT 1, -- 1: 启用, 0: 禁用
    token_version INTEGER      NOT NULL DEFAULT 1, -- 退出登录/强制下线时递增，旧 JWT 立即失效
    created_at    TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at    TEXT         NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- 2. 角色表 (RBAC)
CREATE TABLE IF NOT EXISTS sys_role (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    role_code   VARCHAR(50)  NOT NULL UNIQUE,
    role_name   VARCHAR(64)  NOT NULL,
    description VARCHAR(255) NOT NULL DEFAULT '',
    created_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- 3. 权限表 (RBAC - 接口/操作级)
CREATE TABLE IF NOT EXISTS sys_permission (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    perm_code   VARCHAR(64)  NOT NULL UNIQUE,
    perm_name   VARCHAR(64)  NOT NULL,
    module      VARCHAR(50)  NOT NULL,
    api_pattern VARCHAR(128) NOT NULL DEFAULT '',
    created_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- 4. 用户-角色关联表 (RBAC - 多对多，支持一个用户多个角色)
CREATE TABLE IF NOT EXISTS sys_user_role (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    role_id    INTEGER NOT NULL,
    created_at TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
    UNIQUE (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
);

-- 5. 角色-权限关联表 (RBAC - 多对多，支持动态分配权限并即时生效)
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    role_id    INTEGER NOT NULL,
    perm_id    INTEGER NOT NULL,
    created_at TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
    UNIQUE (role_id, perm_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    FOREIGN KEY (perm_id) REFERENCES sys_permission(id) ON DELETE CASCADE
);

-- 6. 服务端 JWT 黑名单表 (退出登录凭证持久化失效)
CREATE TABLE IF NOT EXISTS sys_token_blacklist (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    jti        VARCHAR(64) NOT NULL UNIQUE,
    user_id    INTEGER     NOT NULL,
    expired_at TEXT        NOT NULL,
    created_at TEXT        NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
);

-- 7. 工业设备台账表 (业务实体 1)
CREATE TABLE IF NOT EXISTS biz_device (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    device_code VARCHAR(50)  NOT NULL UNIQUE,
    device_name VARCHAR(100) NOT NULL,
    model       VARCHAR(64)  NOT NULL DEFAULT '',
    workshop    VARCHAR(64)  NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'RUNNING', -- RUNNING / FAULT / MAINTENANCE / OFFLINE
    created_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at  TEXT         NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- 8. 工业运维工单表 (业务实体 2 - 与设备 1:N，含跨角色状态流转 & 数据归属校验)
CREATE TABLE IF NOT EXISTS biz_work_order (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    order_no      VARCHAR(32)  NOT NULL UNIQUE,
    device_id     INTEGER      NOT NULL,
    title         VARCHAR(128) NOT NULL,
    fault_desc    TEXT         NOT NULL,
    priority      VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',  -- LOW / MEDIUM / HIGH / URGENT
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- PENDING -> IN_PROGRESS -> COMPLETED / REJECTED
    creator_id    INTEGER      NOT NULL,                   -- 报修人 ID（防水平越权校验依据）
    assignee_id   INTEGER,                                 -- 接单工程师 ID
    handle_remark VARCHAR(500) NOT NULL DEFAULT '',
    created_at    TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at    TEXT         NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (device_id)   REFERENCES biz_device(id) ON DELETE RESTRICT,
    FOREIGN KEY (creator_id)  REFERENCES sys_user(id)   ON DELETE RESTRICT,
    FOREIGN KEY (assignee_id) REFERENCES sys_user(id)   ON DELETE SET NULL
);

-- 9. 设备点检记录表 (业务实体 3 - 与设备 1:N)
CREATE TABLE IF NOT EXISTS biz_inspection_log (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    device_id    INTEGER     NOT NULL,
    inspector_id INTEGER     NOT NULL,
    result       VARCHAR(20) NOT NULL DEFAULT 'NORMAL', -- NORMAL / ABNORMAL
    temperature  REAL,
    detail       TEXT        NOT NULL,
    created_at   TEXT        NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at   TEXT        NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (device_id)    REFERENCES biz_device(id) ON DELETE RESTRICT,
    FOREIGN KEY (inspector_id) REFERENCES sys_user(id)   ON DELETE RESTRICT
);
