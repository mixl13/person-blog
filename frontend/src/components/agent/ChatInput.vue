<script setup>
import { ref, reactive, nextTick } from 'vue'
import { uploadFile } from '@/api/agent'

const props = defineProps({
  disabled: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  placeholder: { type: String, default: '问点什么，或者让我帮你起个稿子…' },
  /** 体验模式：隐藏附件上传（游客无上传权限） */
  noUpload: { type: Boolean, default: false },
})
const emit = defineEmits(['send'])

const text = ref('')
const textareaRef = ref(null)
const fileInputRef = ref(null)
/** 附件：{ name, url, status: uploading | done | error } */
const files = ref([])

// 支持的格式：Word、PDF、图片、txt、md
const ACCEPT = '.doc,.docx,.pdf,.jpg,.jpeg,.png,.gif,.webp,.txt,.md'

function autoResize() {
  const el = textareaRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 176) + 'px'
}

function openFilePicker() {
  fileInputRef.value?.click()
}

/** 选中即自动上传到 OSS */
function onFileChange(e) {
  const picked = Array.from(e.target.files || [])
  for (const f of picked) {
    if (files.value.some((x) => x.name === f.name && x.size === f.size)) continue
    const item = reactive({ name: f.name, url: '', status: 'uploading' })
    files.value.push(item)
    uploadFile(f)
      .then((data) => {
        item.url = data.url
        item.status = 'done'
      })
      .catch((err) => {
        item.status = 'error'
        item.errMsg = err.message || '上传失败'
      })
  }
  e.target.value = ''
}

function removeFile(index) {
  files.value.splice(index, 1)
}

function fileIcon(name) {
  const ext = (name.split('.').pop() || '').toLowerCase()
  if (ext === 'pdf') return 'fa-file-pdf-o text-red-500'
  if (ext === 'doc' || ext === 'docx') return 'fa-file-word-o text-blue-500'
  if (['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(ext)) return 'fa-file-image-o text-emerald-500'
  if (ext === 'txt' || ext === 'md') return 'fa-file-text-o text-slate-500'
  return 'fa-file-o text-gray-400'
}

/** 等待所有附件上传完成（最多 30s） */
function waitUploads() {
  return new Promise((resolve) => {
    const t0 = Date.now()
    const timer = setInterval(() => {
      if (!files.value.some((f) => f.status === 'uploading') || Date.now() - t0 > 30000) {
        clearInterval(timer)
        resolve()
      }
    }, 150)
  })
}

async function send() {
  const value = text.value.trim()
  if ((!value && !files.value.length) || props.disabled || props.loading) return
  if (files.value.some((f) => f.status === 'uploading')) {
    await waitUploads()
  }
  emit('send', {
    text: value,
    files: files.value.map((f) => ({ name: f.name, url: f.url || '' })),
  })
  text.value = ''
  files.value = []
  nextTick(autoResize)
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}
</script>

<template>
  <div
    class="bg-white card p-2 focus-within:border-brand/40 focus-within:shadow-[0_0_0_3px_rgba(59,130,246,0.12),0_12px_28px_-18px_rgba(59,130,246,0.45)] transition-all"
  >
    <!-- 已选文件 -->
    <div v-if="files.length" class="flex flex-wrap gap-2 px-2 pt-1 pb-2">
      <span
        v-for="(f, i) in files"
        :key="`${f.name}-${i}`"
        class="group inline-flex items-center gap-1.5 pl-2.5 pr-1.5 py-1.5 rounded-lg border text-sm max-w-[240px] transition-colors"
        :class="
          f.status === 'error'
            ? 'bg-red-50 border-red-200 text-red-600'
            : f.status === 'done'
              ? 'bg-emerald-50/70 border-emerald-200 text-gray-600'
              : 'bg-slate-50 border-slate-200 text-gray-600'
        "
        :title="f.status === 'error' ? f.errMsg : f.name"
      >
        <i :class="`fa ${fileIcon(f.name)} text-sm shrink-0`"></i>
        <span class="truncate">{{ f.name }}</span>

        <!-- 上传状态 -->
        <i
          v-if="f.status === 'uploading'"
          class="fa fa-circle-o-notch fa-spin text-brand text-xs shrink-0"
          title="上传中…"
        ></i>
        <i
          v-else-if="f.status === 'done'"
          class="fa fa-check-circle text-emerald-500 text-xs shrink-0"
          title="已上传"
        ></i>
        <i
          v-else
          class="fa fa-exclamation-circle text-red-400 text-xs shrink-0"
        ></i>

        <button
          class="w-5 h-5 rounded flex items-center justify-center text-gray-400 hover:text-red-500 hover:bg-red-50 transition-colors shrink-0"
          aria-label="移除附件"
          @click="removeFile(i)"
        >
          <i class="fa fa-times text-xs"></i>
        </button>
      </span>
    </div>

    <div class="flex items-end gap-2">
      <!-- 上传附件（体验模式隐藏） -->
      <button
        v-if="!noUpload"
        class="shrink-0 w-11 h-11 rounded-xl flex items-center justify-center text-gray-500 hover:text-brand hover:bg-brand/10 hover:-rotate-12 transition-all"
        :disabled="disabled"
        title="上传附件（Word / PDF / 图片 / TXT / Markdown）"
        @click="openFilePicker"
      >
        <i class="fa fa-paperclip text-lg"></i>
      </button>
      <input
        v-if="!noUpload"
        ref="fileInputRef"
        type="file"
        class="hidden"
        multiple
        :accept="ACCEPT"
        @change="onFileChange"
      />

      <!-- 输入框 -->
      <textarea
        ref="textareaRef"
        v-model="text"
        rows="1"
        :placeholder="placeholder"
        :disabled="disabled"
        class="flex-1 resize-none bg-transparent text-[15px] text-ink placeholder-gray-400 outline-none py-3 max-h-44 leading-relaxed disabled:opacity-60"
        @input="autoResize"
        @keydown="onKeydown"
      ></textarea>

      <!-- 发送 -->
      <button
        class="shrink-0 w-11 h-11 rounded-xl flex items-center justify-center transition-all"
        :class="
          loading || (!text.trim() && !files.length)
            ? 'bg-slate-100 text-gray-400 cursor-not-allowed'
            : 'bg-gradient-to-br from-brand via-brand to-accent text-white shadow-[0_6px_16px_-6px_rgba(59,130,246,0.55)] hover:-translate-y-0.5 hover:shadow-[0_10px_22px_-8px_rgba(59,130,246,0.6)] active:scale-95'
        "
        :disabled="loading || (!text.trim() && !files.length)"
        @click="send"
      >
        <i v-if="loading" class="fa fa-circle-o-notch fa-spin"></i>
        <i v-else class="fa fa-paper-plane"></i>
      </button>
    </div>
  </div>
</template>
