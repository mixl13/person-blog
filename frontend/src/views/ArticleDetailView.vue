<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ArticleEditor from '@/components/ArticleEditor.vue'
import * as articleApi from '@/api/article'
import { ApiError } from '@/api/request'
import { renderRichText } from '@/utils/text'
import { useAuth } from '@/store/auth'

const route = useRoute()
const router = useRouter()
const { isLoggedIn } = useAuth()

const article = ref(null)
const notFound = ref(false)
const loading = ref(true)

// 编辑器
const editorShow = ref(false)

// 预估阅读时长：去标签后字数 / 400 字每分钟
const readMinutes = computed(() => {
  if (!article.value) return 1
  const text = (article.value.content || '').replace(/<[^>]+>/g, '')
  return Math.max(1, Math.round(text.length / 400))
})

// 正文渲染：纯文本自动排版（兼容旧 HTML 数据）
const rendered = computed(() => renderRichText(article.value?.content || ''))

// 阅读进度条
const progress = ref(0)
function onScroll() {
  const el = document.documentElement
  const max = el.scrollHeight - el.clientHeight
  progress.value = max > 0 ? Math.min(100, (el.scrollTop / max) * 100) : 0
}

async function load() {
  loading.value = true
  notFound.value = false
  article.value = null
  try {
    article.value = await articleApi.detail(route.params.id)
  } catch (e) {
    if (e instanceof ApiError && (e.code === 2001 || e.code === 404)) {
      notFound.value = true
    } else {
      notFound.value = true
    }
  } finally {
    loading.value = false
    window.scrollTo(0, 0)
    onScroll()
  }
}

async function onDelete() {
  if (!article.value) return
  if (!confirm(`确定删除《${article.value.title}》吗？`)) return
  try {
    await articleApi.remove(article.value.id)
    router.push('/articles')
  } catch (e) {
    alert(e instanceof ApiError ? e.message : '删除失败')
  }
}

function onSaved() {
  load()
}

watch(() => route.params.id, load)
onMounted(() => {
  load()
  window.addEventListener('scroll', onScroll, { passive: true })
})
</script>

<template>
  <div class="-mt-4 lg:-mt-6 animate-fade-up">
    <!-- 未找到 -->
    <div v-if="!loading && notFound" class="panel text-center py-20">
      <i class="fa fa-file-text-o text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-500 mb-6">文章不存在或已被删除</p>
      <router-link
        to="/articles"
        class="px-5 py-2.5 rounded-full bg-brand text-white text-sm font-medium hover:bg-blue-600 transition-all"
      >
        返回文章列表
      </router-link>
    </div>

    <!-- 加载骨架 -->
    <div v-else-if="loading" class="max-w-4xl mx-auto">
      <div class="animate-pulse space-y-4">
        <div class="h-4 w-40 bg-slate-200 rounded"></div>
        <div class="h-10 w-3/4 bg-slate-200 rounded"></div>
        <div class="h-px bg-slate-100"></div>
        <div class="bg-white rounded-2xl border border-slate-200 p-10 space-y-3">
          <div v-for="i in 8" :key="i" class="h-4 bg-slate-100 rounded" :class="i % 3 === 0 ? 'w-2/3' : 'w-full'"></div>
        </div>
      </div>
    </div>

    <template v-else-if="article">
      <!-- 阅读进度条（吸顶） -->
      <div
        class="fixed top-0 left-0 right-0 h-1 z-50 bg-slate-100/80 backdrop-blur-sm"
        aria-hidden="true"
      >
        <div
          class="h-full bg-gradient-to-r from-brand via-accent to-violet-400 transition-[width] duration-150 ease-out"
          :style="{ width: progress + '%' }"
        ></div>
      </div>

      <!-- 返回 + 管理按钮 -->
      <div class="flex items-center justify-between mb-8">
        <router-link
          to="/articles"
          class="inline-flex items-center gap-2 text-sm text-gray-500 hover:text-brand transition-colors group"
        >
          <i class="fa fa-angle-left transition-transform group-hover:-translate-x-1"></i>
          返回文章列表
        </router-link>

        <div v-if="isLoggedIn" class="flex gap-4">
          <button
            class="text-sm text-gray-500 hover:text-brand transition-colors"
            @click="editorShow = true"
          >
            <i class="fa fa-pencil mr-1.5"></i>编辑
          </button>
          <button
            class="text-sm text-gray-500 hover:text-red-500 transition-colors"
            @click="onDelete"
          >
            <i class="fa fa-trash-o mr-1.5"></i>删除
          </button>
        </div>
      </div>

      <!-- 标题区 -->
      <header class="max-w-4xl mx-auto mb-10">
        <div class="flex flex-wrap items-center gap-3 mb-4">
          <span
            class="px-3 py-1 rounded-full text-xs font-medium bg-brand/10 text-brand border border-brand/20"
          >
            {{ article.category }}
          </span>
          <span class="text-sm text-gray-400">
            <i class="fa fa-calendar-o mr-1.5"></i>{{ article.date }}
          </span>
          <span class="text-sm text-gray-400">
            <i class="fa fa-clock-o mr-1.5"></i>约 {{ readMinutes }} 分钟
          </span>
          <span v-if="article.viewCount != null" class="text-sm text-gray-400">
            <i class="fa fa-eye mr-1.5"></i>{{ article.viewCount }}
          </span>
        </div>

        <h1 class="text-3xl sm:text-4xl lg:text-[44px] font-display font-bold text-ink leading-tight">
          {{ article.title }}
        </h1>

        <div class="flex flex-wrap gap-2 mt-5">
          <span
            v-for="t in article.tags"
            :key="t"
            class="px-3 py-1 rounded-full text-xs bg-slate-100 text-gray-600 border border-slate-200"
          >
            # {{ t }}
          </span>
        </div>

        <div class="mt-7 h-px bg-gradient-to-r from-brand/50 via-accent/30 to-transparent"></div>
      </header>

      <!-- 正文 -->
      <article
        class="max-w-4xl mx-auto bg-white card px-8 sm:px-12 py-8 sm:py-10"
      >
        <!-- eslint-disable-next-line vue/no-v-html —— renderRichText 已做转义/消毒（旧 HTML 数据为库内可信内容） -->
        <div class="article-prose" v-html="rendered"></div>
      </article>

      <!-- 上一篇 / 下一篇 -->
      <nav class="max-w-4xl mx-auto mt-10 grid grid-cols-1 sm:grid-cols-2 gap-5">
        <router-link
          v-if="article.prev"
          :to="`/articles/${article.prev.id}`"
          class="group bg-white card p-5 hover:-translate-y-1 hover:border-brand/30 hover:shadow-cardLift transition-all"
        >
          <div class="text-xs text-gray-400 mb-2">
            <i class="fa fa-angle-left mr-1"></i>上一篇
          </div>
          <div class="font-display font-bold text-ink leading-snug group-hover:text-brand transition-colors">
            {{ article.prev.title }}
          </div>
        </router-link>
        <div v-else class="hidden sm:block"></div>

        <router-link
          v-if="article.next"
          :to="`/articles/${article.next.id}`"
          class="group bg-white card p-5 text-right hover:-translate-y-1 hover:border-brand/30 hover:shadow-cardLift transition-all"
        >
          <div class="text-xs text-gray-400 mb-2">
            下一篇<i class="fa fa-angle-right ml-1"></i>
          </div>
          <div class="font-display font-bold text-ink leading-snug group-hover:text-brand transition-colors">
            {{ article.next.title }}
          </div>
        </router-link>
      </nav>

      <!-- 编辑器 -->
      <ArticleEditor v-model:show="editorShow" :article="article" @saved="onSaved" />
    </template>
  </div>
</template>
