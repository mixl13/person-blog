-- =====================================================
-- 文章联调测试数据
-- 前置：person_blog 已建库（schema.sql）、admin 用户 id=1
-- =====================================================
USE person_blog;

-- 补充标签：缓存
INSERT INTO tag (name) SELECT '缓存' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '缓存');

-- 清空旧测试文章（幂等，方便重复执行）
DELETE FROM article_tag WHERE article_id IN (SELECT id FROM article WHERE user_id = 1);
DELETE FROM article WHERE user_id = 1;
ALTER TABLE article AUTO_INCREMENT = 1;

-- ---------- 1. Redis 大 Key 治理思路总结 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 1, 'Redis 大 Key 治理思路总结',
 '梳理生产中大key产生原因、检测方案和优化手段。',
 '<h2>什么是大 Key</h2>
<p>大 Key 一般指 <strong>string 类型体积过大</strong>（如超过 10KB），或集合类元素<strong>数量过多</strong>（如 Hash 超过 500 万 field）。它并不是一个严格的官方定义，而是工程实践中的经验阈值。</p>
<p>大 Key 的危害主要体现在三个方面：</p>
<ol>
<li><strong>阻塞事件循环</strong>：读写大 Key 耗时长，导致 Redis 单线程被占用，其他命令排队等待；</li>
<li><strong>内存倾斜</strong>：集群模式下大 Key 集中在个别 slot，造成节点间内存与流量不均；</li>
<li><strong>迁移卡顿</strong>：集群扩缩容时，大 Key 的迁移会造成长时间网络阻塞，严重时触发主从切换。</li>
</ol>
<h2>如何检测</h2>
<p>生产环境常用三种手段：</p>
<pre><code># 扫描全库体积最大的 key（会阻塞，建议在从库执行）
redis-cli --bigkeys

# 抽样估算单 key 内存占用
MEMORY USAGE user:profile:10086</code></pre>
<blockquote>离线分析更安全：将 RDB 文件用 redis-rdb-tools 解析，可以得到全量 key 的体积清单，不影响线上服务。</blockquote>
<h2>治理手段</h2>
<ul>
<li><strong>拆分</strong>：超大 Hash 按 field 哈希拆成多个小 Hash；</li>
<li><strong>删除</strong>：避免 DEL 直接删除，改用 UNLINK 异步释放，或 SCAN + 小批次删除；</li>
<li><strong>过期</strong>：为大 Key 设置合理的 TTL，避免永久驻留；</li>
<li><strong>监控</strong>：接入监控告警，对超过阈值的 key 及时通知负责人。</li>
</ul>
<hr />
<p>治理大 Key的核心思路是：<strong>早发现、拆得小、删得慢</strong>。</p>',
 1, 1024, '2026-10-10 10:00:00');
SET @a1 = LAST_INSERT_ID();

-- ---------- 2. RabbitMQ 延迟队列实践 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 1, 'RabbitMQ 延迟队列实践',
 '使用延迟插件实现订单超时关闭，踩坑记录。',
 '<h2>业务背景</h2>
<p>电商订单下单后若 30 分钟未支付，需要自动关闭订单并回补库存。这类<strong>延迟触发</strong>场景是延迟队列的经典用例。</p>
<h2>三种实现方案对比</h2>
<table>
<tr><th>方案</th><th>优点</th><th>缺点</th></tr>
<tr><td>TTL + 死信队列</td><td>无需插件</td><td>队头阻塞：前面消息未过期，后面无法消费</td></tr>
<tr><td>延迟插件</td><td>精度高、无队头阻塞</td><td>需安装启用插件</td></tr>
<tr><td>Redis ZSet 轮询</td><td>实现简单</td><td>可靠性依赖 Redis，需自行处理重试</td></tr>
</table>
<h2>延迟插件接入</h2>
<pre><code># 启用插件
rabbitmq-plugins enable rabbitmq_delayed_message_exchange

// Java 发送端：headers 中携带延迟毫秒数
AMQP.Basic.Builder builder = new AMQP.Basic.Builder()
    .delayedType(DELAYED_TYPE_X_DELAYED_MESSAGE)
    .headers(Map.of("x-delay", 30 * 60 * 1000));</code></pre>
<blockquote>踩坑记录：x-delay 单位是<strong>毫秒</strong>不是秒，上线时曾因单位写错导致订单 30 秒就被关闭，务必写单测覆盖。</blockquote>
<h2>消费端幂等</h2>
<ol>
<li>以业务单号作为 messageId，利用 Redis SETNX 去重；</li>
<li>校验订单状态，已关闭的订单直接 ACK 跳过；</li>
<li>消费失败进重试队列，避免无限重回主队列。</li>
</ol>',
 1, 866, '2026-10-02 09:30:00');
SET @a2 = LAST_INSERT_ID();

-- ---------- 3. 软考高级备考经验 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 2, '软考高级备考经验',
 '从系统分析师角度梳理备考路线与答题技巧。',
 '<h2>科目与分值</h2>
<p>软考高级（以系统分析师为例）共三科：<strong>综合知识</strong>（75 道选择题）、<strong>案例分析</strong>、<strong>论文</strong>（2500 字论述）。三科须<strong>同一考试年度内全部通过</strong>。</p>
<h2>三阶段备考法</h2>
<ul>
<li><strong>基础期（4~6 周）</strong>：通读教材，配合真题标注高频考点；</li>
<li><strong>强化期（2~3 周）</strong>：案例计算题专项突破，论文准备 3 个真实项目素材；</li>
<li><strong>冲刺期（1~2 周）</strong>：近三年真题全真模考，论文掐表练习。</li>
</ul>
<h2>论文答题技巧</h2>
<blockquote>论文不是写小说，是<strong>八股文</strong>：摘要 300 字 + 正文按背景—问题—方案—效果四段展开。</blockquote>
<ol>
<li>摘要先写，概括项目背景与本人职责；</li>
<li>正文至少出现 2 次我，突出个人主导的动作；</li>
<li>结尾用数据量化效果。</li>
</ol>',
 1, 512, '2026-09-25 20:00:00');
SET @a3 = LAST_INSERT_ID();

-- ---------- 4. MySQL 索引下推原理 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 1, 'MySQL 索引下推原理',
 '讲解ICP优化逻辑，搭配执行计划案例。',
 '<h2>什么是索引下推</h2>
<p>索引下推（Index Condition Pushdown，ICP）是 MySQL 5.6 引入的优化：将<strong>部分 WHERE 条件下推到存储引擎层</strong>，在索引遍历阶段就过滤掉不满足条件的行，减少回表次数。</p>
<h2>执行计划对比</h2>
<pre><code>-- 联合索引 (name, age)
EXPLAIN SELECT * FROM user WHERE name LIKE CONCAT(0x257AB7, 0x25) AND age = 20;

-- 开启 ICP：Extra 显示 Using index condition
-- 关闭 ICP：需回表后再过滤 age，扫描行数明显增多</code></pre>
<blockquote>注意：ICP 只适用于 range、ref、eq_ref、ref_or_null 访问方式。</blockquote>
<h2>一句话总结</h2>
<p>索引下推的本质是：<strong>能用索引先过滤的，绝不回表再过滤</strong>。</p>',
 1, 733, '2026-09-12 15:00:00');
SET @a4 = LAST_INSERT_ID();

-- ---------- 5. 个人博客搭建记录 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 2, '个人博客搭建记录',
 '从零搭建 Vue3 + Spring Boot 博客的完整过程。',
 '<h2>技术选型</h2>
<ul>
<li><strong>前端</strong>：Vue 3 + Vite + Vue Router + Tailwind CSS，前后端分离；</li>
<li><strong>后端</strong>：Spring Boot 3 + MyBatis-Plus，RESTful 接口；</li>
<li><strong>存储</strong>：MySQL 存文章与用户，Redis 做缓存与登录态。</li>
</ul>
<h2>踩过的坑</h2>
<ol>
<li>Vue Router 的 history 模式部署时需配置 Nginx try_files 回退，否则刷新 404；</li>
<li>Tailwind 类名动态拼接不会被扫描到，要用完整类名；</li>
<li>富文本编辑器的 XSS 防护要在服务端再过滤一遍。</li>
</ol>
<blockquote>先跑通最小闭环（发布—列表—详情），再迭代样式与功能。</blockquote>',
 1, 321, '2025-12-20 21:00:00');
SET @a5 = LAST_INSERT_ID();

-- ---------- 6. Spring AOP 底层原理 ----------
INSERT INTO article (user_id, category_id, title, summary, content, status, view_count, published_at) VALUES
(1, 1, 'Spring AOP 底层原理',
 '动态代理与切面织入的核心机制梳理。',
 '<h2>两种动态代理</h2>
<ul>
<li><strong>JDK 动态代理</strong>：基于接口，通过 Proxy.newProxyInstance 生成代理对象；</li>
<li><strong>CGLIB</strong>：基于继承，生成目标类的子类字节码，目标类需非 final。</li>
</ul>
<h2>执行流程</h2>
<pre><code>代理对象.method()
  → 拦截器链（Interceptor Chain）
    → Before 切面
      → 目标方法反射调用
    → After / AfterReturning / Around
  → 返回结果</code></pre>
<blockquote>Spring Boot 2.x 起默认对所有 Bean 尝试 CGLIB 代理。</blockquote>
<h2>典型应用</h2>
<p>声明式事务 @Transactional 就是 AOP 的最佳实践：方法开启事务、抛异常回滚、正常提交，业务代码零侵入。</p>',
 1, 654, '2025-08-15 11:00:00');
SET @a6 = LAST_INSERT_ID();

-- ---------- 文章-标签关联 ----------
INSERT INTO article_tag (article_id, tag_id) VALUES
(@a1, (SELECT id FROM tag WHERE name = 'Redis')),
(@a1, (SELECT id FROM tag WHERE name = '缓存')),
(@a2, (SELECT id FROM tag WHERE name = 'MQ')),
(@a2, (SELECT id FROM tag WHERE name = 'Java')),
(@a3, (SELECT id FROM tag WHERE name = '软考')),
(@a4, (SELECT id FROM tag WHERE name = 'MySQL')),
(@a5, (SELECT id FROM tag WHERE name = '前端')),
(@a5, (SELECT id FROM tag WHERE name = '架构')),
(@a6, (SELECT id FROM tag WHERE name = 'Java')),
(@a6, (SELECT id FROM tag WHERE name = '架构'));

-- 校验
SELECT a.id, a.title, a.status, a.published_at,
       (SELECT GROUP_CONCAT(t.name) FROM article_tag at2 JOIN tag t ON t.id = at2.tag_id WHERE at2.article_id = a.id) AS tags
FROM article a ORDER BY a.published_at DESC;
