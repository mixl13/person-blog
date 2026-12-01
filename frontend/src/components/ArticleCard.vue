<script setup>
defineProps({
  article: {
    type: Object,
    required: true,
  },
  variant: {
    type: String,
    default: 'grid', // grid | list
  },
  /** 列表序号（如 '02'） */
  no: {
    type: String,
    default: '',
  },
  /** 已登录时显示编辑/删除 */
  editable: {
    type: Boolean,
    default: false,
  },
})
defineEmits(['edit', 'delete'])

/** 分类徽标配色 */
function catStyle(cat) {
  const map = {
    技术: 'bg-brand/10 text-brand border-brand/20',
    随笔: 'bg-orange-50 text-orange-600 border-orange-200/80',
  }
  return map[cat] || 'bg-slate-100 text-slate-600 border-slate-200'
}
</script>

<template>
  <router-link
    :to="`/articles/${article.id}`"
    class="group block"
    :class="variant === 'list' ? 'article-row' : 'article-card'"
  >
    <!-- 顶部品牌渐变条 -->
    <div
      class="absolute inset-x-0 top-0 h-1 bg-gradient-to-r from-brand via-accent to-violet-400 origin-left scale-x-0 group-hover:scale-x-100 transition-transform duration-300"
    ></div>

    <!-- 网格卡片（首页） -->
    <div v-if="variant === 'grid'">
      <h3 class="font-display font-bold text-lg text-ink leading-snug group-hover:text-brand transition-colors">
        {{ article.title }}
      </h3>
      <p class="text-gray-500 mt-2 text-sm">
        {{ article.category }} · {{ article.date }}
      </p>
      <p class="text-gray-600 mt-3 text-sm leading-relaxed">
        {{ article.summary }}
      </p>
    </div>

    <!-- 编辑列表（文章页）：序号 + 分类 + 标题 + 摘要 -->
    <div v-else class="relative flex gap-4 sm:gap-6 items-start px-4 sm:px-5 py-5">
      <!-- 序号 + 日期列 -->
      <div class="hidden sm:flex flex-col items-center w-14 shrink-0 pt-1 select-none">
        <span
          class="font-display font-bold text-[26px] leading-none text-slate-200 group-hover:text-brand/70 transition-colors"
        >
          {{ no }}
        </span>
        <span class="text-[11px] text-gray-400 mt-2 font-display tracking-wide">
          {{ article.date.slice(5) }}
        </span>
      </div>
      <!-- 竖向分隔线（hover 变品牌渐变） -->
      <div
        class="hidden sm:block w-px self-stretch bg-slate-100 group-hover:bg-gradient-to-b group-hover:from-brand/70 group-hover:to-accent/50 transition-colors"
      ></div>

      <!-- 正文 -->
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2 mb-1.5">
          <span
            class="px-2 py-0.5 rounded-full border text-[11px] font-semibold"
            :class="catStyle(article.category)"
          >
            {{ article.category }}
          </span>
          <span class="sm:hidden text-[11.5px] text-gray-400">{{ article.date }}</span>
          <span v-if="article.viewCount != null" class="text-[11.5px] text-gray-400">
            <i class="fa fa-eye mr-1"></i>{{ article.viewCount }}
          </span>
        </div>

        <h3
          class="font-display font-bold text-lg sm:text-xl text-ink leading-snug group-hover:text-brand transition-colors"
        >
          {{ article.title }}
        </h3>
        <p class="text-gray-600 mt-1.5 text-sm leading-relaxed line-2">
          {{ article.summary }}
        </p>

        <div class="flex flex-wrap items-center gap-1.5 mt-3">
          <span
            v-for="t in article.tags || []"
            :key="t"
            class="px-2 py-0.5 rounded-md bg-slate-50 border border-slate-100 text-[11px] text-gray-500"
          >
            {{ t }}
          </span>

          <!-- 管理按钮（已登录） -->
          <div v-if="editable" class="flex gap-3 ml-auto">
            <button
              class="text-xs text-gray-400 hover:text-brand transition-colors"
              @click.prevent="$emit('edit', article)"
            >
              <i class="fa fa-pencil mr-1"></i>编辑
            </button>
            <button
              class="text-xs text-gray-400 hover:text-red-500 transition-colors"
              @click.prevent="$emit('delete', article)"
            >
              <i class="fa fa-trash-o mr-1"></i>删除
            </button>
          </div>
        </div>
      </div>

      <i
        class="fa fa-angle-right text-gray-300 mt-3 text-xl transition-all duration-300 group-hover:text-blue-600 group-hover:translate-x-1.5 shrink-0"
      ></i>
    </div>
  </router-link>
</template>

<style scoped>
/* 编辑列表行：扁平、hover 浅底 */
.article-row {
  position: relative;
  overflow: hidden;
  border-radius: 16px;
  border: 1px solid transparent;
  transition:
    background-color 0.25s ease,
    border-color 0.25s ease,
    box-shadow 0.25s ease;
}
.article-row:hover {
  background-color: rgba(248, 250, 252, 0.85);
  border-color: rgba(226, 232, 240, 0.9);
  box-shadow: 0 12px 28px -20px rgba(15, 23, 42, 0.3);
}

/* 摘要两行截断 */
.line-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
