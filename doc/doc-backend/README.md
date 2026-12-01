# 个人博客 · 后端设计文档

> 对应前端：`frontend/`（Vue 3 + Vite）
> 本文档目录：`doc/doc-backend/`

---

## 一、技术栈

| 项 | 选型 | 版本说明 |
|---|---|---|
| 语言 | Java | **JDK 17** |
| 框架 | Spring Boot | **3.5.x**（Jakarta EE 命名空间） |
| ORM | MyBatis-Plus | 3.5.x |
| 数据库 | MySQL | 8.0+（utf8mb4） |
| 缓存 | Redis | 7.x（Spring Data Redis） |
| AI 能力 | **Spring AI** | 1.0.x（OpenAI 兼容协议，可对接 DeepSeek / 通义 / 智谱等） |
| 认证 | 自研 Token + Redis | 简化 JWT / UUID Token |
| 文件上传 | 本地存储（可扩展对象存储） | word / pdf / 图片 / txt / md |
| 接口文档 | springdoc-openapi | Swagger UI |

**运行约定**

- 后端端口：`8080`（前端 Vite 已配置 `/api` → `http://localhost:8080` 代理）
- 接口统一前缀：`/api`
- 时间格式：`yyyy-MM-dd HH:mm:ss`；仅日期 `yyyy-MM-dd`；年月 `yyyy-MM`

---

## 二、文档目录

| 文件 | 内容 |
|---|---|
| `README.md` | 本文件：总览、技术栈、统一规范 |
| `API.md` | 全模块接口文档（请求/响应示例） |
| `DATABASE.md` | MySQL 表结构设计 + Redis 使用设计 |
| `sql/schema.sql` | 建库建表脚本（可直接执行） |

---

## 三、统一响应格式

**成功：**

```json
{
  "code": 200,
  "message": "success",
  "data": { }
}
```

**失败：**

```json
{
  "code": 400,
  "message": "参数校验失败：标题不能为空",
  "data": null
}
```

**分页数据（`data` 部分）：**

```json
{
  "records": [],
  "total": 0,
  "page": 1,
  "size": 10
}
```

---

## 四、错误码约定

| code | 含义 | HTTP 状态建议 |
|---|---|---|
| 200 | 成功 | 200 |
| 400 | 参数错误 / 业务校验失败 | 400 |
| 401 | 未登录 / Token 失效 | 401 |
| 403 | 无权限 | 403 |
| 404 | 资源不存在 | 404 |
| 500 | 服务器内部错误 | 500 |
| 1001 | 账号或密码错误 | 200 |
| 1002 | 验证码错误 | 200 |
| 2001 | 文章不存在 | 200 |
| 3001 | 计划不存在 | 200 |
| 4001 | 会话不存在 | 200 |
| 4002 | AI 服务调用失败 | 200 |
| 5001 | 文件类型不支持 | 200 |
| 5002 | 文件超过大小限制 | 200 |

---

## 五、通用约定

### 5.1 认证

- 登录成功签发 Token，放入响应体；前端存 localStorage
- 后续请求携带请求头：`Authorization: Bearer <token>`
- Token 与用户信息缓存在 Redis（见 `DATABASE.md`）
- **无需登录即可访问**：文章浏览、归档、统计、关于页等只读接口
- **需要登录**：AGENT 会话、计划写操作、文章发布（管理端）

### 5.2 分页参数

| 参数 | 类型 | 默认 | 说明 |
|---|---|---|---|
| page | int | 1 | 页码，从 1 开始 |
| size | int | 10 | 每页条数 |

### 5.3 文件上传限制

- 允许后缀：`.doc` `.docx` `.pdf` `.jpg` `.jpeg` `.png` `.gif` `.webp` `.txt` `.md`
- 单文件 ≤ 10MB
- 存储路径：`{upload-dir}/yyyy/MM/dd/{uuid}.{ext}`，默认 `./uploads`

### 5.4 Spring AI 约定

- 模型通过配置切换（OpenAI 兼容 `base-url` + `api-key`），不绑定单一厂商
- 对话上下文：以 `sessionId` 为粒度存 Redis，注入 Spring AI 对话记忆
- 流式输出（SSE）作为增强能力，首期可先做同步非流式，接口结构兼容

---

## 六、模块总览

| 模块 | 前端页面 | 接口前缀 |
|---|---|---|
| 认证 | 登录（导航头像） | `/api/auth` |
| 个人资料 | 关于页、导航、首页名片 | `/api/profile` |
| 文章 | 首页、文章列表、详情、归档 | `/api/articles` |
| 分类 / 标签 | 文章卡片展示 | `/api/categories`、`/api/tags` |
| 统计 | 首页统计条 | `/api/stats` |
| 计划 | 计划页、首页近期计划 | `/api/plans` |
| 站点配置 | 首页 Hero、AGENT 欢迎语 | `/api/config` |
| AGENT | AGENT 对话页 | `/api/agent` |
