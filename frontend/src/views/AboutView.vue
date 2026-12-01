<script setup>
import GrowthTimeline from '@/components/GrowthTimeline.vue'

// 成长数据条
const stats = [
  { num: '4', unit: '年', label: '本科积淀', icon: 'fa-graduation-cap' },
  { num: '2', unit: '座', label: '城市历练', icon: 'fa-map-marker' },
  { num: '4', unit: '个', label: '成长阶段', icon: 'fa-flag-checkered' },
  { num: '6', unit: '年', label: '持续前行', icon: 'fa-repeat' },
]

// 成长关键词（按阶段分组）
const keywordGroups = [
  {
    stage: '大学 · 启程',
    color: 'text-brand',
    dot: 'bg-brand',
    bg: 'bg-brand/8',
    border: 'border-brand/20',
    words: ['专业课程', '知识框架', '社团实践', '沟通协作', '主动规划'],
  },
  {
    stage: '上海 · 职场启蒙',
    color: 'text-cyan-600',
    dot: 'bg-cyan-500',
    bg: 'bg-cyan-50',
    border: 'border-cyan-200/70',
    words: ['职业规范', '业务技能', '快节奏', '竞争氛围', '校园到职场'],
  },
  {
    stage: '广州 · 稳定积累',
    color: 'text-violet-600',
    dot: 'bg-violet-500',
    bg: 'bg-violet-50',
    border: 'border-violet-200/70',
    words: ['重新适应', '独立承担', '站稳脚跟', '快速调整', '务实判断'],
  },
  {
    stage: '下一站 · 寻找中',
    color: 'text-blue-600',
    dot: 'bg-blue-500',
    bg: 'bg-blue-50',
    border: 'border-blue-200/70',
    words: ['寻找下一站', '开放机会', '技术沉淀', '长期主义', '持续成长'],
  },
]
</script>

<template>
  <!-- 成长页：3D 成长经历 + 数据条 + 关键词 -->
  <div class="-mt-4 lg:-mt-6 animate-fade-up">
    <GrowthTimeline />

    <!-- ===== 成长数据条 ===== -->
    <section class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mt-8 lg:mt-10">
      <div
        v-for="(s, i) in stats"
        :key="s.label"
        class="panel flex items-center gap-3.5 !rounded-xl animate-fade-up"
        :style="{ animationDelay: `${0.1 + i * 0.1}s` }"
      >
        <span
          class="w-10 h-10 rounded-xl bg-brand/8 border border-brand/15 text-brand flex items-center justify-center text-base shrink-0"
        >
          <i class="fa" :class="s.icon" aria-hidden="true"></i>
        </span>
        <div class="min-w-0">
          <div class="font-display font-bold text-2xl text-ink leading-none">
            {{ s.num }}<span class="text-sm font-medium text-gray-400 ml-0.5">{{ s.unit }}</span>
          </div>
          <div class="text-[12.5px] text-gray-500 mt-1">{{ s.label }}</div>
        </div>
      </div>
    </section>

    <!-- ===== 成长关键词 ===== -->
    <section class="mt-6 lg:mt-8">
      <p class="text-brand tracking-[0.3em] text-[11px] uppercase mb-4">Keywords</p>
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div
          v-for="(g, i) in keywordGroups"
          :key="g.stage"
          class="bg-white rounded-xl border border-slate-200/80 shadow-card p-4 hover:-translate-y-1 hover:shadow-[0_12px_28px_rgba(59,130,246,0.1)] transition-all animate-fade-up"
          :style="{ animationDelay: `${0.25 + i * 0.1}s` }"
        >
          <div class="flex items-center gap-2 mb-3">
            <span class="w-1.5 h-1.5 rounded-full" :class="g.dot"></span>
            <span class="font-display font-bold text-[14.5px]" :class="g.color">{{ g.stage }}</span>
          </div>
          <div class="flex flex-wrap gap-2">
            <span
              v-for="w in g.words"
              :key="w"
              class="px-2.5 py-1 rounded-full text-[12px] font-medium border transition-colors"
              :class="[g.bg, g.border, g.color, 'hover:opacity-75']"
            >
              {{ w }}
            </span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>
