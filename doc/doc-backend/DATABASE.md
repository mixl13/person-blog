# 数据库设计（MySQL + Redis）

> MySQL：业务持久化；Redis：登录态、缓存、AI 对话上下文、计数。
> 建表脚本：`sql/schema.sql`。

---

## 一、MySQL 设计

### 1.1 库与字符集

```sql
CREATE DATABASE IF NOT EXISTS person_blog
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
```

- 库名：`person_blog`
- 字符集：`utf8mb4`（支持 emoji，AGENT 回复含大量 emoji）
- 表引擎：InnoDB

### 1.2 ER 关系（文字版）

```
user 1 ──── n article n ──── n tag
                │  (article_tag 关联)
                │
                └─ 1 category

user 1 ──── n plan
user 1 ──── n chat_session 1 ──── n chat_message
user 1 ──── n file_upload

timeline、site_config：全局单行/少量配置，不强关联 user
```

### 1.3 表清单

| 表名 | 说明 | 对应接口 |
|---|---|---|
| `sys_user` | 用户（博主/管理员） | `/api/auth`、`/api/profile` |
| `category` | 文章分类 | `/api/categories` |
| `tag` | 文章标签 | `/api/tags` |
| `article` | 文章 | `/api/articles` |
| `article_tag` | 文章-标签多对多 | 同上 |
| `plan` | 计划 | `/api/plans` |
| `chat_session` | AGENT 会话 | `/api/agent/sessions` |
| `chat_message` | AGENT 消息 | `/api/agent/sessions/{id}/messages`、`chat` |
| `file_upload` | 上传文件登记 | `/api/agent/upload` 等 |
| `timeline` | 关于页时间线 | `/api/profile/timeline` |
| `site_config` | 站点配置键值 | `/api/config` |

### 1.4 字段明细

#### sys_user 用户表

| 字段 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| id | BIGINT PK | 否 | 自增 | |
| username | VARCHAR(50) | 否 | | 登录名，唯一 |
| password | VARCHAR(100) | 否 | | BCrypt 哈希 |
| nickname | VARCHAR(50) | 是 | | 昵称（展示名） |
| avatar | VARCHAR(255) | 是 | | 头像 URL |
| email | VARCHAR(100) | 是 | | |
| github | VARCHAR(100) | 是 | | 如 `@mixl` |
| intro | TEXT | 是 | | 个人简介（关于页） |
| about_avatar | VARCHAR(255) | 是 | | 关于页大头像 |
| status | TINYINT | 否 | 1 | 1 正常 / 0 停用 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | |
| updated_at | DATETIME | 否 | CURRENT_TIMESTAMP ON UPDATE | |

#### category 分类表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | |
| name | VARCHAR(50) UNIQUE | 分类名 |
| created_at | DATETIME | |

#### tag 标签表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | |
| name | VARCHAR(50) UNIQUE | 标签名 |
| created_at | DATETIME | |

#### article 文章表

| 字段 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| id | BIGINT PK | 否 | 自增 | |
| user_id | BIGINT | 否 | | 作者，→ sys_user.id |
| category_id | BIGINT | 是 | | → category.id |
| title | VARCHAR(200) | 否 | | |
| summary | VARCHAR(500) | 是 | | 摘要 |
| content | MEDIUMTEXT | 是 | | HTML 正文 |
| cover | VARCHAR(255) | 是 | | 封面（预留） |
| status | TINYINT | 否 | 1 | 0 草稿 / 1 发布 / 2 置顶 |
| view_count | INT | 否 | 0 | 浏览量 |
| published_at | DATETIME | 是 | | 发布时间（列表排序、归档取年月） |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | |
| updated_at | DATETIME | 否 | ON UPDATE | |

**索引**

- `idx_user (user_id)`
- `idx_category (category_id)`
- `idx_status_published (status, published_at)` —— 列表主查询
- `idx_published (published_at)` —— 归档

#### article_tag 关联表

| 字段 | 类型 | 说明 |
|---|---|---|
| article_id | BIGINT | 联合主键 |
| tag_id | BIGINT | 联合主键 |

索引：主键 `(article_id, tag_id)`；另建 `idx_tag (tag_id)` 供按标签反查。

#### plan 计划表

| 字段 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| id | BIGINT PK | 否 | 自增 | |
| user_id | BIGINT | 否 | | 归属用户 |
| title | VARCHAR(200) | 否 | | 计划标题 |
| goal | VARCHAR(500) | 是 | | 目标 |
| start_date | DATE | 否 | | 对应前端 `start`（yyyy-MM 存为当月 1 日） |
| end_date | DATE | 否 | | 对应前端 `end` |
| progress | INT | 否 | 0 | 0~100 |
| status | VARCHAR(20) | 否 | not_started | `not_started` / `doing` / `done` |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | |
| updated_at | DATETIME | 否 | ON UPDATE | |

**索引**：`idx_user_status (user_id, status)`

> 进度联动规则见 `API.md` 6.3，由 Service 层保证，不依赖触发器。

#### chat_session AGENT 会话表

| 字段 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| id | BIGINT PK | 否 | 自增 | |
| user_id | BIGINT | 否 | | |
| title | VARCHAR(100) | 否 | 新会话 | 首条用户消息自动截断命名 |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | |
| updated_at | DATETIME | 否 | ON UPDATE | 列表排序依据 |

**索引**：`idx_user_updated (user_id, updated_at)`

#### chat_message 消息表

| 字段 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| id | BIGINT PK | 否 | 自增 | |
| session_id | BIGINT | 否 | | → chat_session.id |
| role | VARCHAR(10) | 否 | | `user` / `ai` |
| content | TEXT | 是 | | 消息正文 |
| files | JSON | 是 | | 附件数组 `[{name,url}]` |
| created_at | DATETIME | 否 | CURRENT_TIMESTAMP | |

**索引**：`idx_session_id (session_id, id)` —— 按会话分页正序拉取

#### file_upload 上传记录表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | |
| user_id | BIGINT | 上传者 |
| original_name | VARCHAR(255) | 原始文件名 |
| stored_name | VARCHAR(255) | 落盘文件名（uuid） |
| path | VARCHAR(500) | 相对路径，如 `/uploads/2026/11/27/xx.txt` |
| size | BIGINT | 字节数 |
| ext | VARCHAR(20) | 后缀 |
| created_at | DATETIME | |

**索引**：`idx_user (user_id)`

#### timeline 时间线表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | |
| year | VARCHAR(10) | 如 `2024` |
| content | VARCHAR(200) | 事件描述 |
| image | VARCHAR(255) | 配图 URL |
| sort | INT | 排序，越大越靠前 |
| created_at | DATETIME | |

#### site_config 站点配置表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | |
| config_key | VARCHAR(50) UNIQUE | 键名 |
| config_value | TEXT | 值（JSON 或纯文本） |
| updated_at | DATETIME | |

**预置键**

| config_key | 说明 |
|---|---|
| hero_title | 首页主标题 |
| hero_subtitle | 首页副标题 |
| agent_welcome_title | AGENT 欢迎卡标题 |
| agent_welcome_desc | AGENT 欢迎卡描述 |
| agent_suggestions | 建议问题（JSON 数组） |
| blog_title | 站点标题（浏览器标签后缀） |

---

## 二、Redis 设计

### 2.1 Key 规范

统一前缀 `blog:`，格式 `blog:{模块}:{标识}`。

| Key | 类型 | TTL | 说明 |
|---|---|---|---|
| `blog:auth:token:{token}` | String → userId | 7 天 | 登录态；登录即删 |
| `blog:user:{id}` | String(JSON) | 30 分钟 | 用户资料缓存，改资料时删 |
| `blog:article:detail:{id}` | String(JSON) | 10 分钟 | 文章详情；增删改时删 |
| `blog:article:latest:{limit}` | String(JSON) | 5 分钟 | 首页最新文章 |
| `blog:article:list:{hash}` | String(JSON) | 5 分钟 | 列表页缓存，hash = md5(查询参数) |
| `blog:archive` | String(JSON) | 10 分钟 | 归档结果；文章变更时删 |
| `blog:stats` | String(JSON) | 10 分钟 | 首页统计 |
| `blog:tags` | String(JSON) | 10 分钟 | 标签列表（含计数） |
| `blog:config` | String(JSON) | 30 分钟 | 站点配置；PUT 时删 |
| `blog:view:{articleId}` | Hash `field=uv/total` | 1 分钟×定期 | 浏览计数缓冲，定时同步 `view_count` |
| `blog:chat:ctx:{sessionId}` | List(String JSON) | 24 小时 | Spring AI 对话上下文，LTrim 最近 20 轮 |
| `blog:chat:lock:{sessionId}` | String `1` | 10 秒 | 同会话并发发送锁，防重复生成 |

### 2.2 使用场景说明

**① 登录认证**

- 登录成功：`SET blog:auth:token:{token} {userId} EX 604800`
- 拦截器：请求头取 token → 查 Redis → 得 userId →（可选）再查 `blog:user:{id}`

**② 缓存策略：Cache Aside**

- 读：先读 Redis，未命中查 MySQL 并回填
- 写：先更新 MySQL，再删除对应 Redis Key（删除而非更新，避免并发脏写）
- 文章发布/编辑/删除 → 删 `detail`、`latest`、`list:*`、`archive`、`stats`、`tags`

**③ 浏览量**

- 详情页：`HINCRBY blog:view:{id} total 1`
- 定时任务（如每 1 分钟）：读取计数 → 批量 UPDATE `article.view_count` → DEL Key
- 好处：高频读不打 MySQL

**④ AGENT 对话上下文（Spring AI）**

- 发送消息前：`LRANGE blog:chat:ctx:{sessionId} 0 -1` 取历史 → 组装进 Prompt
- 回复成功后：`RPUSH` 新的 user/ai 消息 JSON → `LTRIM` 只保留最近 20 轮（40 条）
- 删除会话：`DEL blog:chat:ctx:{sessionId}`
- TTL 24h：长时间不聊自动过期，不占内存

**⑤ 同会话并发锁**

- `SET blog:chat:lock:{sessionId} 1 NX EX 10`
- 获取失败返回「上一条回复生成中」；回复结束 DEL

---

## 三、Spring AI 对接要点

| 项 | 建议 |
|---|---|
| 依赖 | `spring-ai-starter-model-openai`（OpenAI 兼容协议） |
| 配置 | `spring.ai.openai.base-url`、`api-key`、`chat.options.model` 可切换 DeepSeek / 通义 / 智谱等 |
| 人设 | System Prompt：「你是 Mixl 博客的 AI 写作助手……」存 `site_config` 或 yml |
| 记忆 | 不用内存 ConversationMemory，**自管 Redis List**（见上），服务重启上下文不丢 |
| 文件 | 首期：txt/md 直接读文本注入 Prompt；图片传 Media（模型需支持视觉）；pdf/word 用 Apache Tika 抽文本（二期） |
| 超时 | 建议 60s；失败返回错误码 `4002`，不落 ai 消息或落一条「生成失败」占位 |

---

## 四、容量与索引评估（个人博客量级）

| 表 | 预估量级 | 说明 |
|---|---|---|
| article | < 1000 | 无需分表；现有索引足够 |
| chat_message | 10 万级 | `idx_session_id` 覆盖查询；可按年归档 |
| file_upload | 数千 | 本地磁盘存储，注意定期清理孤儿文件 |

个人博客无需分库分表；慢查询重点监控 `article` 关键词搜索（`title/summary LIKE`），量大后可加 MySQL 全文索引或引入 ES（暂不需要）。
