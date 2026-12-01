<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

/**
 * 首页时间条：模拟表盘 + 文楷大字时间 + 日期/问候 + 今日进度
 * compact：竖排紧凑模式（首页右栏）
 */
const props = defineProps({
  compact: { type: Boolean, default: false },
})

const now = ref(new Date())
let timer = null

const WEEKDAYS = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

const pad = (n) => String(n).padStart(2, '0')

const hours = computed(() => pad(now.value.getHours()))
const minutes = computed(() => pad(now.value.getMinutes()))
const seconds = computed(() => pad(now.value.getSeconds()))

const dateText = computed(() => {
  const d = now.value
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
})
const weekday = computed(() => WEEKDAYS[now.value.getDay()])

/** 时段问候（书房调性） */
const greeting = computed(() => {
  const h = now.value.getHours()
  if (h >= 5 && h < 8) return '晨光微露'
  if (h >= 8 && h < 12) return '上午好 · 宜读宜写'
  if (h >= 12 && h < 14) return '午间小憩'
  if (h >= 14 && h < 18) return '下午好 · 灵感在线'
  if (h >= 18 && h < 21) return '暮色渐起'
  if (h >= 21 && h < 24) return '夜读时分'
  return '夜深了 · 注意休息'
})

/** 今日进度（0-100） */
const dayProgress = computed(() => {
  const d = now.value
  const sec = d.getHours() * 3600 + d.getMinutes() * 60 + d.getSeconds()
  return (sec / 86400) * 100
})
const progressText = computed(() => `${Math.floor(dayProgress.value)}%`)

/** 表盘指针角度 */
const secondAngle = computed(() => now.value.getSeconds() * 6)
const minuteAngle = computed(() => now.value.getMinutes() * 6 + now.value.getSeconds() * 0.1)
const hourAngle = computed(() => (now.value.getHours() % 12) * 30 + now.value.getMinutes() * 0.5)

onMounted(() => {
  timer = setInterval(() => {
    now.value = new Date()
  }, 1000)
})
onUnmounted(() => clearInterval(timer))
</script>

<template>
  <div class="time-bar bg-white card animate-fade-up" :class="{ 'time-bar--compact': compact }">
    <!-- 顶部品牌渐变细线 -->
    <span class="time-bar__line" aria-hidden="true"></span>

    <!-- 紧凑竖排（右栏）：表盘+时间一行，进度整宽在下 -->
    <template v-if="compact">
      <div class="px-5 pt-5 pb-4 flex items-center gap-4">
        <svg class="clock shrink-0" viewBox="0 0 100 100" role="img" aria-label="模拟时钟">
          <circle cx="50" cy="50" r="47" class="clock__face" />
          <line
            v-for="i in 12"
            :key="i"
            :x1="50 + 40 * Math.sin((i * 30 * Math.PI) / 180)"
            :y1="50 - 40 * Math.cos((i * 30 * Math.PI) / 180)"
            :x2="50 + 44 * Math.sin((i * 30 * Math.PI) / 180)"
            :y2="50 - 44 * Math.cos((i * 30 * Math.PI) / 180)"
            :class="i % 3 === 0 ? 'clock__tick clock__tick--major' : 'clock__tick'"
          />
          <g class="clock__hand clock__hand--hour" :style="{ transform: `rotate(${hourAngle}deg)` }">
            <rect x="48.5" y="26" width="3" height="27" rx="1.5" />
          </g>
          <g class="clock__hand clock__hand--minute" :style="{ transform: `rotate(${minuteAngle}deg)` }">
            <rect x="49" y="14" width="2" height="39" rx="1" />
          </g>
          <g class="clock__hand clock__hand--second" :style="{ transform: `rotate(${secondAngle}deg)` }">
            <rect x="49.4" y="10" width="1.2" height="44" rx="0.6" />
            <circle cx="50" cy="58" r="2.4" />
          </g>
          <circle cx="50" cy="50" r="3" class="clock__pin" />
        </svg>

        <div class="min-w-0">
          <div class="font-display font-bold text-ink leading-none tabular-nums time-digits">
            <span>{{ hours }}</span>
            <span class="time-colon">:</span>
            <span>{{ minutes }}</span>
            <span class="time-colon">:</span>
            <span class="time-seconds" :key="seconds">{{ seconds }}</span>
          </div>
          <div class="mt-2 flex items-center gap-2 flex-wrap">
            <span class="font-display text-[13px] text-gray-500">{{ dateText }}</span>
            <span class="px-2 py-0.5 rounded-full text-[10.5px] font-medium bg-brand/10 text-brand border border-brand/20">
              {{ greeting }}
            </span>
          </div>
        </div>
      </div>

      <div class="px-5 pb-5">
        <div class="flex items-center justify-between gap-2 mb-1.5">
          <span class="text-xs text-gray-400 tracking-wider">今日进度</span>
          <span class="font-display font-bold text-brand text-lg leading-none tabular-nums">{{ progressText }}</span>
        </div>
        <div class="h-1.5 w-full rounded-full bg-slate-100 overflow-hidden">
          <div
            class="h-full rounded-full bg-gradient-to-r from-brand to-accent transition-[width] duration-700 ease-out"
            :style="{ width: dayProgress + '%' }"
          ></div>
        </div>
        <div class="mt-1.5 text-[11px] text-gray-400">时光不辍 · 记录不止</div>
      </div>
    </template>

    <!-- 默认横排（全宽） -->
    <div v-else class="flex flex-col sm:flex-row items-center gap-5 sm:gap-7 px-5 sm:px-7 py-5">
      <!-- 模拟表盘 -->
      <svg class="clock shrink-0" viewBox="0 0 100 100" role="img" aria-label="模拟时钟">
        <circle cx="50" cy="50" r="47" class="clock__face" />
        <!-- 12 刻度 -->
        <line
          v-for="i in 12"
          :key="i"
          :x1="50 + 40 * Math.sin((i * 30 * Math.PI) / 180)"
          :y1="50 - 40 * Math.cos((i * 30 * Math.PI) / 180)"
          :x2="50 + 44 * Math.sin((i * 30 * Math.PI) / 180)"
          :y2="50 - 44 * Math.cos((i * 30 * Math.PI) / 180)"
          :class="i % 3 === 0 ? 'clock__tick clock__tick--major' : 'clock__tick'"
        />
        <!-- 时针 -->
        <g class="clock__hand clock__hand--hour" :style="{ transform: `rotate(${hourAngle}deg)` }">
          <rect x="48.5" y="26" width="3" height="27" rx="1.5" />
        </g>
        <!-- 分针 -->
        <g class="clock__hand clock__hand--minute" :style="{ transform: `rotate(${minuteAngle}deg)` }">
          <rect x="49" y="14" width="2" height="39" rx="1" />
        </g>
        <!-- 秒针（品牌色 + 配重尾） -->
        <g class="clock__hand clock__hand--second" :style="{ transform: `rotate(${secondAngle}deg)` }">
          <rect x="49.4" y="10" width="1.2" height="44" rx="0.6" />
          <circle cx="50" cy="58" r="2.4" />
        </g>
        <circle cx="50" cy="50" r="3" class="clock__pin" />
      </svg>

      <!-- 时间 -->
      <div class="text-center sm:text-left shrink-0">
        <div class="font-display font-bold text-ink leading-none tabular-nums time-digits">
          <span>{{ hours }}</span>
          <span class="time-colon">:</span>
          <span>{{ minutes }}</span>
          <span class="time-colon">:</span>
          <span class="time-seconds" :key="seconds">{{ seconds }}</span>
        </div>
        <div class="mt-2.5 flex items-center justify-center sm:justify-start gap-2.5 flex-wrap">
          <span class="font-display text-sm text-gray-500">{{ dateText }} · {{ weekday }}</span>
          <span class="px-2.5 py-0.5 rounded-full text-[11px] font-medium bg-brand/10 text-brand border border-brand/20">
            {{ greeting }}
          </span>
        </div>
      </div>

      <!-- 今日进度 -->
      <div class="sm:ml-auto w-full sm:w-auto text-center sm:text-right">
        <div class="flex items-center justify-center sm:justify-end gap-2 baseline">
          <span class="text-xs text-gray-400 tracking-wider">今日进度</span>
          <span class="font-display font-bold text-brand text-xl leading-none tabular-nums">{{ progressText }}</span>
        </div>
        <div class="mt-2 h-1.5 w-40 sm:w-48 rounded-full bg-slate-100 overflow-hidden mx-auto sm:ml-auto sm:mr-0">
          <div
            class="h-full rounded-full bg-gradient-to-r from-brand to-accent transition-[width] duration-700 ease-out"
            :style="{ width: dayProgress + '%' }"
          ></div>
        </div>
        <div class="mt-1.5 text-[11px] text-gray-400">时光不辍 · 记录不止</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.time-bar {
  position: relative;
  overflow: hidden;
}

/* ———— 紧凑竖排（首页右栏） ———— */
.time-bar--compact .clock {
  width: 58px;
  height: 58px;
}
.time-bar--compact .time-digits {
  font-size: clamp(26px, 4vw, 32px);
}

/* 顶部品牌渐变细线（与成长横幅同源配色） */
.time-bar__line {
  position: absolute;
  inset-x: 0;
  top: 0;
  height: 3px;
  background: linear-gradient(90deg, #3b82f6, #06b6d4, #a78bfa);
}

/* ———— 表盘 ———— */
.clock {
  width: 68px;
  height: 68px;
}
.clock__face {
  fill: #f8fafc;
  stroke: #e2e8f0;
  stroke-width: 2;
}
.clock__tick {
  stroke: #cbd5e1;
  stroke-width: 1.5;
  stroke-linecap: round;
}
.clock__tick--major {
  stroke: #94a3b8;
  stroke-width: 2.5;
}
.clock__hand {
  transform-box: view-box;
  transform-origin: 50px 50px;
}
.clock__hand rect,
.clock__hand circle {
  fill: #0f172a;
}
.clock__hand--hour rect {
  fill: #334155;
}
.clock__hand--minute rect {
  fill: #475569;
}
/* 秒针：滴答过冲感 */
.clock__hand--second {
  transition: transform 0.28s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.clock__hand--second rect,
.clock__hand--second circle {
  fill: #3b82f6;
}
.clock__pin {
  fill: #0f172a;
  stroke: #fff;
  stroke-width: 1.5;
}

/* ———— 时间数字 ———— */
.time-digits {
  font-size: clamp(34px, 6vw, 46px);
  letter-spacing: 0.02em;
}
.time-colon {
  color: #cbd5e1;
  font-weight: 400;
  margin: 0 2px;
  animation: colon-blink 2s ease-in-out infinite;
}
@keyframes colon-blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}
/* 秒数跳变微弹 */
.time-seconds {
  color: #3b82f6;
  display: inline-block;
  animation: sec-pop 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}
@keyframes sec-pop {
  from {
    transform: translateY(-5px) scale(0.92);
    opacity: 0.4;
  }
  to {
    transform: translateY(0) scale(1);
    opacity: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .clock__hand--second,
  .time-seconds,
  .time-colon {
    transition: none;
    animation: none;
  }
}
</style>
