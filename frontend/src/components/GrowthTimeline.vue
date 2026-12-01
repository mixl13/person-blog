<script setup>
/**
 * 成长经历 · 3D 光之路（纯前端，不依赖后端）
 * 一条带透视的路从近处延伸向远方，路上三个发光节点各代表一段经历，
 * 经历卡片从节点上「立」起来（抵消地面倾角，正对观众）。
 * 整个场景随鼠标轻微转动视差；移动端降级为竖直光路时间线。
 */
import { ref, onMounted, onUnmounted } from 'vue'

const stages = [
  {
    step: '01',
    year: '2020',
    date: '2020.09',
    tag: '大学 · 启程',
    title: '踏入大学校门',
    icon: 'fa-graduation-cap',
    // 地面坐标（百分比，与 SVG viewBox 1000×600 对应）
    x: 18,
    y: 92,
    text: '四年本科学习，建立专业知识框架，在社团实践中锻炼协作能力，从被动接收知识转向主动规划方向。',
  },
  {
    step: '02',
    year: '2024',
    date: '2024.06',
    tag: '上海 · 职场启蒙',
    title: '第一份工作',
    icon: 'fa-building-o',
    x: 40,
    y: 82,
    text: '毕业赴上海开启第一份工作，适应职业规范与快节奏环境，完成从校园到职场的初步转变。',
  },
  {
    step: '03',
    year: '2025',
    date: '2025.03 – 2026.11',
    tag: '广州 · 稳定积累',
    title: '转赴广州，站稳脚跟',
    icon: 'fa-map-marker',
    x: 63,
    y: 71,
    text: '2025 年 3 月转赴广州，重新适应环境、独立承担事务，在变化中快速调整、站稳脚跟。2026 年 11 月，这段旅程告一段落。',
  },
  {
    step: '04',
    year: '2026',
    date: '2026.11 – 至今',
    tag: '下一站 · 进行中',
    title: '寻找下一站',
    icon: 'fa-compass',
    x: 87,
    y: 59,
    now: true,
    text: '2026 年 11 月，站在新的结点上。带着四年积累与三年职场沉淀，开放地寻找下一站——把经验带进新的城市与挑战里。',
  },
]

// 路径中心线（与 SVG viewBox 对应，逐段锚定四个节点：180,552 / 400,492 / 630,426 / 870,354）
const roadPath =
  'M 40 562 C 105 555, 148 554, 180 552 C 265 535, 335 513, 400 492 C 485 467, 560 447, 630 426 C 725 395, 805 371, 870 354 C 892 349, 908 345, 920 342'

// —— 鼠标视差 ——
const sectionEl = ref(null)

// —— 进入页面时的浅蓝跳跃光球（逐点抛物线腾空） ——
const stageEl = ref(null)
const jumpBallEl = ref(null)
let jumpTimer = 0
let jumpRaf = 0
let jumpWait = 0
let jumpAbort = false

const wait = (ms) =>
  new Promise((resolve) => {
    jumpWait = window.setTimeout(resolve, ms)
  })

/** 光球从 (x1,y1) 抛物线跳到 (x2,y2)，带挤压拉伸与彗尾 */
function flyTo(x1, y1, x2, y2, dur, arc) {
  return new Promise((resolve) => {
    const ball = jumpBallEl.value
    if (!ball || jumpAbort) return resolve()

    const t0 = performance.now()
    // 起跳快、落地缓
    const ease = (t) => (t < 0.5 ? 2 * t * t : 1 - (-2 * t + 2) ** 2 / 2)

    let lastX = x1
    let lastY = y1

    ball.style.transition = 'none'
    ball.style.opacity = '1'
    ball.style.transform = 'none'
    ball.style.setProperty('--trail-opacity', '0')
    ball.style.left = `${x1}px`
    ball.style.top = `${y1}px`

    const frame = (now) => {
      if (jumpAbort) return resolve()
      const raw = Math.min((now - t0) / dur, 1)
      const t = ease(raw)
      const x = x1 + (x2 - x1) * t
      // 抛物弧：sin 拱起，段中点腾空最高
      const y = y1 + (y2 - y1) * t - arc * Math.sin(Math.PI * t)
      ball.style.left = `${x}px`
      ball.style.top = `${y}px`

      // 速度向量 → 彗尾角度 + 挤压拉伸
      const vx = x - lastX
      const vy = y - lastY
      lastX = x
      lastY = y
      const speed = Math.hypot(vx, vy)
      if (speed > 0.4) {
        const angle = (Math.atan2(vy, vx) * 180) / Math.PI
        ball.style.setProperty('--trail-angle', `${angle}deg`)
        const stretch = Math.min(speed / 42, 0.32)
        ball.style.transform = `rotate(${angle}deg) scale(${1 + stretch}, ${1 - stretch * 0.55})`
      }
      ball.style.setProperty('--trail-opacity', Math.min(1, speed / 15).toFixed(2))

      if (raw < 1) {
        jumpRaf = requestAnimationFrame(frame)
      } else {
        spawnRipple(x2, y2)
        resolve()
      }
    }
    jumpRaf = requestAnimationFrame(frame)
  })
}

/** 落点扩散涟漪 */
function spawnRipple(x, y) {
  const stage = stageEl.value
  if (!stage || jumpAbort) return
  const el = document.createElement('span')
  el.className = 'jump-ripple'
  el.style.left = `${x}px`
  el.style.top = `${y}px`
  stage.appendChild(el)
  window.setTimeout(() => el.remove(), 700)
}

async function playJump() {
  // 仅桌面播放；减弱动效模式跳过
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  if (!window.matchMedia('(min-width: 1024px)').matches) return

  const stage = stageEl.value
  const ball = jumpBallEl.value
  const nodes = sectionEl.value?.querySelectorAll('.road-node')
  if (!stage || !ball || !nodes || nodes.length < 2) return

  // 全部节点的实时屏幕坐标（已含地面透视变换）
  const sr = stage.getBoundingClientRect()
  if (!sr.width) return
  const pts = [...nodes].map((n) => {
    const r = n.getBoundingClientRect()
    return { x: r.left - sr.left, y: r.top - sr.top }
  })

  const segDur = 1350 // 单段跳跃时长（慢一点）
  const pause = 350 // 落地停顿，逐点感
  const arcOf = (a, b) => Math.min(140, Math.max(85, Math.abs(b.x - a.x) * 0.32))

  // 逐点抛物线：起点 → 中间各点 → 终点，一段一跳
  for (let i = 0; i < pts.length - 1; i++) {
    await flyTo(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, segDur, arcOf(pts[i], pts[i + 1]))
    if (jumpAbort) return
    if (i < pts.length - 2) {
      await wait(pause)
      if (jumpAbort) return
    }
  }

  // 终点：轻微绽放后淡出
  ball.style.transition = 'transform 0.35s ease, opacity 0.45s ease 0.1s'
  ball.style.transform = 'scale(1.6)'
  ball.style.opacity = '0'
}

function onMove(e) {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  const el = sectionEl.value
  if (!el) return
  const r = el.getBoundingClientRect()
  const x = ((e.clientX - r.left) / r.width - 0.5) * 2
  const y = ((e.clientY - r.top) / r.height - 0.5) * 2
  el.style.setProperty('--ry', `${(x * 4).toFixed(2)}deg`)
  el.style.setProperty('--rx', `${(-y * 3).toFixed(2)}deg`)
}

function onLeave() {
  const el = sectionEl.value
  if (!el) return
  el.style.setProperty('--rx', '0deg')
  el.style.setProperty('--ry', '0deg')
}

onMounted(() => {
  sectionEl.value?.addEventListener('mousemove', onMove)
  sectionEl.value?.addEventListener('mouseleave', onLeave)
  // 等入场动画铺开后再起跳
  jumpTimer = window.setTimeout(playJump, 900)
})

onUnmounted(() => {
  jumpAbort = true
  sectionEl.value?.removeEventListener('mousemove', onMove)
  sectionEl.value?.removeEventListener('mouseleave', onLeave)
  if (jumpTimer) window.clearTimeout(jumpTimer)
  if (jumpWait) window.clearTimeout(jumpWait)
  if (jumpRaf) cancelAnimationFrame(jumpRaf)
})
</script>

<template>
  <section ref="sectionEl" class="road-scene">
    <header class="mb-0">
      <p class="text-brand tracking-[0.3em] text-[11px] uppercase mb-1.5">Growth Journey</p>
      <h2 class="text-xl sm:text-2xl font-display font-bold text-ink">成长经历</h2>
    </header>

    <!-- ===== 3D 光之路（桌面） ===== -->
    <div ref="stageEl" class="road-stage">
      <div class="road-world">
        <!-- 躺在地面上的路 -->
        <div class="road-ground">
          <svg
            class="road-map"
            viewBox="0 0 1000 600"
            preserveAspectRatio="none"
            aria-hidden="true"
          >
            <defs>
              <linearGradient id="roadGrad" x1="40" y1="565" x2="920" y2="330" gradientUnits="userSpaceOnUse">
                <stop stop-color="#3b82f6" stop-opacity="0.25" />
                <stop offset="0.5" stop-color="#3b82f6" stop-opacity="0.9" />
                <stop offset="1" stop-color="#06b6d4" />
              </linearGradient>
              <radialGradient id="gridFade" cx="50%" cy="50%" r="65%">
                <stop offset="0.55" stop-color="#fff" stop-opacity="1" />
                <stop offset="1" stop-color="#fff" stop-opacity="0" />
              </radialGradient>
              <mask id="gridMask">
                <rect width="1000" height="600" fill="url(#gridFade)" />
              </mask>
              <filter id="nodeGlow" x="-80%" y="-80%" width="260%" height="260%">
                <feGaussianBlur stdDeviation="7" result="b" />
                <feMerge>
                  <feMergeNode in="b" />
                  <feMergeNode in="SourceGraphic" />
                </feMerge>
              </filter>
            </defs>

            <!-- 空间网格（四角渐隐） -->
            <g mask="url(#gridMask)" stroke="rgba(148,163,184,0.35)" stroke-width="1">
              <path v-for="i in 11" :key="`h${i}`" :d="`M 0 ${i * 50} H 1000`" />
              <path v-for="i in 19" :key="`v${i}`" :d="`M ${i * 50} 0 V 600`" />
            </g>

            <!-- 路床：柔和的宽光带 -->
            <path
              :d="roadPath"
              fill="none"
              stroke="rgba(59,130,246,0.13)"
              stroke-width="38"
              stroke-linecap="round"
            />
            <!-- 主路 -->
            <path
              :d="roadPath"
              fill="none"
              stroke="url(#roadGrad)"
              stroke-width="9"
              stroke-linecap="round"
              filter="url(#nodeGlow)"
              pathLength="1000"
              class="road-main"
            />
            <!-- 中央流光虚线：向远方流动 -->
            <path
              :d="roadPath"
              fill="none"
              stroke="rgba(255,255,255,0.9)"
              stroke-width="2.5"
              stroke-dasharray="12 20"
              stroke-linecap="round"
              class="road-dash"
            />

            <!-- 路面年份刻字 -->
            <text
              v-for="s in stages"
              :key="`t${s.year}`"
              :x="s.x * 10 - 10"
              :y="s.y * 6 + 62"
              class="road-milestone"
            >{{ s.year }}</text>

            <!-- 沿路流动的光点 ×3 -->
            <circle
              v-for="i in 3"
              :key="`p${i}`"
              r="5.5"
              fill="#67e8f9"
              filter="url(#nodeGlow)"
            >
              <animateMotion
                :dur="'4.5s'"
                :begin="`${(i - 1) * 1.5}s`"
                repeatCount="indefinite"
                :path="roadPath"
              />
            </circle>
          </svg>

          <!-- 路上的节点（点） + 从节点立起的经历卡片 -->
          <template v-for="(s, i) in stages" :key="s.year">
            <div
              class="road-node animate-fade-up"
              :style="{ left: `${s.x}%`, top: `${s.y}%`, animationDelay: `${0.3 + i * 0.14}s` }"
            >
              <span class="node-stem"></span>
              <span class="node-ring"></span>
              <span class="node-core"></span>
            </div>

            <article
              class="exp-card"
              :class="{ 'is-current': s.now }"
              :style="{
                left: `${s.x}%`,
                top: `${s.y}%`,
                animationDelay: `${0.42 + i * 0.14}s`,
              }"
            >
              <span class="card-node" aria-hidden="true"></span>
              <div class="card-meta">
                <span class="card-step">{{ s.step }}</span>
                <span class="card-date">
                  <i class="fa" :class="s.icon" aria-hidden="true"></i>{{ s.date }}
                </span>
              </div>
              <div class="card-tag">
                {{ s.tag }}
                <span v-if="s.now" class="card-now">NOW</span>
              </div>
              <h3 class="card-title">{{ s.title }}</h3>
              <p class="card-text">{{ s.text }}</p>
            </article>
          </template>
        </div>
      </div>

      <!-- 进入页面时：浅蓝光球从起始节点抛物线跳向终点节点 -->
      <span ref="jumpBallEl" class="jump-ball" aria-hidden="true"></span>
    </div>
  </section>
</template>

<style scoped>
.road-scene {
  --rx: 0deg;
  --ry: 0deg;
  margin-top: 0;
}

/* ———————— 桌面 3D 舞台 ———————— */
.road-stage {
  position: relative;
  height: 420px;
  perspective: 1500px;
  perspective-origin: 50% 40%;
}

.road-world {
  position: absolute;
  inset: 0;
  transform-style: preserve-3d;
  transform: translateY(-16px) rotateX(var(--rx)) rotateY(var(--ry));
  transition: transform 0.25s ease-out;
}

/* 躺平的地面：整条路获得近大远小的透视 */
.road-ground {
  position: absolute;
  inset: 0;
  transform-style: preserve-3d;
  transform: rotateX(80deg) translateZ(-30px) scale(1.06);
}

.road-map {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
}

.road-main {
  stroke-dasharray: 1000;
  stroke-dashoffset: 1000;
  animation: roadDraw 1.6s cubic-bezier(0.4, 0, 0.2, 1) 0.15s forwards;
}
@keyframes roadDraw {
  to {
    stroke-dashoffset: 0;
  }
}

.road-dash {
  animation: dashFlow 1.1s linear infinite;
}
@keyframes dashFlow {
  to {
    stroke-dashoffset: -32;
  }
}

.road-milestone {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-size: 54px;
  font-weight: 700;
  fill: rgba(59, 130, 246, 0.13);
  letter-spacing: 4px;
}

/* 路上的点 */
.road-node {
  position: absolute;
  width: 0;
  height: 0;
  transform-style: preserve-3d;
}
/* 从节点指向卡片的连接杆（躺在地面，随透视压缩） */
.node-stem {
  position: absolute;
  left: 0;
  top: -52px;
  width: 2px;
  height: 52px;
  transform: translateX(-50%);
  background: linear-gradient(180deg, rgba(59, 130, 246, 0.75), rgba(59, 130, 246, 0.12));
  border-radius: 2px;
}
.node-ring,
.node-core {
  position: absolute;
  left: 0;
  top: 0;
  border-radius: 50%;
  transform: translate(-50%, -50%);
}
.node-ring {
  width: 54px;
  height: 54px;
  border: 2px solid rgba(59, 130, 246, 0.6);
  background: rgba(59, 130, 246, 0.1);
  box-shadow: 0 0 26px 6px rgba(59, 130, 246, 0.4);
  animation: ringPulse 2.4s ease-out infinite;
}
.node-core {
  width: 16px;
  height: 16px;
  background: #fff;
  border: 3.5px solid #3b82f6;
  box-shadow: 0 0 16px 5px rgba(59, 130, 246, 0.65);
}
@keyframes ringPulse {
  0% {
    transform: translate(-50%, -50%) scale(0.7);
    opacity: 1;
  }
  70% {
    transform: translate(-50%, -50%) scale(1.5);
    opacity: 0;
  }
  100% {
    transform: translate(-50%, -50%) scale(1.5);
    opacity: 0;
  }
}

/* ———————— 从节点立起的卡片（底边经连接杆悬在节点上方） ———————— */
.exp-card {
  position: absolute;
  width: 236px;
  padding: 0.95rem 1.05rem 1.05rem;
  background: rgba(255, 255, 255, 0.97);
  border: 1px solid rgba(226, 232, 240, 0.95);
  border-radius: 16px;
  /* 底边落在连接杆顶端，并抵消地面倾角 → 正对观众 */
  transform: translate(-50%, calc(-100% - 52px)) rotateX(-80deg);
  transform-origin: 50% 100%;
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 30px 50px -28px rgba(15, 23, 42, 0.35),
    0 10px 24px -14px rgba(59, 130, 246, 0.2);
  transition:
    transform 0.4s cubic-bezier(0.22, 1, 0.36, 1),
    box-shadow 0.4s,
    border-color 0.4s;
  /* 入场：从路面滑起；backwards 让动画结束后交还基础 transform（hover 才生效） */
  animation: cardRise 0.7s cubic-bezier(0.22, 1, 0.36, 1) backwards;
}
@keyframes cardRise {
  from {
    opacity: 0;
    transform: translate(-50%, calc(-100% - 16px)) rotateX(-80deg);
  }
}
.exp-card:hover {
  transform: translate(-50%, calc(-100% - 66px)) rotateX(-80deg);
  border-color: rgba(59, 130, 246, 0.45);
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 44px 60px -30px rgba(15, 23, 42, 0.4),
    0 16px 36px -16px rgba(59, 130, 246, 0.3);
}

/* 移动端用：卡片左侧的点（桌面隐藏） */
.card-node {
  display: none;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  margin-bottom: 0.5rem;
}
.card-step {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 1.7rem;
  height: 1.7rem;
  padding: 0 0.3rem;
  border-radius: 999px;
  background: linear-gradient(135deg, #3b82f6, #06b6d4);
  color: #fff;
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.05em;
  box-shadow: 0 5px 12px -6px rgba(59, 130, 246, 0.7);
}
.card-date {
  color: #64748b;
  font-size: 11.5px;
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  letter-spacing: 0.06em;
}
.card-date .fa {
  margin-right: 0.3rem;
  color: #06b6d4;
}
.card-tag {
  display: inline-block;
  padding: 0.18rem 0.55rem;
  border-radius: 999px;
  background: rgba(59, 130, 246, 0.08);
  border: 1px solid rgba(59, 130, 246, 0.18);
  color: #2563eb;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.04em;
  margin-bottom: 0.4rem;
}
/* 进行中阶段：品牌色描边 + NOW 徽章 */
.exp-card.is-current {
  border-color: rgba(59, 130, 246, 0.55);
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 44px 60px -30px rgba(15, 23, 42, 0.4),
    0 0 0 3px rgba(59, 130, 246, 0.12),
    0 0 24px rgba(59, 130, 246, 0.18);
}
.card-now {
  display: inline-block;
  margin-left: 0.4rem;
  padding: 0.05rem 0.45rem;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #06b6d4);
  color: #fff;
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.14em;
  vertical-align: 1px;
}
.card-title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', 'Kaiti SC', STKaiti, KaiTi, serif;
  font-size: 1rem;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 0.35rem;
}
.card-text {
  font-size: 12.5px;
  line-height: 1.75;
  color: #64748b;
}

/* ———————— 跳跃光球（能量球质感：高光 + 体积 + 彗尾） ———————— */
.jump-ball {
  --trail-angle: 0deg;
  --trail-opacity: 0;
  position: absolute;
  left: 0;
  top: 0;
  width: 20px;
  height: 20px;
  margin: -10px 0 0 -10px; /* left/top 指向球心 */
  border-radius: 50%;
  /* 高光点 → 亮核 → 体积边缘 */
  background:
    radial-gradient(circle at 32% 26%, rgba(255, 255, 255, 0.95) 0%, rgba(255, 255, 255, 0) 30%),
    radial-gradient(circle at 50% 58%, #e0f7ff 0%, #7dd3fc 42%, #0ea5e9 76%, #0369a1 100%);
  box-shadow:
    inset 0 -3px 6px rgba(3, 105, 161, 0.4),
    inset 0 2px 3px rgba(255, 255, 255, 0.85),
    0 0 10px 3px rgba(56, 189, 248, 0.75),
    0 0 30px 12px rgba(56, 189, 248, 0.32),
    0 0 64px 24px rgba(14, 165, 233, 0.14);
  opacity: 0;
  pointer-events: none;
  z-index: 5;
  will-change: left, top, transform;
}

/* 速度彗尾：指向运动反方向的模糊流光 */
.jump-ball::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 52px;
  height: 14px;
  transform: translate(-118%, -50%) rotate(var(--trail-angle));
  background: linear-gradient(90deg, rgba(125, 211, 252, 0) 0%, rgba(125, 211, 252, 0.55) 70%, rgba(224, 247, 255, 0.85) 100%);
  border-radius: 50%;
  filter: blur(3.5px);
  opacity: var(--trail-opacity);
  pointer-events: none;
}

/* 落点涟漪 */
.jump-ripple {
  position: absolute;
  width: 28px;
  height: 28px;
  margin: -14px 0 0 -14px;
  border-radius: 50%;
  border: 2px solid rgba(56, 189, 248, 0.75);
  box-shadow: 0 0 14px 3px rgba(56, 189, 248, 0.35), inset 0 0 8px rgba(56, 189, 248, 0.3);
  pointer-events: none;
  z-index: 4;
  animation: ripple-out 0.6s ease-out forwards;
}
@keyframes ripple-out {
  from {
    transform: scale(0.35);
    opacity: 0.95;
  }
  to {
    transform: scale(2.4);
    opacity: 0;
  }
}

/* ———————— 移动端：竖直光路时间线（保留点与线） ———————— */
@media (max-width: 1023px) {
  .road-stage {
    height: auto;
    perspective: none;
  }
  .road-world {
    position: static;
    transform: none;
    transition: none;
  }
  .road-ground {
    position: relative;
    inset: auto;
    transform: none;
    padding: 0 0 0 38px;
  }
  .road-map {
    display: none;
  }
  .road-ground::before {
    content: '';
    position: absolute;
    left: 8px;
    top: 14px;
    bottom: 30px;
    width: 3px;
    border-radius: 999px;
    background: linear-gradient(180deg, #3b82f6, #06b6d4 55%, rgba(6, 182, 214, 0.15));
    box-shadow: 0 0 10px rgba(59, 130, 246, 0.4);
  }
  .road-node {
    display: none;
  }
  .exp-card {
    position: relative;
    left: auto !important;
    top: auto !important;
    width: 100%;
    margin-bottom: 1.4rem;
    transform: none;
    animation: none;
  }
  .exp-card:hover {
    transform: translateY(-3px);
  }
  .card-node {
    display: block;
    position: absolute;
    left: -36.5px;
    top: 26px;
    width: 13px;
    height: 13px;
    border-radius: 50%;
    background: #fff;
    border: 3px solid #3b82f6;
    box-shadow: 0 0 12px 3px rgba(59, 130, 246, 0.55);
  }
}

/* ———————— 减弱动效 ———————— */
@media (prefers-reduced-motion: reduce) {
  .road-scene {
    --rx: 0deg !important;
    --ry: 0deg !important;
  }
  .road-world,
  .road-main,
  .road-dash,
  .node-ring,
  .exp-card {
    transition: none !important;
    animation: none !important;
  }
  .road-main {
    stroke-dashoffset: 0;
  }
}
</style>
