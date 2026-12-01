-- =====================================================
-- 计划联调测试数据（user_id=1 admin）
-- =====================================================
USE person_blog;

DELETE FROM plan WHERE user_id = 1;
ALTER TABLE plan AUTO_INCREMENT = 1;

INSERT INTO plan (user_id, title, goal, start_date, end_date, progress, status) VALUES
(1, '软考高级备考冲刺', '通过系统分析师考试，论文拿到 45+', '2026-01-01', '2026-06-01', 65, 'doing'),
(1, '博客 v2：接入后端与大模型', '完成 AGENT 对话真实接口联调，支持文章发布', '2026-07-01', '2026-09-01', 0, 'not_started'),
(1, 'Redis 深度实践笔记', '整理大 Key / 集群 / 持久化三大主题共 10 篇笔记', '2026-03-01', '2026-05-01', 40, 'doing'),
(1, '读完《重构》第二版', '完成全书精读并输出 3 篇读书笔记', '2026-01-01', '2026-02-01', 100, 'done'),
(1, '英语每日打卡 180 天', '累计打卡 180 天，词汇量突破 8000', '2026-02-01', '2026-08-01', 30, 'doing'),
(1, '个人项目：待办清单小程序', '独立完成设计、开发与上架全流程', '2026-09-01', '2026-12-01', 0, 'not_started');

SELECT id, title, progress, status, start_date, end_date FROM plan ORDER BY id;
