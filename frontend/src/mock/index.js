// 静态假数据：暂代后端接口，后续替换为 Spring Boot API

export const hero = {
  title: '你好，欢迎来到我的博客 ✨',
  subtitle: '记录技术实践、读书思考与日常复盘。',
}

export const profile = {
  name: 'Mixl',
  intro:
    '我是Mixl，喜欢把复杂问题写成清楚的文字。这个博客用来记录工程实践、阅读复盘和生活观察。',
  email: 'Mixl13@163.com',
  github: '@mixl13',
  avatar: 'https://picsum.photos/id/1005/100/100',
  aboutAvatar: 'https://picsum.photos/id/1025/300/300',
}

export const articles = [
  {
    id: 1,
    title: 'Redis 大 Key 治理思路总结',
    category: '技术',
    date: '2026-10-10',
    summary: '梳理生产中大key产生原因、检测方案和优化手段。',
    tags: ['Redis', '缓存'],
    content: `
<h2>什么是大 Key</h2>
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
<blockquote>离线分析更安全：将 RDB 文件用 <code>redis-rdb-tools</code> 解析，可以得到全量 key 的体积清单，不影响线上服务。</blockquote>
<h2>治理手段</h2>
<ul>
<li><strong>拆分</strong>：超大 Hash 按 field 哈希拆成多个小 Hash，如 <code>user:info:{0..15}</code>；</li>
<li><strong>删除</strong>：避免 <code>DEL</code> 直接删除，改用 <code>UNLINK</code> 异步释放，或 <code>SCAN</code> + 小批次删除集合元素；</li>
<li><strong>过期</strong>：为大 Key 设置合理的 TTL，避免永久驻留；</li>
<li><strong>监控</strong>：接入监控告警，对超过阈值的 key 及时通知负责人。</li>
</ul>
<hr />
<p>治理大 Key 的核心思路是：<strong>早发现、拆得小、删得慢</strong>。把它纳入日常巡检，才能在故障发生前消弭风险。</p>
`.trim(),
  },
  {
    id: 2,
    title: 'RabbitMQ 延迟队列实践',
    category: '技术',
    date: '2026-10-02',
    summary: '使用延迟插件实现订单超时关闭，踩坑记录。',
    tags: ['MQ', 'Java'],
    content: `
<h2>业务背景</h2>
<p>电商订单下单后若 30 分钟未支付，需要自动关闭订单并回补库存。这类"<strong>延迟触发</strong>"场景是延迟队列的经典用例。</p>
<h2>三种实现方案对比</h2>
<table>
<tr><th>方案</th><th>优点</th><th>缺点</th></tr>
<tr><td>TTL + 死信队列</td><td>无需插件</td><td>队头阻塞：前面消息未过期，后面无法消费</td></tr>
<tr><td>延迟插件</td><td>精度高、无队头阻塞</td><td>需安装启用插件</td></tr>
<tr><td>Redis ZSet 轮询</td><td>实现简单</td><td>可靠性依赖 Redis，需自行处理重试</td></tr>
</table>
<h2>延迟插件接入</h2>
<p>启用插件后，消息发送时指定延迟时间，到点后才会路由到目标队列：</p>
<pre><code># 启用插件
rabbitmq-plugins enable rabbitmq_delayed_message_exchange

// Java 发送端：headers 中携带延迟毫秒数
AMQP.Basic.Builder builder = new AMQP.Basic.Builder()
    .delayedType(DELAYED_TYPE_X_DELAYED_MESSAGE)
    .headers(Map.of("x-delay", 30 * 60 * 1000));</code></pre>
<blockquote>踩坑记录：x-delay 单位是<strong>毫秒</strong>不是秒，上线时曾因单位写错导致订单 30 秒就被关闭，务必写单测覆盖。</blockquote>
<h2>消费端幂等</h2>
<p>延迟消息可能重复投递，消费端必须做幂等：</p>
<ol>
<li>以业务单号作为 messageId，利用 Redis <code>SETNX</code> 去重；</li>
<li>校验订单状态，已关闭的订单直接 ACK 跳过；</li>
<li>消费失败进重试队列，避免无限重回主队列。</li>
</ol>
`.trim(),
  },
  {
    id: 3,
    title: '软考高级备考经验',
    category: '随笔',
    date: '2026-09-25',
    summary: '从系统分析师角度梳理备考路线与答题技巧。',
    tags: ['软考'],
    content: `
<h2>科目与分值</h2>
<p>软考高级（以系统分析师为例）共三科：<strong>综合知识</strong>（75 道选择题）、<strong>案例分析</strong>（问答+计算）、<strong>论文</strong>（2500 字论述）。三科须<strong>同一考试年度内全部通过</strong>。</p>
<h2>三阶段备考法</h2>
<ul>
<li><strong>基础期（4~6 周）</strong>：通读教材，配合真题标注高频考点，错题建立错题本；</li>
<li><strong>强化期（2~3 周）</strong>：案例计算题专项突破（进度网络图、挣值分析、数据库设计），论文准备 3 个真实项目素材；</li>
<li><strong>冲刺期（1~2 周）</strong>：近三年真题全真模考，论文掐表练习，背诵万能框架。</li>
</ul>
<h2>论文答题技巧</h2>
<blockquote>论文不是写小说，是<strong>八股文</strong>：摘要 300 字 + 正文按"背景—问题—方案—效果"四段展开，每个论点配一个项目实例。</blockquote>
<ol>
<li>摘要先写，概括项目背景与本人职责；</li>
<li>正文至少出现 2 次"我"，突出个人主导的动作；</li>
<li>结尾用数据量化效果，如"响应时间从 2s 降至 200ms"。</li>
</ol>
`.trim(),
  },
  {
    id: 4,
    title: 'MySQL 索引下推原理',
    category: '技术',
    date: '2026-09-12',
    summary: '讲解ICP优化逻辑，搭配执行计划案例。',
    tags: ['MySQL'],
    content: `
<h2>什么是索引下推</h2>
<p>索引下推（Index Condition Pushdown，ICP）是 MySQL 5.6 引入的优化：将<strong>部分 WHERE 条件下推到存储引擎层</strong>，在索引遍历阶段就过滤掉不满足条件的行，减少回表次数。</p>
<h2>执行计划对比</h2>
<pre><code>-- 联合索引 (name, age)
EXPLAIN SELECT * FROM user WHERE name LIKE '张%' AND age = 20;

-- 开启 ICP：Extra 显示 Using index condition
-- 关闭 ICP：需回表后再过滤 age，扫描行数明显增多</code></pre>
<blockquote>注意：ICP 只适用于 <strong>range、ref、eq_ref、ref_or_null</strong> 访问方式，且条件必须是索引列上的过滤。</blockquote>
<h2>一句话总结</h2>
<p>索引下推的本质是：<strong>能用索引先过滤的，绝不回表再过滤</strong>。看懂 Extra 中的 <code>Using index condition</code>，就看懂了它。</p>
`.trim(),
  },
  {
    id: 5,
    title: '个人博客搭建记录',
    category: '随笔',
    date: '2025-12-20',
    summary: '从零搭建 Vue3 + Spring Boot 博客的完整过程。',
    tags: ['前端', '架构'],
    content: `
<h2>技术选型</h2>
<ul>
<li><strong>前端</strong>：Vue 3 + Vite + Vue Router + Tailwind CSS，前后端分离；</li>
<li><strong>后端</strong>：Spring Boot 3 + MyBatis-Plus，RESTful 接口；</li>
<li><strong>存储</strong>：MySQL 存文章与用户，Redis 做缓存与登录态。</li>
</ul>
<h2>踩过的坑</h2>
<ol>
<li>Vue Router 的 history 模式部署时需配置 Nginx <code>try_files</code> 回退，否则刷新 404；</li>
<li>Tailwind 类名动态拼接不会被扫描到，要用完整类名或 safelist；</li>
<li>富文本编辑器的 XSS 防护要在服务端再过滤一遍，不能只信前端。</li>
</ol>
<blockquote>先跑通最小闭环（发布—列表—详情），再迭代样式与功能，避免一开始过度设计。</blockquote>
`.trim(),
  },
  {
    id: 6,
    title: 'Spring AOP 底层原理',
    category: '技术',
    date: '2025-08-15',
    summary: '动态代理与切面织入的核心机制梳理。',
    tags: ['Java', '架构'],
    content: `
<h2>两种动态代理</h2>
<p>Spring AOP 默认策略：</p>
<ul>
<li><strong>JDK 动态代理</strong>：基于接口，通过 <code>Proxy.newProxyInstance</code> 生成代理对象；</li>
<li><strong>CGLIB</strong>：基于继承，生成目标类的子类字节码，目标类需非 final。</li>
</ul>
<h2>执行流程</h2>
<pre><code>代理对象.method()
  → 拦截器链（Interceptor Chain）
    → Before 切面
      → 目标方法反射调用
    → After / AfterReturning / Around
  → 返回结果</code></pre>
<blockquote>Spring Boot 2.x 起默认对所有 Bean 尝试 CGLIB 代理（<code>spring.aop.proxy-target-class=true</code>），无接口也能代理。</blockquote>
<h2>典型应用</h2>
<p>声明式事务 <code>@Transactional</code> 就是 AOP 的最佳实践：方法开启事务、抛异常回滚、正常提交，业务代码零侵入。</p>
`.trim(),
  },
]

export const agentWelcome = {
  title: '你好，我是 Mixl 的 AI 写作助手 👋',
  desc: '可以和我聊聊技术问题，也可以让我帮你起草文章；当然，你也可以随时切换到手写模式自己写。',
}

// 建议问题
export const agentSuggestions = [
  '帮我写一篇 Redis 大 Key 治理的文章',
  '讲讲 MQ 延迟队列的实现原理',
  '软考高级备考该怎么规划？',
]

// 历史会话（mock，待后端实现）
export const quickLinks = [
  {
    to: '/articles',
    icon: 'fa-file-text-o',
    title: '文章',
    desc: '全部技术与随笔',
    color: 'text-brand',
    bg: 'bg-brand/10',
  },
  {
    to: '/archive',
    icon: 'fa-archive',
    title: '归档',
    desc: '按时间回望记录',
    color: 'text-orange-500',
    bg: 'bg-orange-50',
  },
  {
    to: '/plans',
    icon: 'fa-calendar-check-o',
    title: '计划',
    desc: '目标与进度追踪',
    color: 'text-accent',
    bg: 'bg-cyan-50',
  },
  {
    to: '/about',
    icon: 'fa-user-o',
    title: '成长',
    desc: '我的成长轨迹',
    color: 'text-violet-500',
    bg: 'bg-violet-50',
  },
]

// —— 计划（展示用，保存待后端） ——
// status: not_started 未开始 | doing 进行中 | done 已完成
