# 接口文档（API）

> 统一前缀 `/api`，统一响应结构见 `README.md`。
> 标注 🔒 的接口需要携带 `Authorization: Bearer <token>`。

---

## 目录

1. [认证 /api/auth](#1-认证-apiauth)
2. [个人资料 /api/profile](#2-个人资料-apiprofile)
3. [文章 /api/articles](#3-文章-apiarticles)
4. [分类与标签](#4-分类与标签)
5. [统计 /api/stats](#5-统计-apistats)
6. [计划 /api/plans](#6-计划-apiplans)
7. [站点配置 /api/config](#7-站点配置-apiconfig)
8. [AGENT /api/agent](#8-agent-apiagent)

---

## 1. 认证 `/api/auth`

### 1.1 登录

- **POST** `/api/auth/login`
- 无需登录

**请求体**

```json
{
  "username": "mixl",
  "password": "mixl@163.com"
}
```

**响应 `data`**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "expireIn": 604800,
  "user": {
    "id": 1,
    "username": "admin",
    "nickname": "Mixl",
    "avatar": "/uploads/avatar.png"
  }
}
```

| 字段 | 说明 |
|---|---|
| token | Bearer Token，后续请求放请求头 |
| expireIn | 有效期（秒），默认 7 天 |

**错误**：`1001` 账号或密码错误

### 1.2 退出登录 🔒

- **POST** `/api/auth/logout`

**响应 `data`**：`null`（删除 Redis 中 Token）

### 1.3 获取当前登录用户 🔒

- **GET** `/api/auth/me`

**响应 `data`**

```json
{
  "id": 1,
  "username": "mixl",
  "nickname": "Mixl",
  "avatar": "/uploads/avatar.png"
}
```

---

## 2. 个人资料 `/api/profile`

### 2.1 获取个人资料

- **GET** `/api/profile`
- 用途：导航头像、首页名片、关于页

**响应 `data`**

```json
{
  "name": "Mixl",
  "intro": "我是Mixl，喜欢把复杂问题写成清楚的文字。……",
  "email": "hello@example.com",
  "github": "@mixl",
  "avatar": "https://picsum.photos/id/1005/100/100",
  "aboutAvatar": "https://picsum.photos/id/1025/300/300",
  "blogTitle": "Mixl的博客",
  "blogSubtitle": "记录技术实践、读书思考与日常复盘。"
}
```

### 2.2 更新个人资料 🔒

- **PUT** `/api/profile`

**请求体**：同上可编辑字段（name / intro / email / github / avatar / aboutAvatar）

### 2.3 获取时间线

- **GET** `/api/profile/timeline`
- 用途：关于页时间线

**响应 `data`**

```json
[
  { "id": 1, "year": "2024", "content": "开始独立写作", "image": "https://..." },
  { "id": 2, "year": "2025", "content": "搭建个人博客", "image": "https://..." },
  { "id": 3, "year": "2026", "content": "持续输出长期记录", "image": "https://..." }
]
```

### 2.4 新增 / 修改 / 删除时间线 🔒

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/profile/timeline` | 新增 |
| PUT | `/api/profile/timeline/{id}` | 修改 |
| DELETE | `/api/profile/timeline/{id}` | 删除 |

---

## 3. 文章 `/api/articles`

### 3.1 文章列表（分页 + 搜索）

- **GET** `/api/articles`
- 用途：文章列表页（关键词搜索）

**查询参数**

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| page | int | 否 | 默认 1 |
| size | int | 否 | 默认 10 |
| keyword | string | 否 | 匹配标题 / 摘要 / 标签名 |
| category | string | 否 | 分类名筛选 |
| tag | string | 否 | 标签名筛选 |

**响应 `data`**

```json
{
  "records": [
    {
      "id": 1,
      "title": "Redis 大 Key 治理思路总结",
      "summary": "梳理生产中大key产生原因、检测方案和优化手段。",
      "category": "技术",
      "tags": ["Redis", "缓存"],
      "date": "2026-10-10",
      "viewCount": 1024
    }
  ],
  "total": 6,
  "page": 1,
  "size": 10
}
```

### 3.2 最新文章

- **GET** `/api/articles/latest`
- 用途：首页「最新文章」

**查询参数**：`limit`（默认 3）

**响应 `data`**：文章简要数组（同上 `records` 元素结构）

### 3.3 文章详情

- **GET** `/api/articles/{id}`
- 用途：文章详情页；不存在返回 `2001`

**响应 `data`**

```json
{
  "id": 1,
  "title": "Redis 大 Key 治理思路总结",
  "summary": "……",
  "content": "<h2>什么是大 Key</h2>……",
  "category": "技术",
  "tags": ["Redis", "缓存"],
  "date": "2026-10-10",
  "viewCount": 1024,
  "prev": { "id": 2, "title": "RabbitMQ 延迟队列实践" },
  "next": { "id": 3, "title": "软考高级备考经验" }
}
```

| 字段 | 说明 |
|---|---|
| content | HTML 正文（与前端 `.article-prose` 排版配套） |
| prev | 上一篇（列表中前一篇），无则 `null` |
| next | 下一篇，无则 `null` |

> 浏览量：服务端自增 `viewCount`，可选 Redis 计数异步落库。

### 3.4 归档

- **GET** `/api/articles/archive`
- 用途：归档页，按年分组、组内按时间倒序

**响应 `data`**

```json
[
  {
    "year": "2026",
    "count": 4,
    "items": [
      { "id": 1, "month": "10月", "title": "Redis 大 Key 治理思路总结" },
      { "id": 2, "month": "10月", "title": "RabbitMQ 延迟队列实践" }
    ]
  },
  {
    "year": "2025",
    "count": 2,
    "items": [
      { "id": 5, "month": "12月", "title": "个人博客搭建记录" }
    ]
  }
]
```

### 3.5 发布文章 🔒（管理）

- **POST** `/api/articles`

**请求体**

```json
{
  "title": "新文章标题",
  "summary": "摘要",
  "content": "<p>HTML 正文</p>",
  "category": "技术",
  "tags": ["Redis", "缓存"],
  "status": 1
}
```

| 字段 | 说明 |
|---|---|
| status | 0 草稿 / 1 发布 / 2 置顶 |

### 3.6 修改文章 🔒

- **PUT** `/api/articles/{id}`，请求体同 3.5

### 3.7 删除文章 🔒

- **DELETE** `/api/articles/{id}`

### 3.8 富文本图片上传 🔒（配合编辑器）

- **POST** `/api/articles/upload`
- `multipart/form-data`，字段名 `file`，仅图片，≤ 5MB

**响应 `data`**

```json
{ "url": "/uploads/2026/11/27/xxxx.png" }
```

---

## 4. 分类与标签

### 4.1 分类列表

- **GET** `/api/categories`

**响应 `data`**

```json
[
  { "id": 1, "name": "技术", "articleCount": 4 },
  { "id": 2, "name": "随笔", "articleCount": 2 }
]
```

### 4.2 标签列表

- **GET** `/api/tags`
- 用途：文章卡片标签展示（标签页已改为计划页，此接口仅服务于文章元数据）

**响应 `data`**

```json
[
  { "id": 1, "name": "Redis", "articleCount": 5 },
  { "id": 2, "name": "MySQL", "articleCount": 4 }
]
```

---

## 5. 统计 `/api/stats`

### 5.1 首页统计

- **GET** `/api/stats`

**响应 `data`**

```json
{
  "articleCount": 6,
  "planCount": 6,
  "archiveYearCount": 2,
  "categoryCount": 2
}
```

---

## 6. 计划 `/api/plans`

### 6.1 计划列表

- **GET** `/api/plans`
- 用途：计划页列表 + 首页「近期计划」

**查询参数**

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| status | string | 否 | `not_started` / `doing` / `done`，不传为全部 |
| limit | int | 否 | 首页预览传 3 |

**响应 `data`**（数组）

```json
[
  {
    "id": 1,
    "title": "软考高级备考冲刺",
    "start": "2026-01",
    "end": "2026-06",
    "goal": "通过系统分析师考试，论文拿到 45+",
    "progress": 65,
    "status": "doing"
  }
]
```

### 6.2 新建计划 🔒

- **POST** `/api/plans`

**请求体**

```json
{
  "title": "软考高级备考冲刺",
  "start": "2026-01",
  "end": "2026-06",
  "goal": "通过系统分析师考试",
  "progress": 0,
  "status": "not_started"
}
```

### 6.3 更新计划（含进度） 🔒

- **PUT** `/api/plans/{id}`
- 用途：计划页「调整进度」弹窗保存

**请求体**（可只传改动字段）

```json
{
  "progress": 75,
  "status": "doing"
}
```

**业务规则（服务端执行）**

- `progress == 100` → 强制 `status = done`
- `status == done` 且 `progress < 100` → 回退为 `doing`
- `progress > 0` 且 `status == not_started` → 自动改为 `doing`

### 6.4 删除计划 🔒

- **DELETE** `/api/plans/{id}`

---

## 7. 站点配置 `/api/config`

### 7.1 获取公开配置

- **GET** `/api/config`
- 用途：首页 Hero 标题/副标题、AGENT 欢迎语与建议问题

**响应 `data`**

```json
{
  "heroTitle": "你好，欢迎来到我的博客 ✨",
  "heroSubtitle": "记录技术实践、读书思考与日常复盘。",
  "agentWelcomeTitle": "你好，我是 Mixl 的 AI 写作助手 👋",
  "agentWelcomeDesc": "可以和我聊聊技术问题……",
  "agentSuggestions": [
    "帮我写一篇 Redis 大 Key 治理的文章",
    "讲讲 MQ 延迟队列的实现原理",
    "软考高级备考该怎么规划？"
  ]
}
```

### 7.2 修改配置 🔒

- **PUT** `/api/config`，请求体为可编辑键值

---

## 8. AGENT `/api/agent`

> 对话能力基于 **Spring AI**；会话与消息落 MySQL，上下文缓存落 Redis。
> 文件上传服务于 ChatInput 的附件按钮；真实解析（pdf/word 抽文）可后置。

### 8.1 会话列表 🔒

- **GET** `/api/agent/sessions`
- 用途：侧栏历史会话，按更新时间倒序

**响应 `data`**（数组）

```json
[
  { "id": 1, "name": "Redis 大 Key 治理文章", "time": "刚刚", "updatedAt": "2026-11-27 15:00:00" },
  { "id": 2, "name": "MQ 延迟队列调研", "time": "昨天", "updatedAt": "2026-11-26 10:00:00" }
]
```

> `time` 为相对时间（前端也可只用 `updatedAt` 自行格式化，二者可只返回后者）。

### 8.2 新建会话 🔒

- **POST** `/api/agent/sessions`

**请求体**（可空）

```json
{ "name": "新会话" }
```

**响应 `data`**：会话对象；不传 name 时服务端默认「新会话」。

### 8.3 删除会话 🔒

- **DELETE** `/api/agent/sessions/{id}`
- 级联删除该会话全部消息；不存在返回 `4001`

### 8.4 会话消息列表 🔒

- **GET** `/api/agent/sessions/{id}/messages`

**查询参数**：`page`（默认 1）、`size`（默认 50，按时间正序返回）

**响应 `data`**

```json
{
  "records": [
    {
      "id": 101,
      "role": "user",
      "content": "帮我写一篇 Redis 大 Key 治理的文章",
      "files": [{ "name": "需求.txt", "url": "/uploads/2026/11/27/xxx.txt" }],
      "time": "10:21"
    },
    {
      "id": 102,
      "role": "ai",
      "content": "好的，这篇可以这样组织：\n1️⃣ ……",
      "files": [],
      "time": "10:21"
    }
  ],
  "total": 2,
  "page": 1,
  "size": 50
}
```

| 字段 | 说明 |
|---|---|
| role | `user` / `ai` |
| files | 用户消息附件列表，无则 `[]` |

### 8.5 发送消息（AI 对话） 🔒

- **POST** `/api/agent/chat`
- 用途：输入框发送 / 点击建议问题；Spring AI 生成回复
- 前端现有预留调用见 `frontend/src/api/agent.js`

**请求体**

```json
{
  "sessionId": 1,
  "message": "帮我写一篇 Redis 大 Key 治理的文章",
  "files": [
    { "name": "需求.txt", "url": "/uploads/2026/11/27/xxx.txt" }
  ]
}
```

| 字段 | 必填 | 说明 |
|---|---|---|
| sessionId | 否 | 不传则自动创建新会话并返回 id |
| message | 是* | 文本；纯文件发送时可为空串 |
| files | 否 | 先上传得到 url 再引用 |

**响应 `data`**

```json
{
  "sessionId": 1,
  "messageId": 103,
  "content": "好的，这篇可以这样组织：\n1️⃣ 什么是大 Key……",
  "time": "10:22"
}
```

**错误**：`4002` AI 服务调用失败（超时 / 鉴权 / 额度）

**处理流程（服务端）**

1. 校验会话归属；用户消息落库
2. 从 Redis 读取该 `sessionId` 的历史上下文
3. 组装 Spring AI Prompt（含系统人设：AI 写作助手；含历史消息；含附件摘要）
4. 调用模型生成回复；AI 消息落库
5. 更新 Redis 上下文（建议保留最近 20 轮）与会话 `updatedAt` / 首条消息自动命名
6. 返回回复

**扩展（可选，二期）**：`POST` + `Accept: text/event-stream` 返回 SSE 流式输出，接口路径不变，响应改为事件流 `delta` 片段。

### 8.6 上传附件 🔒

- **POST** `/api/agent/upload`
- `multipart/form-data`，字段名 `file`，可由前端多次调用

**限制**：`.doc .docx .pdf .jpg .jpeg .png .gif .webp .txt .md`；≤ 10MB

**响应 `data`**

```json
{
  "name": "需求.txt",
  "url": "/uploads/2026/11/27/8f3a....txt",
  "size": 2048
}
```

**错误**：`5001` 类型不支持 / `5002` 超过大小

---

## 附：前端对接点速查

| 前端文件 | 使用接口 |
|---|---|
| `mock/index.js`（待替换为 api 层） | 全部只读接口 |
| `views/HomeView.vue` | `/articles/latest`、`/stats`、`/plans?limit=3`、`/config`、`/profile` |
| `views/ArticleView.vue` | `/articles`（keyword） |
| `views/ArticleDetailView.vue` | `/articles/{id}`（含 prev/next） |
| `views/ArchiveView.vue` | `/articles/archive` |
| `views/PlanView.vue` | `/plans` CRUD |
| `views/AboutView.vue` | `/profile`、`/profile/timeline` |
| `views/WorkspaceView.vue` | `/agent/sessions*`、`/agent/chat`、`/agent/upload` |
| `api/agent.js` | `/agent/chat`（已预留） |
| `components/NavBar.vue` | `/profile`（头像）、`/auth/me` |
