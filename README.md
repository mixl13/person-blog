# Mixl 的博客 · person-blog

一个全栈个人博客——用文字沉淀工程实践与生活观察。前后端分离，内置 RAG 知识库与 AI 写作助手。

![首页预览](doc/home-tight.png)

## ✨ 功能模块

| 模块 | 说明 |
|---|---|
| 📝 文章 | 分类 / 标签 / 归档 / 上下篇 / 浏览量，富文本编辑与发布 |
| 📅 计划 | 目标与进度追踪（未开始 / 进行中 / 已完成，状态与进度联动） |
| 🌱 成长 | 时间线 + 阶段关键词，记录职业轨迹 |
| 🖼 作品 | 项目作品集展示 |
| 📚 知识库 | 文档上传、切片入库，RAG 检索问答 |
| 🤖 AGENT | Spring AI 驱动的写作助手：流式输出、函数调用、多轮会话 |
| 🔐 认证 | 登录鉴权 + 拦截器 + Redis Token |

## 🛠 技术栈

| 端 | 技术 |
|---|---|
| 前端 | Vue 3 · Vite · Vue Router · Tailwind CSS · LXGW WenKai（霞鹜文楷） |
| 后端 | JDK 17 · Spring Boot 3.5 · MyBatis-Plus · Spring AI 1.0 |
| 存储 | MySQL 8 · Redis |
| 接口文档 | Swagger（springdoc） |

## 📁 项目结构

```
person-blog/
├── backend/        # Spring Boot 后端（端口 8080）
├── frontend/       # Vue 3 前端（端口 5173，/api 代理到 8080）
├── doc/
│   ├── doc-backend/    # 接口 API.md、数据库 DATABASE.md、建表 sql/schema.sql
│   └── doc-frontend/   # 页面设计稿
└── backup/         # 本地数据备份（不入库）
```

## 🚀 快速开始

### 环境要求

JDK 17+ · Maven · Node 18+ · MySQL 8 · Redis

### 1. 初始化数据库

```bash
mysql -uroot -p'你的密码' < doc/doc-backend/sql/schema.sql
```

### 2. 配置敏感信息（重要）

本仓库**不包含任何真实凭据**。克隆后在 `backend/src/main/resources/` 下自建 `application-local.yml`（已被 gitignore，不会被提交）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://你的地址:3306/person_blog?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    password: "你的数据库密码"
  data:
    redis:
      host: 你的地址
      password: "你的Redis密码"
  ai:
    openai:
      api-key: "你的AI Key"        # 仅 AGENT 对话需要
aliyun:
  oss:
    access-key-id: "你的OSS Key"    # 仅附件上传需要
    access-key-secret: "你的OSS Secret"
```

也可以改用环境变量注入：`DB_HOST` / `DB_PASSWORD` / `REDIS_HOST` / `REDIS_PASSWORD` / `MIMO_API_KEY` / `OSS_ACCESS_KEY_ID` / `OSS_ACCESS_KEY_SECRET`（环境变量优先级更高）。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- 服务地址：`http://localhost:8080`
- Swagger：`http://localhost:8080/swagger-ui.html`

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

- 访问：`http://localhost:5173`（`/api` 已代理到 8080）
- 更多接口验证与默认账号见 [backend/README.md](backend/README.md)

## 📚 文档

- [backend/README.md](backend/README.md) — 后端启动、接口验证、模块完成度
- [doc/doc-backend/API.md](doc/doc-backend/API.md) — 接口文档
- [doc/doc-backend/DATABASE.md](doc/doc-backend/DATABASE.md) — 数据库设计
- [doc/doc-backend/sql/schema.sql](doc/doc-backend/sql/schema.sql) — 建表脚本

## 🔐 安全说明

- 所有凭据（数据库 / Redis 密码、AI Key、OSS 密钥、服务器地址）只存放于本地 `application-local.yml` 或环境变量，**请勿写回 `application.yml`**
- `backup/` 目录含数据备份，已加入 `.gitignore`，请勿提交
- 默认管理账号见 `backend/README.md`，**上线前务必修改密码**
