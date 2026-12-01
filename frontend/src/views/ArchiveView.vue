<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import * as articleApi from '@/api/article'
import PageHeader from '@/components/PageHeader.vue'

const router = useRouter()

// —— 数据：一个技术分类 = 一本书 ——
const groups = ref([])
const loading = ref(true)

/**
 * 相似标签归并映射（成员 → 组名）
 * 目标：49 个有文章的标签收敛为 20 本书，封面更疏朗
 */
const GROUP_MAP = {
  // Java 生态
  JVM: 'Java',
  并发: 'Java',
  数据结构: 'Java',
  设计模式: 'Java',
  // MySQL 生态
  MyBatis: 'MySQL',
  'MyBatis-Plus': 'MySQL',
  // Redis 生态
  Redisson: 'Redis',
  Caffeine: 'Redis',
  // Spring 生态
  SpringBoot: 'Spring Boot',
  'Spring Boot': 'Spring Boot',
  SpringSecurity: 'Spring Boot',
  'Spring AI': 'Spring AI',
  SpringAI: 'Spring AI',
  SpringCloud: 'Spring Cloud',
  'Spring Cloud Alibaba': 'Spring Cloud',
  // 微服务
  Nacos: '微服务',
  分布式: '微服务',
  // 消息队列
  RocketMQ: '消息队列',
  // DevOps
  Docker: 'DevOps',
  Git: 'DevOps',
  'CI/CD': 'DevOps',
  'Jenkins CI/CD': 'DevOps',
  'XXL-Job': 'DevOps',
  // 前端
  Vue3: '前端',
  SSE: '前端',
  // AI
  AI: 'AI 与 RAG',
  RAG: 'AI 与 RAG',
  LangChain4j: 'AI 与 RAG',
  FAISS: 'AI 与 RAG',
  // Python
  Pandas: 'Python',
  Scrapy: 'Python',
  // 架构
  DDD: '架构',
  // 性能
  可观测性: '性能优化',
  // 工程实践
  测试: '工程实践',
  重构: '工程实践',
  // 数据同步
  Canal: 'MySQL',
}

/** 归并相似标签为组；同组文章按 id 去重；只保留有文章的组 */
function mergeGroups(list) {
  const map = new Map()
  for (const g of list) {
    const name = GROUP_MAP[g.tag] || g.tag
    if (!map.has(name)) {
      map.set(name, { tag: name, articles: [], ids: new Set() })
    }
    const bucket = map.get(name)
    for (const a of g.articles || []) {
      if (!bucket.ids.has(a.id)) {
        bucket.ids.add(a.id)
        bucket.articles.push(a)
      }
    }
  }
  return [...map.values()].filter((b) => b.articles.length > 0)
}

/** 归并后的分组（书架数据源） */
const merged = computed(() => mergeGroups(groups.value))

/** 书 = 分类：{ tag, count, articles, coverIndex } */
const books = computed(() =>
  merged.value.map((g, i) => ({
    id: g.tag,
    tag: g.tag,
    count: g.articles.length,
    articles: g.articles,
    coverIndex: i,
  })),
)

const totalCount = computed(() =>
  merged.value.reduce((sum, g) => sum + g.articles.length, 0),
)

// —— 摊开的书（文章列表阅读器） ——
const opened = ref(null)

// 目录分页：每页 6 条，超出靠左右滑动翻页
const PER_PAGE = 6
const page = ref(1)
const totalPages = computed(() =>
  opened.value ? Math.max(1, Math.ceil(opened.value.articles.length / PER_PAGE)) : 1,
)
const pagedArticles = computed(() => {
  const list = opened.value?.articles || []
  const start = (page.value - 1) * PER_PAGE
  return list.slice(start, start + PER_PAGE)
})

// —— 滑动翻页手势 ——
const swipeStart = ref(null) // { x, y }
const dragRot = ref(0) // 拖动跟手旋转角（度）
const flipping = ref(0) // 0 无 | 1 下一页(旧页左翻) | -1 上一页(旧页右翻)
const turnIn = ref(0) // 新页入场方向 | 0 无
let swipeSuppressClick = false // 滑动后抑制随后的行点击

function onSwipeDown(e) {
  if (flipping.value) return
  swipeStart.value = { x: e.clientX, y: e.clientY }
}

function onSwipeMove(e) {
  if (!swipeStart.value || flipping.value) return
  const dx = e.clientX - swipeStart.value.x
  dragRot.value = Math.max(-26, Math.min(26, dx * 0.14))
}

function onSwipeUp(e) {
  if (!swipeStart.value) return
  const dx = e.clientX - swipeStart.value.x
  swipeStart.value = null
  dragRot.value = 0
  if (Math.abs(dx) < 56) return // 位移太小视为点击
  // 明显滑动：抑制紧随其后的 click（避免误触文章行）
  swipeSuppressClick = true
  window.setTimeout(() => {
    swipeSuppressClick = false
  }, 350)
  swipe(dx < 0 ? 1 : -1) // 左滑=下一页，右滑=上一页
}

/** 目录行点击（滑动后误触的 click 在此吞掉） */
function onRowClick(article) {
  if (swipeSuppressClick) {
    swipeSuppressClick = false
    return
  }
  readArticle(article.id)
}

/** 翻页：旧页翻走 → 换页 → 新页翻入 */
function swipe(dir) {
  const target = page.value + dir
  if (flipping.value || target < 1 || target > totalPages.value) return
  flipping.value = dir
  window.setTimeout(() => {
    page.value = target
    flipping.value = 0
    turnIn.value = dir
    window.setTimeout(() => {
      turnIn.value = 0
    }, 430)
  }, 260)
}

function openReader(item) {
  if (suppressClick) {
    suppressClick = false
    return
  }
  opened.value = item
  page.value = 1
}

function closeReader() {
  opened.value = null
}

function readArticle(id) {
  opened.value = null
  router.push(`/articles/${id}`)
}

function onKeydown(e) {
  if (e.key === 'Escape') closeReader()
}

// 打开书时锁滚动
watch(opened, (v) => {
  document.body.style.overflow = v ? 'hidden' : ''
})

// —— 3D 状态 ——
const rotY = ref(-70) // 绕中轴旋转（入场从侧后方转正）
const tiltX = ref(-14) // 俯仰（入场从较平的视角俯下）
const sceneEl = ref(null)
const resizeTick = ref(0)

let entering = true // 入场动画进行中：屏蔽拖拽
let enterRaf = 0

/** 入场：书塔从侧后方缓转到正面，与书籍依次落位同步 */
function startEntrance() {
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduce) {
    rotY.value = -20
    tiltX.value = -4
    entering = false
    return
  }
  const FROM_ROT = -70
  const TO_ROT = -20
  const FROM_TILT = -14
  const TO_TILT = -4
  const DUR = 1000
  const t0 = performance.now()
  const tick = (now) => {
    const p = Math.min(1, (now - t0) / DUR)
    const e = 1 - Math.pow(1 - p, 4) // quart-out：先快后缓，收尾稳
    rotY.value = FROM_ROT + (TO_ROT - FROM_ROT) * e
    tiltX.value = FROM_TILT + (TO_TILT - FROM_TILT) * e
    if (p < 1) {
      enterRaf = requestAnimationFrame(tick)
    } else {
      entering = false
    }
  }
  enterRaf = requestAnimationFrame(tick)
}

/** 每本书的角度步进：12 本一圈，像旋转楼梯的台阶 */
const ANGLE_STEP = 30

/** 层高（px）：随书数自适应，书多变密、书少拉开落差 */
const step = computed(() => {
  resizeTick.value
  const n = Math.max(books.value.length - 1, 1)
  const avail = Math.max(340, Math.min(620, window.innerHeight * 0.6))
  return Math.max(15, Math.min(80, (avail - 40) / n))
})

/** 螺旋总高（用于垂直居中） */
const totalY = computed(() => (books.value.length - 1) * step.value)

/** 半径：随屏宽 */
const radius = computed(() => {
  resizeTick.value
  return Math.round(Math.max(190, Math.min(300, window.innerWidth * 0.2)))
})

/** 底座圆盘位置（螺旋下方） */
const baseY = computed(() => totalY.value / 2 + 78)

function slotStyle(i) {
  const a = i * ANGLE_STEP
  const y = i * step.value - totalY.value / 2
  return { transform: `rotateY(${a}deg) translateY(${y}px) translateZ(${radius.value}px)` }
}

onMounted(async () => {
  try {
    const data = await articleApi.archive()
    groups.value = data
  } catch {
    groups.value = []
  } finally {
    loading.value = false
    if (books.value.length) startEntrance()
    else entering = false
  }
  window.addEventListener('resize', onResize)
  window.addEventListener('keydown', onKeydown)
  autoRaf = requestAnimationFrame(spinFrame)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  window.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = ''
  cancelAnimationFrame(autoRaf)
  cancelAnimationFrame(enterRaf)
})

function onResize() {
  resizeTick.value++
}

// —— 拖拽旋转 + 惯性 + 自动慢转 ——
let dragging = false
let lastX = 0
let lastY = 0
let vel = 0
let moved = 0
let suppressClick = false
let autoRaf = 0
let gliding = false

/** 自动慢速旋转速度（度/帧，约 3°/s，一圈约 2 分钟） */
const AUTO_SPIN = 0.05

function onPointerDown(e) {
  if (entering) return // 入场动画期间不响应拖拽
  dragging = true
  moved = 0
  vel = 0
  lastX = e.clientX
  lastY = e.clientY
  suppressClick = false
  gliding = false // 手动接管，停掉惯性
  // 注意：不调用 setPointerCapture —— 会把 click 重定向到容器，导致书收不到点击
}

function onPointerMove(e) {
  if (!dragging) return
  const dx = e.clientX - lastX
  const dy = e.clientY - lastY
  moved += Math.abs(dx) + Math.abs(dy)
  rotY.value += dx * 0.4
  tiltX.value = Math.max(-18, Math.min(8, tiltX.value - dy * 0.1))
  vel = dx * 0.4
  lastX = e.clientX
  lastY = e.clientY
}

function onPointerUp() {
  if (!dragging) return
  dragging = false
  if (moved > 6) suppressClick = true
  // 有甩动速度 → 惯性滑行；否则直接回到自动慢转
  gliding = Math.abs(vel) > 0.04
}

/**
 * 统一旋转循环：拖拽（人接管）> 惯性（甩动余速）> 自动慢转（空闲）
 */
function spinFrame() {
  if (!dragging && !entering) {
    if (gliding) {
      vel *= 0.94
      rotY.value += vel
      if (Math.abs(vel) <= 0.04) {
        gliding = false
        vel = 0
      }
    } else {
      rotY.value -= AUTO_SPIN // 反向自转（与拖拽正方向一致）
    }
  }
  autoRaf = requestAnimationFrame(spinFrame)
}

function openBook(item) {
  openReader(item)
}

// —— 封面配色：四色循环 ——
const COVERS = [
  'linear-gradient(150deg, #1d4ed8 0%, #3b82f6 55%, #60a5fa 100%)',
  'linear-gradient(150deg, #0e7490 0%, #06b6d4 55%, #67e8f9 100%)',
  'linear-gradient(150deg, #6d28d9 0%, #8b5cf6 55%, #c4b5fd 100%)',
  'linear-gradient(150deg, #c2410c 0%, #f97316 55%, #fdba74 100%)',
]
function coverOf(i) {
  return COVERS[i % COVERS.length]
}
</script>

<template>
  <div class="-mt-4 lg:-mt-6 animate-fade-up">
    <!-- 页头（贴近导航栏） -->
    <PageHeader eyebrow="Archive" title="文章归档" header-class="mb-1">
      <template #right>
        <div
          v-if="!loading && books.length"
          class="text-sm text-gray-500 flex items-center gap-2 sm:pb-1"
        >
          <i class="fa fa-book text-brand"></i>
          {{ totalCount }} 篇文章 · {{ books.length }} 本技术书
        </div>
      </template>
    </PageHeader>

    <!-- 加载中 -->
    <div v-if="loading" class="flex items-center justify-center gap-5 py-28">
      <div
        v-for="i in 4"
        :key="i"
        class="w-20 h-28 rounded-r-md rounded-l-sm bg-slate-200 animate-pulse"
        :style="{ animationDelay: `${i * 0.12}s`, transform: `translateY(${(i - 2) * 26}px) rotateY(${(i - 2) * 22}deg)` }"
      ></div>
    </div>

    <!-- 空状态 -->
    <div v-else-if="!books.length" class="panel text-center py-16">
      <i class="fa fa-tags text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-500">暂无归档文章</p>
    </div>

    <!-- 螺旋书塔：一个技术一本书 -->
    <div
      v-else
      ref="sceneEl"
      class="shelf-scene select-none"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
      @pointerleave="onPointerUp"
    >
      <!-- 底座阴影 -->
      <div class="shelf-floor" aria-hidden="true"></div>

      <div
        class="shelf-turntable"
        :style="{ transform: `rotateX(${tiltX}deg) rotateY(${rotY}deg)` }"
      >
        <!-- 中轴（旋转楼梯立柱） -->
        <div class="shelf-axis" aria-hidden="true"></div>
        <!-- 底座圆盘 -->
        <div
          class="base-disc"
          :style="{ transform: `translateY(${baseY}px) rotateX(90deg)` }"
          aria-hidden="true"
        ></div>

        <div
          v-for="(b, i) in books"
          :key="b.id"
          class="book-slot"
          :style="slotStyle(i)"
        >
          <!-- 悬臂托板：从书底连向中轴 -->
          <div
            class="plank"
            :style="{ height: radius + 36 + 'px' }"
            aria-hidden="true"
          ></div>

          <div
            class="book"
            :style="{ '--d': `${0.06 + i * 0.04}s` }"
            role="button"
            tabindex="0"
            :aria-label="`打开 ${b.tag} 技术书`"
            @click="openBook(b)"
            @keydown.enter="openBook(b)"
          >
            <!-- 封面：书名 = 技术名 -->
            <div class="cover" :style="{ background: coverOf(b.coverIndex) }">
              <span class="cover-year" aria-hidden="true">{{ b.count }}</span>
              <span class="cover-month">{{ b.count }} 篇</span>
              <h3 class="cover-title cover-title--tech">{{ b.tag }}</h3>
              <span class="cover-inlay" aria-hidden="true"></span>
            </div>

            <!-- 书脊 / 书页 / 封底 -->
            <div class="spine" :style="{ background: coverOf(b.coverIndex) }"></div>
            <div class="pages" aria-hidden="true"></div>
            <div class="back" :style="{ background: coverOf(b.coverIndex) }" aria-hidden="true"></div>
          </div>
        </div>
      </div>
    </div>

    <!-- 操作提示 -->
    <p
      v-if="!loading && books.length"
      class="text-center text-xs text-gray-400 mt-1 flex items-center justify-center gap-4"
    >
      <span><i class="fa fa-hand-paper-o mr-1.5 text-brand/70"></i>按住拖动旋转书塔</span>
      <span class="w-px h-3 bg-slate-200"></span>
      <span><i class="fa fa-hand-o-right mr-1.5 text-brand/70"></i>点击书籍翻开阅读</span>
    </p>

    <!-- ===== 翻开的书：文章列表阅读器 ===== -->
    <div
      v-if="opened"
      class="reader-overlay"
      @click.self="closeReader"
      role="dialog"
      :aria-label="`${opened.tag} 文章列表`"
    >
      <div class="open-book">
        <!-- 关闭 -->
        <button class="reader-close" aria-label="合上书" @click="closeReader">
          <i class="fa fa-times"></i>
        </button>

        <!-- 左页：封面内页 -->
        <div class="page page-left">
          <div class="left-hero" :style="{ background: coverOf(opened.coverIndex) }">
            <span class="left-count" aria-hidden="true">{{ opened.count }}</span>
            <div class="left-hero-text">
              <span class="left-label">技术书</span>
              <h2 class="left-title">{{ opened.tag }}</h2>
              <span class="left-sub">共 {{ opened.count }} 篇文章</span>
            </div>
          </div>
          <div class="left-note">
            <p>「开卷有益」</p>
            <p class="left-note-sub">
              本册收录 {{ opened.tag }} 主题下的全部文章，点击右侧篇目即可开始阅读。
            </p>
            <span class="left-deco" aria-hidden="true">📖</span>
          </div>
        </div>

        <!-- 右页：文章目录（左右滑动翻页） -->
        <div
          class="page page-right"
          @pointerdown="onSwipeDown"
          @pointermove="onSwipeMove"
          @pointerup="onSwipeUp"
          @pointercancel="onSwipeUp"
        >
          <div class="right-head">
            <span class="right-head-dot" :style="{ background: coverOf(opened.coverIndex) }"></span>
            <span class="right-head-title">文章目录</span>
            <span class="right-head-count">{{ opened.articles.length }} 篇</span>
          </div>

          <div
            class="article-list"
            :key="page"
            :class="[
              flipping === 1 ? 'turn-out-left' : flipping === -1 ? 'turn-out-right' : '',
              turnIn === 1 ? 'turn-in-right' : turnIn === -1 ? 'turn-in-left' : '',
            ]"
            :style="dragRot ? { transform: `rotateY(${dragRot}deg)` } : {}"
          >
            <button
              v-for="(a, i) in pagedArticles"
              :key="a.id"
              class="article-row"
              @click="onRowClick(a)"
            >
              <span class="row-no">{{ String((page - 1) * PER_PAGE + i + 1).padStart(2, '0') }}</span>
              <span class="row-main">
                <span class="row-title">{{ a.title }}</span>
                <span class="row-date">{{ a.date }}</span>
              </span>
              <i class="fa fa-angle-right row-arrow"></i>
            </button>

            <p v-if="!pagedArticles.length" class="empty-tip">该分类下暂无文章</p>
          </div>

          <!-- 页码 + 滑动提示 -->
          <div class="pager">
            <span class="pager-hint"><i class="fa fa-hand-o-left"></i> 左滑下一页</span>
            <span class="pager-no">第 {{ page }} / {{ totalPages }} 页</span>
            <span class="pager-hint">上一页 右滑 <i class="fa fa-hand-o-right"></i></span>
          </div>

          <div class="right-foot">
            <span>— {{ opened.tag }} · Mixl 的技术书架 —</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ———— 技术书封面标题（书名=技术名） ———— */
.cover-title--tech {
  top: 36px;
  font-size: 16px;
  -webkit-line-clamp: 3;
  letter-spacing: 1px;
}

/* ———— 翻开的书：文章阅读器 ———— */
.reader-overlay {
  position: fixed;
  inset: 0;
  z-index: 60;
  background: rgba(248, 250, 252, 0.82);
  backdrop-filter: blur(10px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  animation: reader-fade 0.28s ease;
}
@keyframes reader-fade {
  from {
    opacity: 0;
  }
}

.open-book {
  position: relative;
  display: flex;
  /* 16:11 摊开的书；margin-top 使展开位置略低于正中 */
  width: min(960px, 94vw);
  aspect-ratio: 16 / 11;
  margin-top: 56px;
  perspective: 2000px;
  filter: drop-shadow(0 32px 48px rgba(15, 23, 42, 0.28));
  animation: book-rise 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}
@keyframes book-rise {
  from {
    opacity: 0;
    transform: translateY(36px) scale(0.94);
  }
}

.reader-close {
  position: absolute;
  top: -16px;
  right: -16px;
  z-index: 5;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #fff;
  border: 1px solid #e2e8f0;
  color: #64748b;
  font-size: 16px;
  box-shadow: 0 8px 20px -8px rgba(15, 23, 42, 0.3);
  transition: all 0.2s;
}
.reader-close:hover {
  color: #ef4444;
  border-color: #fecaca;
  transform: rotate(90deg);
}

.page {
  background: #fff;
  overflow-y: auto;
}

/* 左页：封面内页（与右页等宽 50%） */
.page-left {
  width: 50%;
  border-radius: 18px 4px 4px 18px;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #e7e2d8;
}
.left-hero {
  position: relative;
  margin: 14px 14px 0;
  border-radius: 12px;
  padding: 26px 20px;
  overflow: hidden;
  min-height: 168px;
  display: flex;
  align-items: flex-end;
}
.left-count {
  position: absolute;
  right: 6px;
  top: -18px;
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 110px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.18);
  line-height: 1;
  pointer-events: none;
}
.left-hero-text {
  position: relative;
  color: #fff;
}
.left-label {
  font-size: 11px;
  letter-spacing: 0.3em;
  text-transform: uppercase;
  opacity: 0.85;
  border: 1px solid rgba(255, 255, 255, 0.5);
  padding: 2px 10px;
  border-radius: 999px;
}
.left-title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', 'Kaiti SC', STKaiti, KaiTi, serif;
  font-size: 34px;
  font-weight: 700;
  margin-top: 12px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.25);
}
.left-sub {
  display: block;
  margin-top: 6px;
  font-size: 13px;
  opacity: 0.9;
}
.left-note {
  position: relative;
  padding: 20px;
  flex: 1;
}
.left-note p:first-child {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 17px;
  color: #0f172a;
  font-weight: 700;
}
.left-note-sub {
  margin-top: 10px;
  font-size: 13px;
  line-height: 1.8;
  color: #64748b;
}
.left-deco {
  position: absolute;
  right: 16px;
  bottom: 12px;
  font-size: 34px;
  opacity: 0.35;
}

/* 右页：文章目录（与左页等宽 50%，左右滑动翻页） */
.page-right {
  width: 50%;
  background:
    repeating-linear-gradient(
      180deg,
      transparent 0 31px,
      rgba(148, 163, 184, 0.1) 31px 32px
    ),
    #fdfcf9;
  border-radius: 4px 18px 18px 4px;
  display: flex;
  flex-direction: column;
  transform-origin: left center;
  animation: page-flip 0.85s cubic-bezier(0.22, 1, 0.36, 1) 0.12s backwards;
  touch-action: pan-y; /* 横向手势给我们，纵向仍可滚动列表 */
  user-select: none;
}
@keyframes page-flip {
  from {
    transform: rotateY(-168deg);
  }
}
/* 书脊中缝阴影 */
.page-right::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 26px;
  background: linear-gradient(90deg, rgba(15, 23, 42, 0.16), transparent);
  pointer-events: none;
  border-radius: 4px 0 0 4px;
}

.right-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 22px 12px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.25);
  flex-shrink: 0;
}
.right-head-dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
}
.right-head-title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}
.right-head-count {
  margin-left: auto;
  font-size: 12px;
  color: #64748b;
  background: rgba(148, 163, 184, 0.14);
  padding: 2px 10px;
  border-radius: 999px;
}

.article-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px 14px 8px;
  transform-style: preserve-3d;
  transition: transform 0.18s ease-out; /* 拖动跟手 */
}

/* ———— 滑动翻页动画 ———— */
/* 旧页向左翻走（下一页） */
.turn-out-left {
  transform-origin: left center;
  animation: turnOutLeft 0.26s ease-in forwards;
  pointer-events: none;
}
@keyframes turnOutLeft {
  to {
    transform: rotateY(-102deg);
    opacity: 0.35;
  }
}
/* 旧页向右翻走（上一页） */
.turn-out-right {
  transform-origin: right center;
  animation: turnOutRight 0.26s ease-in forwards;
  pointer-events: none;
}
@keyframes turnOutRight {
  to {
    transform: rotateY(102deg);
    opacity: 0.35;
  }
}
/* 新页从右翻入（下一页） */
.turn-in-right {
  transform-origin: left center;
  animation: turnInRight 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}
@keyframes turnInRight {
  from {
    transform: rotateY(102deg);
    opacity: 0.35;
  }
}
/* 新页从左翻入（上一页） */
.turn-in-left {
  transform-origin: right center;
  animation: turnInLeft 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}
@keyframes turnInLeft {
  from {
    transform: rotateY(-102deg);
    opacity: 0.35;
  }
}
.article-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  text-align: left;
  padding: 13px 10px;
  border-radius: 10px;
  border-bottom: 1px dashed rgba(148, 163, 184, 0.3);
  transition: all 0.2s;
}
.article-row:hover {
  background: rgba(59, 130, 246, 0.06);
  border-bottom-color: transparent;
  transform: translateX(4px);
}
.row-no {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 13px;
  font-weight: 700;
  color: #94a3b8;
  font-variant-numeric: tabular-nums;
  flex-shrink: 0;
}
.article-row:hover .row-no {
  color: #3b82f6;
}
.row-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.row-title {
  font-size: 14.5px;
  color: #1f2937;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.article-row:hover .row-title {
  color: #2563eb;
}
.row-date {
  font-size: 11.5px;
  color: #94a3b8;
  font-variant-numeric: tabular-nums;
}
.row-arrow {
  color: #cbd5e1;
  font-size: 14px;
  flex-shrink: 0;
  transition: all 0.2s;
}
.article-row:hover .row-arrow {
  color: #3b82f6;
  transform: translateX(3px);
}
.empty-tip {
  text-align: center;
  color: #94a3b8;
  font-size: 13.5px;
  padding: 40px 0;
}

.right-foot {
  flex-shrink: 0;
  padding: 10px 22px 16px;
  text-align: center;
  font-size: 11.5px;
  color: #a8a29e;
  letter-spacing: 0.12em;
  border-top: 1px solid rgba(148, 163, 184, 0.25);
}

/* 翻页区：页码 + 滑动提示 */
.pager {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 18px;
  border-top: 1px dashed rgba(148, 163, 184, 0.4);
  background: rgba(255, 255, 255, 0.7);
}
.pager-hint {
  font-size: 11.5px;
  color: #94a3b8;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.pager-no {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 13.5px;
  color: #475569;
  font-weight: 700;
  letter-spacing: 0.08em;
  font-variant-numeric: tabular-nums;
}

/* ———— 3D 场景 ———— */
.shelf-scene {
  position: relative;
  height: clamp(500px, 68vh, 700px);
  perspective: 1400px;
  perspective-origin: 50% 38%;
  cursor: grab;
  touch-action: pan-y;
  animation: scene-in 0.55s ease 0.05s backwards;
}
@keyframes scene-in {
  from {
    opacity: 0;
  }
}
.shelf-scene:active {
  cursor: grabbing;
}

.shelf-turntable {
  position: absolute;
  inset: 0;
  transform-style: preserve-3d;
}

/* 中轴立柱 */
.shelf-axis {
  position: absolute;
  left: 50%;
  top: 8%;
  bottom: 8%;
  width: 5px;
  margin-left: -2.5px;
  border-radius: 999px;
  background: linear-gradient(
    180deg,
    rgba(59, 130, 246, 0.05),
    rgba(59, 130, 246, 0.35) 20%,
    rgba(6, 182, 214, 0.35) 80%,
    rgba(6, 182, 214, 0.05)
  );
  box-shadow: 0 0 12px rgba(59, 130, 246, 0.25);
  animation: soft-in 0.8s ease 0.18s backwards;
}
@keyframes soft-in {
  from {
    opacity: 0;
  }
}

/* 底座圆盘 */
.base-disc {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 340px;
  height: 340px;
  margin: -170px 0 0 -170px;
  border-radius: 50%;
  background:
    radial-gradient(circle at 50% 42%, #ffffff 0%, #f1f5f9 55%, #e2e8f0 100%);
  border: 2px solid rgba(59, 130, 246, 0.3);
  box-shadow:
    0 0 0 8px rgba(59, 130, 246, 0.05),
    0 26px 40px -22px rgba(15, 23, 42, 0.35),
    inset 0 0 30px rgba(59, 130, 246, 0.08);
  animation: soft-in 0.8s ease 0.18s backwards;
}
.base-disc::after {
  content: '';
  position: absolute;
  inset: 46px;
  border-radius: 50%;
  border: 1px dashed rgba(59, 130, 246, 0.35);
}

/* 悬臂托板：书底向中轴延伸的台阶面 */
.plank {
  position: absolute;
  left: -49px;
  top: 57px;
  width: 98px;
  transform: rotateX(-90deg);
  transform-origin: 50% 0;
  background: linear-gradient(180deg, #f8fafc 0%, #e2e8f0 100%);
  border: 1px solid #cbd5e1;
  border-top: 0;
  border-radius: 0 0 3px 3px;
  box-shadow: 0 6px 14px -8px rgba(15, 23, 42, 0.35);
  pointer-events: none;
}

/* 底座阴影 */
.shelf-floor {
  position: absolute;
  left: 18%;
  right: 18%;
  bottom: 4%;
  height: 80px;
  background: radial-gradient(ellipse at center, rgba(15, 23, 42, 0.15), transparent 68%);
  filter: blur(10px);
  pointer-events: none;
  animation: soft-in 0.8s ease 0.12s backwards;
}

/* ———— 螺旋书位 ———— */
.book-slot {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 0;
  height: 0;
  transform-style: preserve-3d;
}

/* 小书：78 × 114 */
.book {
  position: absolute;
  left: -39px;
  top: -57px;
  width: 78px;
  height: 114px;
  transform-style: preserve-3d;
  cursor: pointer;
  outline: none;
  animation: book-in 0.55s cubic-bezier(0.16, 1, 0.3, 1) var(--d, 0s) backwards;
}
/* 注意：hover 不要给 .book 加 transform/filter ——
   filter 会扁平化 preserve-3d 子树，与封面 backface-visibility 组合会导致封面被剔除不显示。
   悬停高亮直接做在封面视觉上（见 .cover hover）。 */
@keyframes book-in {
  0% {
    opacity: 0;
    /* 从轴心下方浮起，同时微微转正入位 */
    transform: translateY(30px) translateZ(-56px) rotateY(-24deg) scale(0.85);
  }
  /* 封面提前显形：35% 时已完全不透明，后段只走位移收尾 */
  35% {
    opacity: 1;
  }
  100% {
    opacity: 1;
    transform: none;
  }
}

/* 封面 */
.cover {
  position: absolute;
  inset: 0;
  border-radius: 3px 5px 5px 3px;
  overflow: hidden;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.18);
  backface-visibility: hidden;
  transition: box-shadow 0.25s ease;
}
/* 悬停高亮：白描边 + 品牌蓝外圈 + 投影（纯视觉，不破坏 3D 上下文） */
.book:hover .cover,
.book:focus-visible .cover {
  box-shadow:
    inset 0 0 0 1px rgba(255, 255, 255, 0.45),
    0 0 0 2px #ffffff,
    0 0 0 4.5px #3b82f6,
    0 10px 22px -8px rgba(15, 23, 42, 0.5);
}
/* 悬停顶部光泽 */
.cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(
    155deg,
    rgba(255, 255, 255, 0.42) 0%,
    rgba(255, 255, 255, 0.08) 38%,
    transparent 56%
  );
  opacity: 0;
  transition: opacity 0.25s ease;
  pointer-events: none;
}
.book:hover .cover::after,
.book:focus-visible .cover::after {
  opacity: 1;
}
.cover-inlay {
  position: absolute;
  inset: 4px;
  border: 1px solid rgba(255, 255, 255, 0.32);
  border-radius: 2px 3px 3px 2px;
  pointer-events: none;
}
.cover-year {
  position: absolute;
  right: 1px;
  top: -8px;
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 40px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.16);
  letter-spacing: -2px;
  pointer-events: none;
}
.cover-month {
  position: absolute;
  top: 8px;
  left: 8px;
  font-size: 9px;
  color: rgba(255, 255, 255, 0.92);
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.3);
  padding: 1px 6px;
  border-radius: 999px;
}
.cover-title {
  position: absolute;
  left: 9px;
  right: 9px;
  top: 32px;
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', 'Kaiti SC', STKaiti, KaiTi, serif;
  font-size: 11.5px;
  font-weight: 700;
  line-height: 1.4;
  color: #fff;
  text-shadow: 0 1px 6px rgba(0, 0, 0, 0.28);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
/* 封面底部分类徽章 */
.cover-tag {
  position: absolute;
  left: 9px;
  bottom: 8px;
  max-width: 62px;
  font-size: 9px;
  color: rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  padding: 1px 6px;
  border-radius: 5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 书脊（左厚度） */
.spine {
  position: absolute;
  left: 0;
  top: 0;
  width: 18px;
  height: 100%;
  transform-origin: 0 50%;
  transform: rotateY(90deg);
  filter: brightness(0.72);
  border-radius: 2px 0 0 2px;
}
/* 书页（右厚度） */
.pages {
  position: absolute;
  right: 0;
  top: 2px;
  width: 18px;
  height: calc(100% - 4px);
  transform-origin: 100% 50%;
  transform: rotateY(-90deg);
  background: repeating-linear-gradient(180deg, #f8fafc 0 2px, #e2e8f0 2px 3px);
}
/* 封底 */
.back {
  position: absolute;
  inset: 0;
  transform: translateZ(-18px);
  border-radius: 3px 5px 5px 3px;
  filter: brightness(0.55);
}

@media (prefers-reduced-motion: reduce) {
  .book,
  .shelf-scene,
  .shelf-floor,
  .shelf-axis,
  .base-disc {
    animation: none;
  }
  .cover,
  .cover::after {
    transition: none;
  }
  .page-right,
  .turn-out-left,
  .turn-out-right,
  .turn-in-left,
  .turn-in-right {
    animation: none !important;
  }
}

/* ———— 小屏：单页模式（16:9 双页太挤） ———— */
@media (max-width: 768px) {
  .open-book {
    width: min(520px, 94vw);
    aspect-ratio: auto;
    height: min(640px, 84vh);
    flex-direction: column;
  }
  .page-left {
    display: none;
  }
  .page-right {
    width: 100%;
    border-radius: 18px;
    animation: none;
  }
}
</style>
