<script setup>
import { ref, watch, onMounted } from 'vue'
import ArticleCard from '@/components/ArticleCard.vue'
import ArticleEditor from '@/components/ArticleEditor.vue'
import * as articleApi from '@/api/article'
import { ApiError } from '@/api/request'
import { useAuth } from '@/store/auth'
import PageHeader from '@/components/PageHeader.vue'

const { isLoggedIn } = useAuth()

const articles = ref([])
const loading = ref(true)
const errorMsg = ref('')

const keyword = ref('')
let searchTimer = null

// 编辑器
const editorShow = ref(false)
const editing = ref(null) // null=新建

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await articleApi.list({
      page: 1,
      size: 50,
      keyword: keyword.value.trim() || undefined,
    })
    articles.value = res.records
  } catch (e) {
    errorMsg.value = e instanceof ApiError ? e.message : '加载失败'
    articles.value = []
  } finally {
    loading.value = false
  }
}

// 搜索防抖
watch(keyword, () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 300)
})

function openCreate() {
  editing.value = null
  editorShow.value = true
}

function openEdit(article) {
  editing.value = article
  editorShow.value = true
}

async function onDelete(article) {
  if (!confirm(`确定删除《${article.title}》吗？`)) return
  try {
    await articleApi.remove(article.id)
    articles.value = articles.value.filter((a) => a.id !== article.id)
  } catch (e) {
    alert(e instanceof ApiError ? e.message : '删除失败')
  }
}

function onSaved() {
  load()
}

onMounted(load)
</script>

<template>
  <div class="-mt-4 lg:-mt-6">
    <!-- ===== 页头 ===== -->
    <PageHeader
      eyebrow="Articles"
      title="全部文章"
      header-class="mb-7 animate-fade-up"
    >
      <template #right>
        <div class="flex items-center gap-3">
          <!-- 搜索框 -->
          <div class="relative w-full sm:w-64">
            <i class="fa fa-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400 text-sm"></i>
            <input
              v-model="keyword"
              type="text"
              placeholder="搜索标题或摘要…"
              class="w-full pl-10 pr-4 py-2.5 rounded-full bg-white border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.12)] transition-all shadow-sm"
            />
          </div>

          <!-- 写文章（已登录） -->
          <button
            v-if="isLoggedIn"
            class="shrink-0 px-5 py-2.5 rounded-full bg-brand text-white text-sm font-medium shadow-[0_6px_20px_rgba(59,130,246,0.3)] hover:bg-blue-600 hover:-translate-y-0.5 active:scale-[0.98] transition-all"
            @click="openCreate"
          >
            <i class="fa fa-pencil mr-1.5"></i>写文章
          </button>
        </div>
      </template>
    </PageHeader>

    <!-- 加载中 -->
    <div v-if="loading" class="space-y-4">
      <div v-for="i in 4" :key="i" class="h-28 rounded-2xl bg-slate-100 animate-pulse"></div>
    </div>

    <!-- 错误 -->
    <div v-else-if="errorMsg" class="panel text-center py-14">
      <i class="fa fa-exclamation-circle text-3xl text-red-300 mb-3"></i>
      <p class="text-gray-500 mb-4">{{ errorMsg }}</p>
      <button class="px-4 py-2 rounded-lg bg-brand text-white text-sm" @click="load">重试</button>
    </div>

    <!-- 文章列表（首篇与其余样式一致） -->
    <div v-else-if="articles.length" class="space-y-1.5">
      <ArticleCard
        v-for="(item, index) in articles"
        :key="item.id"
        :article="item"
        variant="list"
        :no="String(index + 1).padStart(2, '0')"
        :editable="isLoggedIn"
        class="animate-fade-up"
        :style="{ animationDelay: `${0.12 + index * 0.06}s` }"
        @edit="openEdit"
        @delete="onDelete"
      />
    </div>

    <!-- 空状态 -->
    <div v-else class="panel text-center py-16 animate-fade-up">
      <i class="fa fa-file-text-o text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-500">
        {{ keyword ? `没有找到与「${keyword}」相关的文章` : '暂无文章' }}
      </p>
    </div>

    <!-- 编辑器 -->
    <ArticleEditor v-model:show="editorShow" :article="editing" @saved="onSaved" />
  </div>
</template>
