-- 作品表 work：作品画廊（增删改查，仅博主维护）
CREATE TABLE IF NOT EXISTS `work` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`       varchar(100) NOT NULL                COMMENT '作品标题',
  `description` varchar(500) NOT NULL DEFAULT ''     COMMENT '作品介绍',
  `year`        varchar(8)   NOT NULL DEFAULT ''     COMMENT '展示时间（如 2026）',
  `tags`        varchar(255) NOT NULL DEFAULT ''     COMMENT '标签，英文逗号分隔',
  `link`        varchar(255) NOT NULL DEFAULT ''     COMMENT '外链地址',
  `link_label`  varchar(50)  NOT NULL DEFAULT ''     COMMENT '外链按钮文案',
  `images`      text                                 COMMENT '图片 URL，JSON 数组',
  `sort`        int          NOT NULL DEFAULT 0      COMMENT '排序（升序）',
  `deleted`     tinyint      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0/1',
  `created_at`  datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作品表';

-- 初始数据：现有 5 个作品（图片走本地静态资源，后续新增图片上传 OSS）
INSERT INTO `work`
  (`title`, `description`, `year`, `tags`, `link`, `link_label`, `images`, `sort`)
VALUES
  ('Mixl 的博客',
   '个人博客全栈项目：Spring Boot + Vue3，涵盖文章归档、3D 螺旋书架、计划系统与 AGENT 智能写作台，从 0 到 1 持续打磨。',
   '2026', 'Spring Boot,Vue3,MyBatis-Plus,Redis',
   'https://github.com', '源码',
   '["/works/blog-1.jpg","/works/blog-2.jpg"]', 10),

  ('RAG 知识库',
   '基于 OSS 语料的检索增强问答系统：文档管理、向量化与语义检索（建设中）。',
   '2026', 'Spring AI,向量检索,OSS',
   '', '建设中',
   '["/works/rag-1.jpg","/works/rag-2.jpg"]', 20),

  ('AGENT 写作台',
   '流式 AI 对话 + 工具调用：文章管理、时间工具、体验权限体系与 20 轮对话配额。',
   '2026', 'Spring AI,SSE,Tool Calling',
   '', '站内功能',
   '["/works/agent-1.jpg","/works/agent-2.jpg"]', 30),

  ('螺旋书架',
   '纯 CSS 3D 归档书架：转塔入场、书籍依次落位、拖拽惯性旋转，把归档页变成可玩的场景。',
   '2026', 'CSS 3D,Vue,动画',
   '', '站内页面',
   '["/works/shelf-1.jpg","/works/shelf-2.jpg"]', 40),

  ('分布式锁实验场',
   '从 Redis 单机锁到 Redisson 源码级实战的技术文章系列与示例代码库。',
   '2025', 'Redis,Redisson,并发',
   '', '文章系列',
   '["/works/lock-1.jpg","/works/lock-2.jpg"]', 50);
