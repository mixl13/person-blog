<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import * as ragApi from '@/api/rag'
import PageHeader from '@/components/PageHeader.vue'

// —— 权限状态：ok / unauthorized(401) / forbidden(403) ——
const access = ref('loading')
const files = ref([])
const loadingList = ref(false)

// —— 上传队列：{ id, name, status: uploading|done|error, errMsg } ——
const queue = ref([])
const dragging = ref(false)
let uploadSeq = 0

const ACCEPT = '.doc,.docx,.pdf,.txt,.md'

const hasFiles = computed(() => files.value.length > 0)

function fmtSize(bytes) {
  if (bytes == null) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

const EXT_COLORS = {
  pdf: 'bg-red-50 text-red-600 border-red-200',
  md: 'bg-slate-100 text-slate-600 border-slate-200',
  txt: 'bg-emerald-50 text-emerald-600 border-emerald-200',
  doc: 'bg-blue-50 text-blue-600 border-blue-200',
  docx: 'bg-blue-50 text-blue-600 border-blue-200',
}
function extClass(ext) {
  return EXT_COLORS[ext] || 'bg-slate-100 text-slate-500 border-slate-200'
}

/** 拉取文件列表 */
async function loadFiles() {
  loadingList.value = true
  try {
    files.value = await ragApi.listFiles()
    access.value = 'ok'
  } catch (e) {
    if (e.code === 401) access.value = 'unauthorized'
    else if (e.code === 403) access.value = 'forbidden'
    else access.value = 'error'
  } finally {
    loadingList.value = false
  }
}

/** 上传单个文件 */
async function uploadOne(file) {
  const item = reactive({
    id: ++uploadSeq,
    name: file.name,
    size: file.size,
    status: 'uploading',
    errMsg: '',
  })
  queue.value.unshift(item)
  try {
    await ragApi.uploadFile(file)
    item.status = 'done'
    await loadFiles()
  } catch (e) {
    item.status = 'error'
    item.errMsg = e.message || '上传失败'
  }
}

function uploadFiles(fileList) {
  const arr = Array.from(fileList || [])
  arr.forEach((f) => uploadOne(f))
}

function onPick(e) {
  uploadFiles(e.target.files)
  e.target.value = ''
}

// —— 拖拽 ——
function onDrop(e) {
  dragging.value = false
  uploadFiles(e.dataTransfer?.files)
}

/** 上传成功的提示自动淡出 */
function clearDone() {
  queue.value = queue.value.filter((f) => f.status !== 'done')
}

/** 重命名（保留后缀） */
async function rename(f) {
  const name = prompt('重命名文件（后缀不可修改）', f.name)
  if (name == null) return
  const trimmed = name.trim()
  if (!trimmed || trimmed === f.name) return
  try {
    const updated = await ragApi.renameFile(f.id, trimmed)
    const idx = files.value.findIndex((x) => x.id === f.id)
    if (idx !== -1) files.value[idx] = updated
  } catch (e) {
    alert(e.message || '重命名失败')
    if (e.code === 401) access.value = 'unauthorized'
    else if (e.code === 403) access.value = 'forbidden'
  }
}

/** 删除（OSS + 记录一并删除，不可恢复） */
async function remove(f) {
  if (!confirm(`确定删除「${f.name}」？\n将同时从 OSS 移除，不可恢复。`)) return
  try {
    await ragApi.deleteFile(f.id)
    files.value = files.value.filter((x) => x.id !== f.id)
  } catch (e) {
    alert(e.message || '删除失败')
    if (e.code === 401) access.value = 'unauthorized'
    else if (e.code === 403) access.value = 'forbidden'
  }
}

// —— 替换内容（OSS 同 key 覆盖） ——
const replaceInput = ref(null)
let replaceTarget = null

function pickReplace(f) {
  replaceTarget = f
  replaceInput.value?.click()
}

async function onReplacePicked(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file || !replaceTarget) return
  const target = replaceTarget
  replaceTarget = null
  try {
    const updated = await ragApi.replaceFile(target.id, file)
    const idx = files.value.findIndex((x) => x.id === target.id)
    if (idx !== -1) files.value[idx] = updated
  } catch (err) {
    alert(err.message || '替换失败')
    if (err.code === 401) access.value = 'unauthorized'
    else if (err.code === 403) access.value = 'forbidden'
  }
}

// —— OSS 对象存储列表（直接列举 bucket，与数据库记录对账） ——
const ossOpen = ref(false)
const ossLoading = ref(false)
const ossFiles = ref([])

async function loadOss() {
  ossLoading.value = true
  try {
    ossFiles.value = await ragApi.listOssFiles()
  } catch (e) {
    alert(e.message || 'OSS 列表加载失败')
    if (e.code === 401) access.value = 'unauthorized'
    else if (e.code === 403) access.value = 'forbidden'
    else ossOpen.value = false
  } finally {
    ossLoading.value = false
  }
}

function toggleOss() {
  ossOpen.value = !ossOpen.value
  if (ossOpen.value && !ossFiles.value.length) loadOss()
}

onMounted(loadFiles)
</script>

<template>
  <div class="-mt-4 lg:-mt-6 animate-fade-up">
    <!-- 页头 -->
    <PageHeader
      eyebrow="RAG · Knowledge Base"
      title="知识库"
      desc="集中存放技术文档与笔记资料的地方，AI 助手会在对话与写作时查阅这里的内容，让回答更有依据。"
      header-class="mb-8"
    />

    <!-- 未登录 -->
    <div
      v-if="access === 'unauthorized'"
      class="bg-white card text-center py-16"
    >
      <i class="fa fa-lock text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-600 font-medium">请先登录</p>
      <p class="text-sm text-gray-400 mt-1">知识库需要登录后管理</p>
      <router-link
        to="/login"
        class="inline-block mt-5 px-6 py-2.5 rounded-full bg-brand text-white text-sm font-medium shadow-[0_6px_20px_rgba(59,130,246,0.3)] hover:bg-blue-600 hover:-translate-y-0.5 transition-all"
      >
        去登录
      </router-link>
    </div>

    <!-- 非博主 -->
    <div
      v-else-if="access === 'forbidden'"
      class="bg-white card text-center py-16"
    >
      <i class="fa fa-shield text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-600 font-medium">仅博主 Mixl 可管理知识库</p>
      <p class="text-sm text-gray-400 mt-1">知识库语料由博主维护，感谢理解</p>
    </div>

    <!-- 主体 -->
    <template v-else>
      <!-- 上传区 -->
      <section
        class="bg-white card p-6 mb-6"
        @dragover.prevent="dragging = true"
        @dragleave.prevent="dragging = false"
        @drop.prevent="onDrop"
      >
        <div class="flex items-center gap-2 mb-4">
          <h2 class="font-display font-semibold text-lg text-ink">上传文档</h2>
          <span class="text-xs text-gray-400">支持 PDF / MD / TXT / DOCX，可多选、可拖拽</span>
        </div>

        <label
          class="block rounded-xl border-2 border-dashed transition-all cursor-pointer text-center py-10 px-4"
          :class="
            dragging
              ? 'border-brand bg-brand/5 shadow-[0_0_0_4px_rgba(59,130,246,0.08)]'
              : 'border-slate-200 hover:border-brand/50 hover:bg-slate-50/60'
          "
        >
          <input type="file" class="hidden" multiple :accept="ACCEPT" @change="onPick" />
          <!-- 替换内容用的隐藏 input -->
          <input ref="replaceInput" type="file" class="hidden" :accept="ACCEPT" @change="onReplacePicked" />
          <div
            class="w-12 h-12 rounded-xl mx-auto flex items-center justify-center mb-3 transition-transform"
            :class="dragging ? 'bg-brand/10 scale-110' : 'bg-slate-50'"
          >
            <i class="fa fa-cloud-upload text-xl" :class="dragging ? 'text-brand' : 'text-gray-400'"></i>
          </div>
          <p class="text-sm font-medium" :class="dragging ? 'text-brand' : 'text-gray-600'">
            {{ dragging ? '松开即可上传' : '点击选择文件，或拖拽到此处' }}
          </p>
          <p class="text-xs text-gray-400 mt-1.5">单文件不超过 10MB</p>
        </label>

        <!-- 上传队列 -->
        <div v-if="queue.length" class="mt-4 space-y-2">
          <div
            v-for="f in queue"
            :key="f.id"
            class="flex items-center gap-3 px-4 py-2.5 rounded-lg border text-sm animate-fade-up"
            :class="
              f.status === 'error'
                ? 'bg-red-50 border-red-200'
                : f.status === 'done'
                  ? 'bg-emerald-50/70 border-emerald-200'
                  : 'bg-slate-50 border-slate-200'
            "
          >
            <i
              class="fa shrink-0"
              :class="
                f.status === 'uploading'
                  ? 'fa-circle-o-notch fa-spin text-brand'
                  : f.status === 'done'
                    ? 'fa-check-circle text-emerald-500'
                    : 'fa-exclamation-circle text-red-400'
              "
            ></i>
            <span class="flex-1 truncate text-gray-700">{{ f.name }}</span>
            <span class="text-xs text-gray-400 shrink-0">{{ fmtSize(f.size) }}</span>
            <span v-if="f.status === 'error'" class="text-xs text-red-500 shrink-0">{{ f.errMsg }}</span>
            <button
              v-if="f.status === 'done'"
              class="text-gray-400 hover:text-gray-600 shrink-0"
              title="移除提示"
              @click="clearDone"
            >
              <i class="fa fa-times"></i>
            </button>
          </div>
        </div>
      </section>

      <!-- 文件列表 -->
      <section
        class="bg-white card overflow-hidden"
      >
        <div class="flex items-center justify-between px-6 py-4 border-b border-slate-100">
          <h2 class="font-display font-semibold text-lg text-ink flex items-center gap-2">
            <i class="fa fa-folder-open-o text-brand"></i>
            已上传文件
          </h2>
          <span class="text-xs px-2.5 py-0.5 rounded-full bg-brand/10 text-brand border border-brand/20">
            {{ files.length }} 个
          </span>
        </div>

        <!-- 加载中 -->
        <div v-if="loadingList" class="px-6 py-10 text-center text-sm text-gray-400">
          <i class="fa fa-circle-o-notch fa-spin mr-1.5"></i>加载中…
        </div>

        <!-- 空状态 -->
        <div v-else-if="!hasFiles" class="px-6 py-12 text-center">
          <i class="fa fa-file-text-o text-3xl text-gray-200 mb-3 block"></i>
          <p class="text-sm text-gray-400">还没有文件，上传第一个文档开始搭建知识库</p>
        </div>

        <!-- 列表 -->
        <ul v-else class="divide-y divide-slate-100">
          <li
            v-for="(f, i) in files"
            :key="f.id"
            class="flex items-center gap-4 px-6 py-3.5 hover:bg-slate-50/70 transition-colors animate-fade-up"
            :style="{ animationDelay: `${Math.min(i, 8) * 0.04}s` }"
          >
            <span
              class="px-2 py-0.5 rounded text-[10px] font-bold uppercase border shrink-0"
              :class="extClass(f.ext)"
            >
              {{ f.ext || 'file' }}
            </span>
            <span class="flex-1 min-w-0 truncate text-sm font-medium text-gray-700" :title="f.name">
              {{ f.name }}
            </span>
            <span class="text-xs text-gray-400 shrink-0 w-20 text-right tabular-nums">
              {{ fmtSize(f.size) }}
            </span>
            <span class="text-xs text-gray-400 shrink-0 w-28 text-right tabular-nums hidden sm:block">
              {{ f.time }}
            </span>
            <!-- 操作组 -->
            <span class="flex items-center gap-0.5 shrink-0">
              <a
                :href="f.url"
                target="_blank"
                rel="noopener"
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-brand hover:bg-brand/10 transition-all"
                title="打开文件"
              >
                <i class="fa fa-external-link text-xs"></i>
              </a>
              <button
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-brand hover:bg-brand/10 transition-all"
                title="替换内容（OSS 覆盖，后缀不可变）"
                @click="pickReplace(f)"
              >
                <i class="fa fa-exchange text-xs"></i>
              </button>
              <button
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-brand hover:bg-brand/10 transition-all"
                title="重命名"
                @click="rename(f)"
              >
                <i class="fa fa-pencil text-xs"></i>
              </button>
              <button
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-red-500 hover:bg-red-50 transition-all"
                title="删除"
                @click="remove(f)"
              >
                <i class="fa fa-trash-o text-xs"></i>
              </button>
            </span>
          </li>
        </ul>
      </section>

      <!-- OSS 对象存储（直接列举 bucket，与上方数据库记录对账） -->
      <section class="mt-6 bg-white card overflow-hidden">
        <button
          class="w-full flex items-center justify-between px-6 py-4 hover:bg-slate-50/70 transition-colors"
          @click="toggleOss"
        >
          <span class="font-display font-semibold text-lg text-ink flex items-center gap-2">
            <i class="fa fa-database text-violet-500"></i>
            OSS 对象存储
            <span class="text-xs font-normal text-gray-400 font-sans">bucket 内原始对象，与上方记录对账</span>
          </span>
          <i
            class="fa transition-transform text-gray-400"
            :class="ossOpen ? 'fa-angle-up' : 'fa-angle-down'"
          ></i>
        </button>

        <div v-if="ossOpen" class="border-t border-slate-100">
          <div v-if="ossLoading" class="px-6 py-8 text-center text-sm text-gray-400">
            <i class="fa fa-circle-o-notch fa-spin mr-1.5"></i>正在读取 OSS…
          </div>
          <div v-else-if="!ossFiles.length" class="px-6 py-8 text-center text-sm text-gray-400">
            OSS 中暂无对象
          </div>
          <ul v-else class="divide-y divide-slate-100 max-h-80 overflow-y-auto">
            <li
              v-for="o in ossFiles"
              :key="o.key"
              class="flex items-center gap-4 px-6 py-3 text-sm"
            >
              <i class="fa fa-file-o text-gray-300 shrink-0"></i>
              <span class="flex-1 min-w-0 truncate font-mono text-xs text-gray-600" :title="o.key">
                {{ o.key }}
              </span>
              <span class="text-xs text-gray-400 shrink-0 w-20 text-right tabular-nums">{{ fmtSize(o.size) }}</span>
              <span class="text-xs text-gray-400 shrink-0 w-28 text-right tabular-nums hidden sm:block">{{ o.time }}</span>
            </li>
          </ul>
        </div>
      </section>
    </template>
  </div>
</template>
