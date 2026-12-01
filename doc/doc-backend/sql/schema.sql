-- =====================================================
-- 个人博客 后端建库建表脚本
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- 配套文档：doc/doc-backend/DATABASE.md
-- =====================================================

CREATE DATABASE IF NOT EXISTS person_blog
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE person_blog;

-- ----------------------------
-- 1. 用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`      VARCHAR(50)  NOT NULL COMMENT '登录名',
  `password`      VARCHAR(100) NOT NULL COMMENT 'BCrypt密码哈希',
  `nickname`      VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `email`         VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `github`        VARCHAR(100) DEFAULT NULL COMMENT 'GitHub，如 @mixl',
  `intro`         TEXT COMMENT '个人简介',
  `about_avatar`  VARCHAR(255) DEFAULT NULL COMMENT '关于页大头像',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0停用',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB COMMENT='用户表';

-- ----------------------------
-- 2. 分类表
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `name`       VARCHAR(50) NOT NULL COMMENT '分类名',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB COMMENT='文章分类表';

-- ----------------------------
-- 3. 标签表
-- ----------------------------
DROP TABLE IF EXISTS `tag`;
CREATE TABLE `tag` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `name`       VARCHAR(50) NOT NULL COMMENT '标签名',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB COMMENT='文章标签表';

-- ----------------------------
-- 4. 文章表
-- ----------------------------
DROP TABLE IF EXISTS `article`;
CREATE TABLE `article` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT       NOT NULL COMMENT '作者',
  `category_id`  BIGINT       DEFAULT NULL COMMENT '分类',
  `title`        VARCHAR(200) NOT NULL COMMENT '标题',
  `summary`      VARCHAR(500) DEFAULT NULL COMMENT '摘要',
  `content`      MEDIUMTEXT   COMMENT 'HTML正文',
  `cover`        VARCHAR(255) DEFAULT NULL COMMENT '封面图',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '0草稿 1发布 2置顶',
  `view_count`   INT          NOT NULL DEFAULT 0 COMMENT '浏览量',
  `published_at` DATETIME     DEFAULT NULL COMMENT '发布时间',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_category` (`category_id`),
  KEY `idx_status_published` (`status`, `published_at`),
  KEY `idx_published` (`published_at`)
) ENGINE=InnoDB COMMENT='文章表';

-- ----------------------------
-- 5. 文章-标签关联表
-- ----------------------------
DROP TABLE IF EXISTS `article_tag`;
CREATE TABLE `article_tag` (
  `article_id` BIGINT NOT NULL,
  `tag_id`     BIGINT NOT NULL,
  PRIMARY KEY (`article_id`, `tag_id`),
  KEY `idx_tag` (`tag_id`)
) ENGINE=InnoDB COMMENT='文章标签关联表';

-- ----------------------------
-- 6. 计划表
-- ----------------------------
DROP TABLE IF EXISTS `plan`;
CREATE TABLE `plan` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT       NOT NULL COMMENT '归属用户',
  `title`      VARCHAR(200) NOT NULL COMMENT '计划标题',
  `goal`       VARCHAR(500) DEFAULT NULL COMMENT '目标',
  `start_date` DATE         NOT NULL COMMENT '开始日期（前端yyyy-MM取当月1日）',
  `end_date`   DATE         NOT NULL COMMENT '结束日期',
  `progress`   INT          NOT NULL DEFAULT 0 COMMENT '进度0-100',
  `status`     VARCHAR(20)  NOT NULL DEFAULT 'not_started' COMMENT 'not_started/doing/done',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB COMMENT='计划表';

-- ----------------------------
-- 7. AGENT 会话表
-- ----------------------------
DROP TABLE IF EXISTS `chat_session`;
CREATE TABLE `chat_session` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT      NOT NULL COMMENT '归属用户',
  `title`      VARCHAR(100) NOT NULL DEFAULT '新会话' COMMENT '会话名',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_updated` (`user_id`, `updated_at`)
) ENGINE=InnoDB COMMENT='AGENT会话表';

-- ----------------------------
-- 8. AGENT 消息表
-- ----------------------------
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT,
  `session_id` BIGINT      NOT NULL COMMENT '会话ID',
  `role`       VARCHAR(10) NOT NULL COMMENT 'user/ai',
  `content`    TEXT        COMMENT '消息内容',
  `files`      JSON        COMMENT '附件 [{name,url}]',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`, `id`)
) ENGINE=InnoDB COMMENT='AGENT消息表';

-- ----------------------------
-- 9. 上传文件记录表
-- ----------------------------
DROP TABLE IF EXISTS `file_upload`;
CREATE TABLE `file_upload` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT       NOT NULL COMMENT '上传者',
  `original_name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
  `stored_name`   VARCHAR(255) NOT NULL COMMENT '落盘文件名',
  `path`          VARCHAR(500) NOT NULL COMMENT '访问路径 /uploads/...',
  `size`          BIGINT       NOT NULL COMMENT '字节数',
  `ext`           VARCHAR(20)  NOT NULL COMMENT '后缀',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='上传文件记录表';

-- ----------------------------
-- 10. 时间线表
-- ----------------------------
DROP TABLE IF EXISTS `timeline`;
CREATE TABLE `timeline` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `year`       VARCHAR(10)  NOT NULL COMMENT '年份如2024',
  `content`    VARCHAR(200) NOT NULL COMMENT '事件描述',
  `image`      VARCHAR(255) DEFAULT NULL COMMENT '配图',
  `sort`       INT          NOT NULL DEFAULT 0 COMMENT '越大越靠前',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB COMMENT='关于页时间线表';

-- ----------------------------
-- 11. 站点配置表
-- ----------------------------
DROP TABLE IF EXISTS `site_config`;
CREATE TABLE `site_config` (
  `id`           BIGINT      NOT NULL AUTO_INCREMENT,
  `config_key`   VARCHAR(50) NOT NULL COMMENT '配置键',
  `config_value` TEXT        COMMENT '配置值',
  `updated_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`config_key`)
) ENGINE=InnoDB COMMENT='站点配置键值表';

-- =====================================================
-- 初始数据
-- =====================================================

-- 默认管理员（密码为 BCrypt 哈希，原文 123456，上线务必修改）
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `email`, `github`, `intro`) VALUES
('admin',
 '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi',
 'Mixl',
 'Mixl13@163.com',
 '@mixl',
 '我是Mixl，喜欢把复杂问题写成清楚的文字。这个博客用来记录工程实践、阅读复盘和生活观察。');

-- 分类
INSERT INTO `category` (`name`) VALUES ('技术'), ('随笔');

-- 标签
INSERT INTO `tag` (`name`) VALUES
('Redis'), ('MySQL'), ('MQ'), ('Java'), ('软考'),
('前端'), ('随笔'), ('Linux'), ('架构'), ('DevOps');

-- 站点配置
INSERT INTO `site_config` (`config_key`, `config_value`) VALUES
('hero_title',        '你好，欢迎来到我的博客 ✨'),
('hero_subtitle',     '记录技术实践、读书思考与日常复盘。'),
('agent_welcome_title', '你好，我是 Mixl 的 AI 写作助手 👋'),
('agent_welcome_desc',  '可以和我聊聊技术问题，也可以让我帮你起草文章；当然，你也可以随时切换到手写模式自己写。'),
('agent_suggestions',   '["帮我写一篇 Redis 大 Key 治理的文章","讲讲 MQ 延迟队列的实现原理","软考高级备考该怎么规划？"]'),
('blog_title',         'Mixl的博客');

-- 时间线
INSERT INTO `timeline` (`year`, `content`, `image`, `sort`) VALUES
('2026', '持续输出长期记录', 'https://picsum.photos/id/1005/100/100', 3),
('2025', '搭建个人博客',   'https://picsum.photos/id/1025/100/100', 2),
('2024', '开始独立写作',   'https://picsum.photos/id/1025/100/100', 1);
