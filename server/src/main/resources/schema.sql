-- Knowledge 数据库完整初始化脚本
-- 适用版本：MySQL 8.0+
--
-- 说明：
-- 1. 本脚本由当前实体对象、Mapper 和业务 SQL 汇总生成。
-- 2. 脚本可重复执行，不包含 DROP TABLE，避免应用启动时误删业务数据。
-- 3. 如需全新初始化，请先手工删除并重建 knowledge 数据库，再执行本脚本。

SET NAMES utf8mb4;

-- =========================================================
-- 用户与权限
-- =========================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username      VARCHAR(64)  NOT NULL COMMENT '登录用户名，仅允许英文和数字',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码摘要',
    display_name  VARCHAR(100) NOT NULL COMMENT '用户名称',
    avatar        VARCHAR(32)           DEFAULT NULL COMMENT '头像标识',
    signature     VARCHAR(200)          DEFAULT NULL COMMENT '个性签名',
    enabled       TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否启用：1启用，0禁用',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    KEY idx_sys_user_enabled (enabled)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '系统用户';

CREATE TABLE IF NOT EXISTS sys_role (
    id   BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色主键',
    code VARCHAR(32) NOT NULL COMMENT '角色编码',
    name VARCHAR(64) NOT NULL COMMENT '角色名称',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_role_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '系统角色';

CREATE TABLE IF NOT EXISTS sys_menu (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '菜单主键',
    code       VARCHAR(64)  NOT NULL COMMENT '菜单编码',
    name       VARCHAR(64)  NOT NULL COMMENT '菜单名称',
    path       VARCHAR(128) NOT NULL COMMENT '前端路由',
    admin_only TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否仅管理员可见',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_menu_code (code),
    KEY idx_sys_menu_admin_only (admin_only)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '系统菜单';

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL COMMENT '用户主键',
    role_id BIGINT NOT NULL COMMENT '角色主键',
    PRIMARY KEY (user_id, role_id),
    KEY idx_sys_user_role_role_id (role_id),
    CONSTRAINT fk_sys_user_role_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_sys_user_role_role
        FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '用户角色关联';

CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL COMMENT '角色主键',
    menu_id BIGINT NOT NULL COMMENT '菜单主键',
    PRIMARY KEY (role_id, menu_id),
    KEY idx_sys_role_menu_menu_id (menu_id),
    CONSTRAINT fk_sys_role_menu_role
        FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_sys_role_menu_menu
        FOREIGN KEY (menu_id) REFERENCES sys_menu (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '角色菜单关联';

-- =========================================================
-- 知识库
-- =========================================================

CREATE TABLE IF NOT EXISTS knowledge_category (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类主键',
    code       VARCHAR(32) NOT NULL COMMENT '分类编码',
    name       VARCHAR(64) NOT NULL COMMENT '分类名称',
    sort_order INT         NOT NULL DEFAULT 0 COMMENT '排序号，数值越小越靠前',
    enabled    TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '是否启用：1启用，0禁用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_knowledge_category_code (code),
    KEY idx_knowledge_category_enabled_sort (enabled, sort_order, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '知识分类';

CREATE TABLE IF NOT EXISTS knowledge_document (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文档主键',
    filename      VARCHAR(255) NOT NULL COMMENT '原始文件名',
    object_key    VARCHAR(512) NOT NULL COMMENT '对象存储键',
    content_type  VARCHAR(128)          DEFAULT NULL COMMENT '文件内容类型',
    size          BIGINT       NOT NULL COMMENT '文件大小，单位字节',
    category_id   BIGINT                DEFAULT NULL COMMENT '知识分类主键',
    status        VARCHAR(32)  NOT NULL COMMENT '处理状态',
    error_message VARCHAR(500)          DEFAULT NULL COMMENT '处理失败原因',
    created_by    BIGINT       NOT NULL COMMENT '上传用户主键',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_knowledge_document_object_key (object_key),
    KEY idx_knowledge_document_category_id (category_id),
    KEY idx_knowledge_document_created_by (created_by),
    KEY idx_knowledge_document_status_created (status, created_at),
    KEY idx_knowledge_document_created_at (created_at),
    CONSTRAINT fk_knowledge_document_category
        FOREIGN KEY (category_id) REFERENCES knowledge_category (id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_knowledge_document_creator
        FOREIGN KEY (created_by) REFERENCES sys_user (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '知识文档';

-- =========================================================
-- 智能问答
-- =========================================================

CREATE TABLE IF NOT EXISTS chat_session (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '会话主键',
    user_id    BIGINT       NOT NULL COMMENT '所属用户主键',
    title      VARCHAR(200) NOT NULL COMMENT '会话标题',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_chat_session_user_id (user_id, id),
    KEY idx_chat_session_updated_at (updated_at),
    CONSTRAINT fk_chat_session_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '智能问答会话';

CREATE TABLE IF NOT EXISTS chat_message (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '消息主键',
    session_id BIGINT      NOT NULL COMMENT '会话主键',
    role       VARCHAR(16) NOT NULL COMMENT '消息角色：user/assistant',
    content    MEDIUMTEXT  NOT NULL COMMENT '消息正文',
    citations  JSON                 DEFAULT NULL COMMENT '引用文档 JSON',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_chat_message_session_id (session_id, id),
    KEY idx_chat_message_role_created (role, created_at),
    KEY idx_chat_message_created_at (created_at),
    CONSTRAINT fk_chat_message_session
        FOREIGN KEY (session_id) REFERENCES chat_session (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '智能问答消息';

-- =========================================================
-- 基础数据
-- =========================================================

INSERT INTO sys_role (code, name)
VALUES ('ADMIN', '管理员'),
       ('USER', '普通用户')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- 默认管理员：admin / Admin@123
-- 使用 INSERT IGNORE，脚本重复执行时不会覆盖管理员后续修改的资料或密码。
INSERT IGNORE INTO sys_user (
    username,
    password_hash,
    display_name,
    avatar,
    signature,
    enabled
)
VALUES (
    'admin',
    '$2a$10$x7PIytNxrwcVlAQ4PqpS6ebNs6di2At/nRY2ml9BflJRcEV/r7Wj2',
    '系统管理员',
    NULL,
    NULL,
    1
);

-- 修复旧数据中误存为明文或其他非 BCrypt 格式的默认管理员密码。
-- 已经是 BCrypt 格式的密码不会被覆盖。
UPDATE sys_user
SET password_hash = '$2a$10$x7PIytNxrwcVlAQ4PqpS6ebNs6di2At/nRY2ml9BflJRcEV/r7Wj2'
WHERE username = 'admin'
  AND password_hash NOT REGEXP '^\\$2[aby]\\$[0-9]{2}\\$.{53}$';

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON r.code = 'ADMIN'
WHERE u.username = 'admin';

INSERT INTO sys_menu (code, name, path, admin_only)
VALUES ('dashboard', '知识概览', '/', 1),
       ('users', '用户管理', '/users', 1),
       ('roles', '角色权限', '/roles', 1),
       ('documents', '文档管理', '/documents', 1),
       ('chat', '知识问答', '/chat', 0)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    path = VALUES(path),
    admin_only = VALUES(admin_only);

INSERT INTO knowledge_category (code, name, sort_order, enabled)
VALUES ('GENERAL', '通用知识', 1, 1),
       ('POLICY', '制度流程', 2, 1),
       ('HR', '人力资源', 3, 1),
       ('FINANCE', '财务报销', 4, 1),
       ('TECH', '技术文档', 5, 1),
       ('PRODUCT', '产品资料', 6, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

-- 管理员拥有全部菜单权限。
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.code = 'ADMIN';

-- 普通用户默认拥有知识问答菜单权限。
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.code = 'chat'
WHERE r.code = 'USER';
