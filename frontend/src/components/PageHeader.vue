<script setup>
/**
 * 站点标准页头：眉题 + 大标题 + 品牌渐变线 + 可选副文案/右侧内容
 */
defineProps({
  /** 眉题（英文小标） */
  eyebrow: { type: String, required: true },
  /** 大标题 */
  title: { type: String, required: true },
  /** 副文案（可选） */
  desc: { type: String, default: '' },
  /** 外层 class 透传（间距/入场动画微调） */
  headerClass: { type: String, default: 'mb-7' },
})
</script>

<template>
  <header
    class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-3 sm:gap-4"
    :class="headerClass"
  >
    <div>
      <p class="text-brand tracking-[0.3em] text-[11px] uppercase mb-1.5">{{ eyebrow }}</p>
      <h1 class="text-xl sm:text-2xl font-display font-bold text-ink">{{ title }}</h1>
      <div class="mt-2 h-1 w-14 rounded-full bg-gradient-to-r from-brand via-accent to-violet-400"></div>
      <p v-if="desc" class="text-sm text-gray-500 mt-3 max-w-2xl">{{ desc }}</p>
    </div>
    <div v-if="$slots.right" class="shrink-0">
      <slot name="right" />
    </div>
  </header>
</template>
