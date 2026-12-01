<script setup>
import { ref, computed, onMounted } from 'vue'
import UserAvatar from '@/components/UserAvatar.vue'
import TimeBar from '@/components/TimeBar.vue'
import { hero, profile as mockProfile, quickLinks } from '@/mock'
import * as articleApi from '@/api/article'
import * as planApi from '@/api/plan'
import * as profileApi from '@/api/profile'
import { http } from '@/api/request'

/**
 * 首页 · 编辑部行式排版（模仿 tailwind-nextjs-starter-blog）
 * - 巨型标题 + 描述句头部，细分隔线 divide-y 贯穿全页
 * - 文章为「日期 | 标题/标签/摘要」行式列表，无卡片盒
 * - 统计内联为小字行，计划/入口同样行式化，消除盒子留白
 */
const profile = ref({ ...mockProfile })

const latest = ref([])
const recentPlans = ref([])

const statData = ref({ articleCount: 0, planCount: 0, archiveYearCount: 0, categoryCount: 0 })

const stats = computed(() => [
  { value: statData.value.articleCount, unit: '篇', label: '文章' },
  { value: statData.value.planCount, unit: '项', label: '计划' },
  { value: statData.value.archiveYearCount, unit: '年', label: '归档' },
  { value: statData.value.categoryCount, unit: '类', label: '分类' },
])

const planStatusMeta = {
  not_started: { label: '未开始', dot: 'bg-slate-300' },
  doing: { label: '进行中', dot: 'bg-brand' },
  done: { label: '已完成', dot: 'bg-emerald-500' },
}

/** 文章日期 → MM.DD */
function shortDate(d) {
  if (!d) return ''
  const m = String(d).match(/(\d{4})-(\d{2})-(\d{2})/)
  return m ? `${m[1]}.${m[2]}.${m[3]}` : d
}

onMounted(async () => {
  try {
    const data = await profileApi.get()
    for (const key of Object.keys(mockProfile)) {
      if (data && data[key] != null) profile.value[key] = data[key]
    }
  } catch {
    // 接口失败保持 mock
  }
  try {
    latest.value = await articleApi.latest(5)
  } catch {
    latest.value = []
  }
  try {
    recentPlans.value = await planApi.list({ limit: 3 })
  } catch {
    recentPlans.value = []
  }
  try {
    statData.value = await http.get('/stats')
  } catch {
    // 统计失败保持 0
  }
})
</script>

<template>
  <div class="-mt-4 lg:-mt-6">
    <!-- ===== 头部：巨型标题 + 描述 + 统计小字 | 右侧时钟 ===== -->
    <section
      class="grid grid-cols-1 lg:grid-cols-[1fr_300px] gap-8 items-start pt-4 pb-6 border-b border-[#e7edf5]"
    >
      <div>
        <p
          class="text-brand font-medium tracking-[0.3em] text-[11px] uppercase mb-3 animate-fade-up"
        >
          My Blog · 个人博客
        </p>
        <h1
          class="relative pb-1 font-display font-extrabold text-ink leading-[1.06] tracking-tight animate-fade-up text-[44px] sm:text-6xl cursor-default transition-[color] duration-500 hover:bg-gradient-to-r hover:from-brand hover:via-accent hover:to-violet-400 hover:bg-clip-text hover:text-transparent"
          style="animation-delay: 0.06s"
        >
          Latest<span class="text-brand">.</span>
        </h1>
        <p
          class="text-gray-500 text-base sm:text-lg leading-relaxed mt-4 max-w-2xl animate-fade-up"
          style="animation-delay: 0.14s"
        >
          {{ hero.subtitle }}这里是 {{ profile.name }} 的个人站点，用文字沉淀工程实践与生活观察。
        </p>

        <!-- 统计：内联小字行（去卡化） -->
        <div
          class="mt-5 flex flex-wrap items-center gap-x-6 gap-y-2 text-sm text-gray-500 animate-fade-up"
          style="animation-delay: 0.2s"
        >
          <span v-for="s in stats" :key="s.label" class="inline-flex items-center gap-1.5">
            <b
              class="font-display font-bold text-xl tabular-nums bg-gradient-to-r from-brand to-accent bg-clip-text text-transparent"
            >{{ s.value }}</b>
            <span class="text-gray-400">{{ s.unit }} {{ s.label }}</span>
          </span>
          <span class="hidden sm:inline text-gray-300">|</span>
          <a
            :href="`https://github.com/${profile.github.replace('@', '')}`"
            target="_blank"
            rel="noopener"
            class="inline-flex items-center gap-1.5 text-gray-500 hover:text-brand transition-colors"
          >
            <i class="fa fa-github"></i>{{ profile.github }}
          </a>
          <a
            :href="`mailto:${profile.email}`"
            class="inline-flex items-center gap-1.5 text-gray-500 hover:text-brand transition-colors"
          >
            <i class="fa fa-envelope-o"></i>邮箱
          </a>
        </div>
      </div>

      <!-- 右侧：紧凑时钟 -->
      <TimeBar compact class="animate-fade-up" style="animation-delay: 0.24s" />
    </section>

    <!-- ===== 文章流：行式列表（divide-y） ===== -->
    <section class="divide-y divide-[#e7edf5]">
      <article
        v-for="(item, i) in latest"
        :key="item.id"
        class="py-7 sm:py-8 group animate-fade-up"
        :style="{ animationDelay: `${0.28 + i * 0.07}s` }"
      >
        <div class="space-y-3 xl:grid xl:grid-cols-4 xl:gap-8 xl:space-y-0">
          <!-- 日期列 -->
          <time
            class="block text-sm font-medium text-gray-400 tabular-nums xl:pt-1.5"
            :datetime="item.date"
          >
            {{ shortDate(item.date) }}
          </time>

          <!-- 内容列 -->
          <div class="xl:col-span-3 min-w-0">
            <div class="flex flex-wrap items-center gap-2.5 mb-2">
              <router-link
                :to="`/articles/${item.id}`"
                class="font-display font-bold text-xl sm:text-2xl leading-snug text-ink hover:text-brand transition-colors"
              >
                {{ item.title }}
              </router-link>
            </div>

            <div class="flex flex-wrap items-center gap-2 mb-2.5">
              <span
                class="px-2 py-0.5 rounded-full border text-[11px] font-semibold"
                :class="
                  item.category === '技术'
                    ? 'bg-brand/10 text-brand border-brand/20'
                    : 'bg-orange-50 text-orange-600 border-orange-200/80'
                "
              >
                {{ item.category }}
              </span>
              <span
                v-for="t in item.tags || []"
                :key="t"
                class="text-[12px] text-gray-400 hover:text-brand transition-colors cursor-default"
              >
                #{{ t }}
              </span>
            </div>

            <p class="text-gray-500 leading-relaxed text-[15px] max-w-3xl">
              {{ item.summary }}
            </p>

            <router-link
              :to="`/articles/${item.id}`"
              class="inline-block mt-3 text-sm font-medium text-brand hover:text-blue-700 transition-colors"
            >
              阅读全文 <span class="inline-block transition-transform group-hover:translate-x-1">→</span>
            </router-link>
          </div>
        </div>
      </article>

      <!-- 空态 -->
      <p v-if="!latest.length" class="py-10 text-sm text-gray-400">暂无文章</p>

      <!-- 全部文章：右对齐 -->
      <div class="flex justify-end py-5 animate-fade-up" style="animation-delay: 0.64s">
        <router-link
          to="/articles"
          class="text-sm font-medium text-brand hover:text-blue-700 transition-colors"
        >
          全部文章 &rarr;
        </router-link>
      </div>
    </section>

    <!-- ===== 近期计划：行式 ===== -->
    <section class="pt-8 border-t border-[#e7edf5]">
      <div class="flex items-baseline justify-between mb-1 pb-3 animate-fade-up">
        <h2 class="font-display font-extrabold text-2xl sm:text-3xl text-ink tracking-tight">
          Plans<span class="text-brand">.</span>
        </h2>
        <router-link
          to="/plans"
          class="text-sm font-medium text-brand hover:text-blue-700 transition-colors"
        >
          全部计划 &rarr;
        </router-link>
      </div>

      <ul class="divide-y divide-[#e7edf5]">
        <li
          v-for="(plan, i) in recentPlans"
          :key="plan.id"
          class="py-4 animate-fade-up"
          :style="{ animationDelay: `${0.68 + i * 0.06}s` }"
        >
          <router-link to="/plans" class="block group">
            <div class="flex flex-wrap items-center gap-x-4 gap-y-1.5">
              <span
                class="inline-flex items-center gap-1.5 text-[11px] font-semibold px-2 py-0.5 rounded-full"
                :class="{
                  'bg-brand/10 text-brand': plan.status === 'doing',
                  'bg-emerald-50 text-emerald-600': plan.status === 'done',
                  'bg-slate-100 text-slate-500': plan.status === 'not_started',
                }"
              >
                <span
                  class="w-1.5 h-1.5 rounded-full"
                  :class="planStatusMeta[plan.status].dot"
                ></span>
                {{ planStatusMeta[plan.status].label }}
              </span>
              <router-link
                to="/plans"
                class="font-display font-bold text-base sm:text-lg text-ink group-hover:text-brand transition-colors"
              >
                {{ plan.title }}
              </router-link>
              <span class="text-xs text-gray-400 font-mono ml-auto shrink-0">
                {{ plan.start }} ~ {{ plan.end }}
              </span>
            </div>
            <div class="flex items-center gap-3 mt-2.5">
              <div class="flex-1 h-1 rounded-full bg-slate-100 overflow-hidden max-w-md">
                <div
                  class="h-full rounded-full"
                  :class="
                    plan.status === 'done'
                      ? 'bg-emerald-500'
                      : plan.status === 'doing'
                        ? 'bg-gradient-to-r from-brand to-accent'
                        : 'bg-slate-300'
                  "
                  :style="{ width: plan.progress + '%' }"
                ></div>
              </div>
              <span class="text-xs text-gray-400 tabular-nums shrink-0">{{ plan.progress }}%</span>
            </div>
          </router-link>
        </li>
      </ul>
    </section>

    <!-- ===== 快捷入口：一行文字链接 ===== -->
    <section class="pt-6 mt-2 border-t border-[#e7edf5] animate-fade-up" style="animation-delay: 0.8s">
      <p class="text-[11px] tracking-[0.28em] text-gray-400 uppercase mb-3">Navigate</p>
      <div class="flex flex-wrap items-center gap-x-1 gap-y-2 text-base">
        <template v-for="(link, i) in quickLinks" :key="link.to">
          <span v-if="i > 0" class="text-gray-300 px-1">/</span>
          <router-link
            :to="link.to"
            class="nav-link-x text-gray-600 py-1"
          >
            {{ link.title }}
          </router-link>
        </template>
        <span class="text-gray-300 px-1">/</span>
        <router-link to="/workspace" class="nav-link-x text-gray-600 py-1">
          AGENT
        </router-link>
      </div>
    </section>

    <!-- ===== 成长横幅（收尾） ===== -->
    <section
      class="mt-8 pt-6 border-t border-[#e7edf5] flex flex-col sm:flex-row items-start sm:items-center gap-5 animate-fade-up"
      style="animation-delay: 0.86s"
    >
      <div class="avatar-ring w-14 h-14 rounded-full overflow-hidden shrink-0">
        <UserAvatar :size="56" :border="false" />
      </div>
      <div class="flex-1 min-w-0">
        <h3 class="font-display font-bold text-lg text-ink">{{ profile.name }} 的成长</h3>
        <p class="text-gray-500 text-sm leading-relaxed mt-1 line-clamp-2">
          {{ profile.intro }}
        </p>
      </div>
      <router-link
        to="/about"
        class="shrink-0 px-5 py-2.5 rounded-full bg-gradient-to-r from-brand to-accent text-white text-sm font-medium shadow-[0_6px_18px_rgba(59,130,246,0.32)] hover:shadow-[0_10px_24px_rgba(59,130,246,0.42)] hover:-translate-y-0.5 active:scale-[0.98] transition-all"
      >
        进入成长页 <i class="fa fa-angle-right ml-1"></i>
      </router-link>
    </section>
  </div>
</template>

<style scoped>
/* ================= 首页精修：墨与青（结构不变，仅交互与颜色） ================= */

/* ———— 巨型标题：品牌渐变短线随悬停生长 ———— */
h1.font-display::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: -4px;
  width: 76px;
  height: 5px;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #06b6d4);
  transition: width 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}
h1.font-display:hover::after {
  width: 148px;
}

/* ———— 文章行：悬停浮现品牌渐变竖线 + 淡青底晕 ———— */
.divide-y article {
  position: relative;
  transition: background 0.35s ease;
}
.divide-y article::before {
  content: '';
  position: absolute;
  left: -16px;
  top: 16px;
  bottom: 16px;
  width: 3px;
  border-radius: 999px;
  background: linear-gradient(180deg, #3b82f6, #06b6d4);
  transform: scaleY(0);
  transform-origin: center;
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1);
}
.divide-y article:hover::before {
  transform: scaleY(1);
}
.divide-y article:hover {
  background: linear-gradient(
    90deg,
    rgba(59, 130, 246, 0.055),
    rgba(6, 182, 214, 0.025) 55%,
    transparent 78%
  );
}
/* 悬停时日期染上品牌色 */
.divide-y article time {
  transition: color 0.3s ease;
}
.divide-y article:hover time {
  color: #2563eb;
}

/* ———— Navigate 链接：品牌渐变下划线自左生长 ———— */
.nav-link-x {
  background-image: linear-gradient(90deg, #3b82f6, #06b6d4);
  background-repeat: no-repeat;
  background-position: 0 100%;
  background-size: 0% 2px;
  transition: background-size 0.35s cubic-bezier(0.22, 1, 0.36, 1), color 0.3s ease;
}
.nav-link-x:hover {
  background-size: 100% 2px;
  color: #2563eb;
}

/* ———— 焦点态：品牌描边（键盘可达性） ———— */
h1.font-display:focus-visible,
.nav-link-x:focus-visible,
.divide-y article a:focus-visible {
  outline: 2px solid rgba(59, 130, 246, 0.65);
  outline-offset: 3px;
  border-radius: 4px;
}

@media (prefers-reduced-motion: reduce) {
  h1.font-display::after,
  .divide-y article,
  .divide-y article::before,
  .divide-y article time,
  .nav-link-x {
    transition: none !important;
  }
  .divide-y article::before {
    transform: scaleY(1);
    opacity: 0;
  }
  .divide-y article:hover::before {
    opacity: 1;
  }
}
</style>
