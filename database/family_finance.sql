-- =====================================================
-- 家庭财务管理与预算规划系统 - 数据库初始化脚本
-- 数据库名称: family_finance
-- 创建时间: 2026-03-16
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS family_finance DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE family_finance;

-- =====================================================
-- 1. 用户与家庭管理模块
-- =====================================================

-- 1.1 用户表
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码(bcrypt加密)',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `avatar` VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
    `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
    `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(50) DEFAULT NULL COMMENT '最后登录IP',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_phone` (`phone`),
    UNIQUE KEY `uk_email` (`email`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 1.2 家庭表
DROP TABLE IF EXISTS `family`;
CREATE TABLE `family` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '家庭ID',
    `family_name` VARCHAR(100) NOT NULL COMMENT '家庭名称',
    `creator_id` BIGINT NOT NULL COMMENT '创建者用户ID',
    `invite_code` VARCHAR(20) NOT NULL COMMENT '邀请码',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '家庭描述',
    `avatar` VARCHAR(500) DEFAULT NULL COMMENT '家庭头像',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-已解散, 1-正常',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_invite_code` (`invite_code`),
    KEY `idx_creator_id` (`creator_id`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_family_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭表';

-- 1.3 家庭成员关联表
DROP TABLE IF EXISTS `family_member`;
CREATE TABLE `family_member` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `role` VARCHAR(20) NOT NULL DEFAULT 'member' COMMENT '角色: admin-管理员, member-普通成员',
    `nickname` VARCHAR(50) DEFAULT NULL COMMENT '家庭成员内昵称',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-已退出, 1-正常',
    `joined_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_family_user` (`family_id`, `user_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_role` (`role`),
    CONSTRAINT `fk_family_member_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_family_member_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭成员关联表';

-- =====================================================
-- 2. 账户管理模块
-- =====================================================

-- 2.1 账户表
DROP TABLE IF EXISTS `account`;
CREATE TABLE `account` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '账户ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `name` VARCHAR(100) NOT NULL COMMENT '账户名称',
    `type` VARCHAR(20) NOT NULL COMMENT '账户类型: cash-现金, debit-储蓄卡, credit-信用卡, wallet-电子钱包, invest-投资账户',
    `balance` DECIMAL(15, 2) NOT NULL DEFAULT 0.00 COMMENT '余额/当前市值',
    `currency` VARCHAR(10) DEFAULT 'CNY' COMMENT '币种',
    `card_number_last4` VARCHAR(4) DEFAULT NULL COMMENT '卡号后四位',
    `bank_name` VARCHAR(100) DEFAULT NULL COMMENT '开户行',
    `credit_limit` DECIMAL(15, 2) DEFAULT NULL COMMENT '授信额度(信用卡)',
    `used_credit` DECIMAL(15, 2) DEFAULT 0.00 COMMENT '已用额度(信用卡)',
    `statement_date` TINYINT DEFAULT NULL COMMENT '账单日(信用卡)',
    `repayment_date` TINYINT DEFAULT NULL COMMENT '还款日(信用卡)',
    `wallet_identifier` VARCHAR(100) DEFAULT NULL COMMENT '钱包标识(电子钱包)',
    `wallet_phone` VARCHAR(20) DEFAULT NULL COMMENT '关联手机号(电子钱包)',
    `invest_type` VARCHAR(50) DEFAULT NULL COMMENT '投资类型(投资账户)',
    `cost_price` DECIMAL(15, 4) DEFAULT NULL COMMENT '成本价(投资账户)',
    `icon` VARCHAR(50) DEFAULT NULL COMMENT '图标标识',
    `color` VARCHAR(20) DEFAULT NULL COMMENT '颜色标识',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '备注说明',
    `is_archived` TINYINT DEFAULT 0 COMMENT '是否归档: 0-否, 1-是',
    `sort_order` INT DEFAULT 0 COMMENT '排序序号',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_type` (`type`),
    KEY `idx_is_archived` (`is_archived`),
    CONSTRAINT `fk_account_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户表';

-- 2.2 交易分类表
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `family_id` BIGINT DEFAULT NULL COMMENT '家庭ID(NULL表示系统默认分类)',
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `type` VARCHAR(20) NOT NULL COMMENT '类型: income-收入, expense-支出',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父分类ID',
    `icon` VARCHAR(50) DEFAULT NULL COMMENT '图标标识',
    `color` VARCHAR(20) DEFAULT NULL COMMENT '颜色标识',
    `sort_order` INT DEFAULT 0 COMMENT '排序序号',
    `is_system` TINYINT DEFAULT 0 COMMENT '是否系统分类: 0-否, 1-是',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_type` (`type`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_sort_order` (`sort_order`),
    CONSTRAINT `fk_category_parent` FOREIGN KEY (`parent_id`) REFERENCES `category` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_category_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='交易分类表';

-- 2.3 交易记录表
DROP TABLE IF EXISTS `transaction`;
CREATE TABLE `transaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '交易ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `creator_id` BIGINT NOT NULL COMMENT '创建者用户ID',
    `transaction_date` DATE NOT NULL COMMENT '交易日期',
    `transaction_time` TIME DEFAULT NULL COMMENT '交易时间',
    `type` VARCHAR(20) NOT NULL COMMENT '交易类型: income-收入, expense-支出, transfer-转账',
    `amount` DECIMAL(15, 2) NOT NULL COMMENT '金额',
    `from_account_id` BIGINT DEFAULT NULL COMMENT '转出账户ID',
    `to_account_id` BIGINT DEFAULT NULL COMMENT '转入账户ID(转账时)',
    `category_id` BIGINT DEFAULT NULL COMMENT '分类ID',
    `member_id` BIGINT DEFAULT NULL COMMENT '家庭成员ID(谁花的)',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '备注说明',
    `merchant` VARCHAR(100) DEFAULT NULL COMMENT '商家名称',
    `tags` VARCHAR(255) DEFAULT NULL COMMENT '标签(逗号分隔)',
    `images` TEXT DEFAULT NULL COMMENT '图片URL列表(JSON数组)',
    `is_periodic` TINYINT DEFAULT 0 COMMENT '是否周期性生成: 0-否, 1-是',
    `periodic_id` BIGINT DEFAULT NULL COMMENT '关联周期模板ID',
    `is_confirmed` TINYINT DEFAULT 1 COMMENT '是否已确认: 0-待确认, 1-已确认',
    `is_deleted` TINYINT DEFAULT 0 COMMENT '是否删除: 0-否, 1-是(回收站)',
    `deleted_at` DATETIME DEFAULT NULL COMMENT '删除时间',
    `version` BIGINT DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_creator_id` (`creator_id`),
    KEY `idx_transaction_date` (`transaction_date`),
    KEY `idx_type` (`type`),
    KEY `idx_category_id` (`category_id`),
    KEY `idx_from_account_id` (`from_account_id`),
    KEY `idx_to_account_id` (`to_account_id`),
    KEY `idx_member_id` (`member_id`),
    KEY `idx_is_deleted` (`is_deleted`),
    KEY `idx_periodic_id` (`periodic_id`),
    KEY `idx_family_date` (`family_id`, `transaction_date`),
    CONSTRAINT `fk_transaction_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_transaction_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transaction_from_account` FOREIGN KEY (`from_account_id`) REFERENCES `account` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_transaction_to_account` FOREIGN KEY (`to_account_id`) REFERENCES `account` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_transaction_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_transaction_member` FOREIGN KEY (`member_id`) REFERENCES `family_member` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='交易记录表';

-- 2.4 周期性交易模板表
DROP TABLE IF EXISTS `periodic_template`;
CREATE TABLE `periodic_template` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '模板ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `name` VARCHAR(100) NOT NULL COMMENT '模板名称',
    `amount` DECIMAL(15, 2) NOT NULL COMMENT '金额',
    `type` VARCHAR(20) NOT NULL COMMENT '交易类型: income-收入, expense-支出, transfer-转账',
    `from_account_id` BIGINT DEFAULT NULL COMMENT '转出账户ID',
    `to_account_id` BIGINT DEFAULT NULL COMMENT '转入账户ID',
    `category_id` BIGINT DEFAULT NULL COMMENT '分类ID',
    `member_id` BIGINT DEFAULT NULL COMMENT '家庭成员ID',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '备注说明',
    `merchant` VARCHAR(100) DEFAULT NULL COMMENT '商家名称',
    `tags` VARCHAR(255) DEFAULT NULL COMMENT '标签',
    `frequency` VARCHAR(20) NOT NULL COMMENT '频率: daily-每日, weekly-每周, monthly-每月, yearly-每年, custom-自定义',
    `custom_days` INT DEFAULT NULL COMMENT '自定义间隔天数',
    `monthly_day` TINYINT DEFAULT NULL COMMENT '每月第几天(1-31)',
    `weekly_day` TINYINT DEFAULT NULL COMMENT '每周第几天(1-7)',
    `start_date` DATE NOT NULL COMMENT '开始日期',
    `end_date` DATE DEFAULT NULL COMMENT '结束日期(NULL表示永久)',
    `next_generate_date` DATE NOT NULL COMMENT '下次生成日期',
    `last_generate_date` DATE DEFAULT NULL COMMENT '上次生成日期',
    `auto_confirm` TINYINT DEFAULT 0 COMMENT '是否自动确认: 0-否, 1-是',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-暂停, 1-启用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_next_generate_date` (`next_generate_date`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_periodic_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_periodic_from_account` FOREIGN KEY (`from_account_id`) REFERENCES `account` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_periodic_to_account` FOREIGN KEY (`to_account_id`) REFERENCES `account` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_periodic_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_periodic_member` FOREIGN KEY (`member_id`) REFERENCES `family_member` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='周期性交易模板表';

-- =====================================================
-- 3. 预算管理模块
-- =====================================================

-- 3.1 预算表
DROP TABLE IF EXISTS `budget`;
CREATE TABLE `budget` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '预算ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `name` VARCHAR(100) NOT NULL COMMENT '预算名称',
    `budget_type` VARCHAR(20) NOT NULL COMMENT '预算类型: category-按分类, project-按项目, account-按账户',
    `target_id` BIGINT DEFAULT NULL COMMENT '关联目标ID(分类ID/项目ID/账户ID)',
    `amount` DECIMAL(15, 2) NOT NULL COMMENT '预算金额',
    `period_type` VARCHAR(20) NOT NULL COMMENT '周期类型: month-月度, year-年度, custom-自定义',
    `start_date` DATE NOT NULL COMMENT '开始日期',
    `end_date` DATE NOT NULL COMMENT '结束日期',
    `warning_threshold` DECIMAL(5, 2) DEFAULT 0.80 COMMENT '预警阈值(默认80%)',
    `danger_threshold` DECIMAL(5, 2) DEFAULT 1.10 COMMENT '危险阈值(默认110%)',
    `icon` VARCHAR(50) DEFAULT NULL COMMENT '图标标识',
    `color` VARCHAR(20) DEFAULT NULL COMMENT '颜色标识',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '预算描述',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-禁用, 1-启用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_budget_type` (`budget_type`),
    KEY `idx_target_id` (`target_id`),
    KEY `idx_period_type` (`period_type`),
    KEY `idx_status` (`status`),
    KEY `idx_family_period` (`family_id`, `start_date`, `end_date`),
    CONSTRAINT `fk_budget_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预算表';

-- 3.2 预算执行记录表
DROP TABLE IF EXISTS `budget_execution`;
CREATE TABLE `budget_execution` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '执行记录ID',
    `budget_id` BIGINT NOT NULL COMMENT '预算ID',
    `family_id` BIGINT NOT NULL COMMENT '家庭ID',
    `period_start` DATE NOT NULL COMMENT '周期开始日期',
    `period_end` DATE NOT NULL COMMENT '周期结束日期',
    `planned_amount` DECIMAL(15, 2) NOT NULL COMMENT '计划金额',
    `actual_amount` DECIMAL(15, 2) DEFAULT 0.00 COMMENT '实际金额',
    `predicted_amount` DECIMAL(15, 2) DEFAULT NULL COMMENT '预测金额',
    `usage_rate` DECIMAL(5, 4) DEFAULT 0.0000 COMMENT '使用率',
    `predicted_rate` DECIMAL(5, 4) DEFAULT NULL COMMENT '预测使用率',
    `status` VARCHAR(20) DEFAULT 'normal' COMMENT '状态: normal-正常, warning-预警, danger-超支',
    `last_calculated_at` DATETIME DEFAULT NULL COMMENT '最后计算时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_budget_period` (`budget_id`, `period_start`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_period` (`period_start`, `period_end`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_budget_execution_budget` FOREIGN KEY (`budget_id`) REFERENCES `budget` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_budget_execution_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预算执行记录表';

-- =====================================================
-- 4. 系统与日志模块
-- =====================================================

-- 4.1 操作日志表
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `family_id` BIGINT DEFAULT NULL COMMENT '家庭ID',
    `user_id` BIGINT NOT NULL COMMENT '操作用户ID',
    `operation_type` VARCHAR(50) NOT NULL COMMENT '操作类型: create/update/delete/login/logout等',
    `target_type` VARCHAR(50) DEFAULT NULL COMMENT '目标类型: user/family/account/transaction/budget等',
    `target_id` BIGINT DEFAULT NULL COMMENT '目标ID',
    `old_value` TEXT DEFAULT NULL COMMENT '修改前值(JSON)',
    `new_value` TEXT DEFAULT NULL COMMENT '修改后值(JSON)',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '操作描述',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
    `user_agent` VARCHAR(500) DEFAULT NULL COMMENT '用户代理',
    `operation_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_operation_type` (`operation_type`),
    KEY `idx_target` (`target_type`, `target_id`),
    KEY `idx_operation_time` (`operation_time`),
    CONSTRAINT `fk_operation_log_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_operation_log_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- 4.2 WebSocket会话管理表
DROP TABLE IF EXISTS `websocket_session`;
CREATE TABLE `websocket_session` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `family_id` BIGINT DEFAULT NULL COMMENT '家庭ID',
    `session_id` VARCHAR(100) NOT NULL COMMENT 'WebSocket会话ID',
    `connected_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '连接时间',
    `last_ping` DATETIME DEFAULT NULL COMMENT '最后心跳时间',
    `status` TINYINT DEFAULT 1 COMMENT '状态: 0-已断开, 1-已连接',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_session_id` (`session_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_family_id` (`family_id`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_websocket_session_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_websocket_session_family` FOREIGN KEY (`family_id`) REFERENCES `family` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='WebSocket会话管理表';

-- =====================================================
-- 5. 系统默认数据
-- =====================================================

-- 5.1 系统默认分类 - 支出类
INSERT INTO `category` (`name`, `type`, `icon`, `sort_order`, `is_system`, `status`) VALUES
-- 支出分类
('餐饮', 'expense', 'food', 1, 1, 1),
('交通', 'expense', 'transport', 2, 1, 1),
('购物', 'expense', 'shopping', 3, 1, 1),
('居住', 'expense', 'home', 4, 1, 1),
('娱乐', 'expense', 'entertainment', 5, 1, 1),
('医疗', 'expense', 'medical', 6, 1, 1),
('教育', 'expense', 'education', 7, 1, 1),
('人情', 'expense', 'gift', 8, 1, 1),
('通讯', 'expense', 'phone', 9, 1, 1),
('水电', 'expense', 'utilities', 10, 1, 1),
('其他支出', 'expense', 'other', 99, 1, 1);

-- 5.2 系统默认分类 - 收入类
INSERT INTO `category` (`name`, `type`, `icon`, `sort_order`, `is_system`, `status`) VALUES
-- 收入分类
('工资', 'income', 'salary', 1, 1, 1),
('奖金', 'income', 'bonus', 2, 1, 1),
('投资收益', 'income', 'investment', 3, 1, 1),
('兼职', 'income', 'parttime', 4, 1, 1),
('红包', 'income', 'redpacket', 5, 1, 1),
('报销', 'income', 'reimbursement', 6, 1, 1),
('其他收入', 'income', 'other', 99, 1, 1);

-- =====================================================
-- 6. 视图（可选，用于简化查询）
-- =====================================================

-- 6.1 交易明细视图（包含关联信息）
DROP VIEW IF EXISTS `v_transaction_detail`;
CREATE VIEW `v_transaction_detail` AS
SELECT 
    t.id,
    t.family_id,
    t.transaction_date,
    t.transaction_time,
    t.type,
    t.amount,
    t.description,
    t.merchant,
    t.tags,
    t.images,
    t.is_periodic,
    t.is_confirmed,
    t.created_at,
    f.family_name,
    u.username AS creator_name,
    u.nickname AS creator_nickname,
    c.name AS category_name,
    c.icon AS category_icon,
    fa.name AS from_account_name,
    fa.type AS from_account_type,
    ta.name AS to_account_name,
    ta.type AS to_account_type,
    fm.nickname AS member_nickname
FROM `transaction` t
LEFT JOIN `family` f ON t.family_id = f.id
LEFT JOIN `user` u ON t.creator_id = u.id
LEFT JOIN `category` c ON t.category_id = c.id
LEFT JOIN `account` fa ON t.from_account_id = fa.id
LEFT JOIN `account` ta ON t.to_account_id = ta.id
LEFT JOIN `family_member` fm ON t.member_id = fm.id
WHERE t.is_deleted = 0;

-- 6.2 预算执行概览视图
DROP VIEW IF EXISTS `v_budget_overview`;
CREATE VIEW `v_budget_overview` AS
SELECT 
    be.id,
    be.budget_id,
    be.family_id,
    be.period_start,
    be.period_end,
    be.planned_amount,
    be.actual_amount,
    be.predicted_amount,
    be.usage_rate,
    be.predicted_rate,
    be.status,
    b.name AS budget_name,
    b.budget_type,
    b.warning_threshold,
    b.danger_threshold,
    f.family_name
FROM `budget_execution` be
LEFT JOIN `budget` b ON be.budget_id = b.id
LEFT JOIN `family` f ON be.family_id = f.id;

-- =====================================================
-- 7. 存储过程（可选）
-- =====================================================

-- 7.1 计算预算执行情况
DELIMITER //
DROP PROCEDURE IF EXISTS `sp_calculate_budget_execution`//
CREATE PROCEDURE `sp_calculate_budget_execution`(IN p_budget_id BIGINT)
BEGIN
    DECLARE v_family_id BIGINT;
    DECLARE v_budget_type VARCHAR(20);
    DECLARE v_target_id BIGINT;
    DECLARE v_amount DECIMAL(15,2);
    DECLARE v_period_start DATE;
    DECLARE v_period_end DATE;
    DECLARE v_actual_amount DECIMAL(15,2) DEFAULT 0;
    DECLARE v_usage_rate DECIMAL(5,4) DEFAULT 0;
    
    -- 获取预算信息
    SELECT family_id, budget_type, target_id, amount, start_date, end_date
    INTO v_family_id, v_budget_type, v_target_id, v_amount, v_period_start, v_period_end
    FROM `budget` WHERE id = p_budget_id;
    
    -- 计算实际支出
    IF v_budget_type = 'category' THEN
        SELECT IFNULL(SUM(amount), 0) INTO v_actual_amount
        FROM `transaction`
        WHERE family_id = v_family_id
          AND category_id = v_target_id
          AND type = 'expense'
          AND transaction_date BETWEEN v_period_start AND v_period_end
          AND is_deleted = 0;
    ELSEIF v_budget_type = 'account' THEN
        SELECT IFNULL(SUM(amount), 0) INTO v_actual_amount
        FROM `transaction`
        WHERE family_id = v_family_id
          AND from_account_id = v_target_id
          AND type = 'expense'
          AND transaction_date BETWEEN v_period_start AND v_period_end
          AND is_deleted = 0;
    ELSE
        SELECT IFNULL(SUM(amount), 0) INTO v_actual_amount
        FROM `transaction`
        WHERE family_id = v_family_id
          AND type = 'expense'
          AND transaction_date BETWEEN v_period_start AND v_period_end
          AND is_deleted = 0;
    END IF;
    
    -- 计算使用率
    IF v_amount > 0 THEN
        SET v_usage_rate = v_actual_amount / v_amount;
    END IF;
    
    -- 更新或插入执行记录
    INSERT INTO `budget_execution` (budget_id, family_id, period_start, period_end, planned_amount, actual_amount, usage_rate, status, last_calculated_at)
    VALUES (p_budget_id, v_family_id, v_period_start, v_period_end, v_amount, v_actual_amount, v_usage_rate, 
            CASE 
                WHEN v_usage_rate >= 1.1 THEN 'danger'
                WHEN v_usage_rate >= 0.8 THEN 'warning'
                ELSE 'normal'
            END,
            NOW())
    ON DUPLICATE KEY UPDATE 
        actual_amount = v_actual_amount,
        usage_rate = v_usage_rate,
        status = CASE 
                    WHEN v_usage_rate >= 1.1 THEN 'danger'
                    WHEN v_usage_rate >= 0.8 THEN 'warning'
                    ELSE 'normal'
                 END,
        last_calculated_at = NOW();
END//
DELIMITER ;

-- =====================================================
-- 8. 索引优化建议
-- =====================================================
-- 以下索引根据实际查询情况可进一步优化：
-- 1. 交易表按家庭+日期组合查询频繁，已添加组合索引
-- 2. 如需按金额范围查询，可考虑添加金额索引
-- 3. 大数据量时可考虑分区表（按年月分区）

-- =====================================================
-- 完成提示
-- =====================================================
-- 数据库初始化完成！
-- 包含表: user, family, family_member, account, category, 
--         transaction, periodic_template, budget, budget_execution,
--         operation_log, websocket_session
-- 包含视图: v_transaction_detail, v_budget_overview
-- 包含存储过程: sp_calculate_budget_execution
-- 包含默认数据: 系统默认分类

