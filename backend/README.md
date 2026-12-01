# 个人博客后端（backend/）

> 设计文档见 `doc/doc-backend/`（接口 API.md、数据库 DATABASE.md、建表 sql/schema.sql）

## 技术栈

- JDK 17 · Spring Boot 3.5 · MyBatis-Plus 3.5.17 · MySQL 8 · Redis · Spring AI 1.0

## 环境准备

1. **MySQL**：执行建库脚本（已执行过可跳过）

   ```bash
   mysql -uroot -p'你的数据库密码' < ../doc/doc-backend/sql/schema.sql
   ```

2. **Redis**：本地 6379 保持运行

3. **AI 密钥**（可选，仅 AGENT 对话需要）：

   ```bash
   # Windows PowerShell
   $env:AI_API_KEY="sk-xxx"
   $env:AI_BASE_URL="https://api.deepseek.com"   # 或通义/智谱等 OpenAI 兼容地址
   $env:AI_MODEL="deepseek-chat"
   ```

## 启动

```bash
cd backend
mvn spring-boot:run
```

- 服务地址：`http://localhost:8080`
- Swagger：`http://localhost:8080/swagger-ui.html`
- 前端 Vite 已配置 `/api` 代理到 8080，前后端可同时运行

## 验证

```bash
# 公开接口（无需登录）
curl http://localhost:8080/api/stats
curl http://localhost:8080/api/config
curl http://localhost:8080/api/articles/latest

# 登录（默认账号 admin / 123456，上线前务必改密）
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

## 当前完成度

| 模块 | 状态 |
|---|---|
| 统一响应 / 全局异常 / 登录拦截器 / Redis 配置 | ✅ 可用 |
| 认证登录 / 资料 / 统计 / 配置 / 分类标签 | ✅ 可用 |
| 文章列表 / 最新 / 详情（上下篇+浏览量） / 归档 | ✅ 可用 |
| 计划 CRUD（含进度状态联动规则） | ✅ 可用 |
| AGENT 会话增删查 + Spring AI 对话（Redis 上下文） | ✅ 可用（需配置 AI 密钥） |
| 文章发布 / 富文本上传 / 附件上传 / 资料修改 | ⏳ TODO |
| 密码 BCrypt 加密 | ⏳ TODO（当前明文比对，仅限本地） |
