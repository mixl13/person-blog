<script setup>
import { ref, watch, computed } from 'vue'
import { http } from '@/api/request'
import * as articleApi from '@/api/article'
import { ApiError } from '@/api/request'

const props = defineProps({
  show: { type: Boolean, default: false },
  /** 编辑时传入文章对象；不传为新建 */
  article: { type: Object, default: null },
})
const emit = defineEmits(['update:show', 'saved'])

const isEdit = computed(() => !!props.article?.id)

const form = ref(defaultForm())
const categories = ref([])
const errorMsg = ref('')
const loading = ref(false)

function defaultForm() {
  return {
    title: '',
    summary: '',
    category: '技术',
    tags: '',
    content: '',
    status: 1,
  }
}

// 打开时初始化表单
watch(
  () => props.show,
  async (show) => {
    if (!show) return
    errorMsg.value = ''
    if (props.article?.id) {
      // 编辑：回填（列表数据只有摘要，正文需拉详情）
      try {
        const d = await articleApi.detail(props.article.id)
        form.value = {
          title: d.title || '',
          summary: d.summary || '',
          category: d.category || '技术',
          tags: (d.tags || []).join(', '),
          content: d.content || '',
          status: 1,
        }
      } catch {
        form.value = {
          ...defaultForm(),
          title: props.article.title || '',
          summary: props.article.summary || '',
          category: props.article.category || '技术',
          tags: (props.article.tags || []).join(', '),
        }
      }
    } else {
      form.value = defaultForm()
    }
    // 分类下拉数据
    if (!categories.value.length) {
      try {
        categories.value = await http.get('/categories')
      } catch {
        categories.value = [{ name: '技术' }, { name: '随笔' }]
      }
    }
  },
)

async function submit() {
  errorMsg.value = ''
  const f = form.value
  if (!f.title.trim()) {
    errorMsg.value = '请输入标题'
    return
  }
  if (!f.content.trim()) {
    errorMsg.value = '请输入正文'
    return
  }

  const payload = {
    title: f.title.trim(),
    summary: f.summary.trim(),
    category: f.category,
    tags: f.tags
      .split(/[,，]/)
      .map((t) => t.trim())
      .filter(Boolean),
    content: f.content,
    status: Number(f.status),
  }

  loading.value = true
  try {
    if (isEdit.value) {
      await articleApi.update(props.article.id, payload)
    } else {
      await articleApi.save(payload)
    }
    emit('saved')
    emit('update:show', false)
  } catch (e) {
    errorMsg.value = e instanceof ApiError ? e.message : '保存失败'
  } finally {
    loading.value = false
  }
}

function close() {
  if (!loading.value) emit('update:show', false)
}
</script>

<template>
  <teleport to="body">
    <transition
      enter-active-class="transition-all duration-250 ease-out"
      leave-active-class="transition-all duration-200 ease-in"
      enter-from-class="opacity-0"
      enter-to-class="opacity-100"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0"
    >
      <div
        v-if="show"
        class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/30 backdrop-blur-sm"
        @click.self="close"
      >
        <div
          class="bg-white rounded-2xl w-full max-w-3xl shadow-2xl border border-slate-200 animate-fade-up max-h-[92vh] flex flex-col"
        >
          <!-- 头 -->
          <div class="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-100 shrink-0">
            <h3 class="font-display font-bold text-lg text-ink">
              <i class="fa fa-pencil text-brand mr-2"></i>{{ isEdit ? '编辑文章' : '写文章' }}
            </h3>
            <button
              class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-gray-600 hover:bg-slate-100 transition-colors"
              @click="close"
            >
              <i class="fa fa-times"></i>
            </button>
          </div>

          <!-- 表单 -->
          <div class="px-6 py-5 space-y-4 overflow-y-auto">
            <div
              v-if="errorMsg"
              class="px-4 py-3 rounded-xl bg-red-50 border border-red-200 text-sm text-red-600 flex items-center gap-2"
            >
              <i class="fa fa-exclamation-circle"></i>{{ errorMsg }}
            </div>

            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1.5">
                标题 <span class="text-red-400">*</span>
              </label>
              <input
                v-model="form.title"
                type="text"
                maxlength="200"
                placeholder="文章标题"
                class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">分类</label>
                <select
                  v-model="form.category"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink bg-white outline-none focus:border-brand transition-all"
                >
                  <option v-for="c in categories" :key="c.id ?? c.name" :value="c.name">
                    {{ c.name }}
                  </option>
                </select>
              </div>
              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">标签</label>
                <input
                  v-model="form.tags"
                  type="text"
                  placeholder="Redis, 缓存（逗号分隔）"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand transition-all"
                />
              </div>
              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">状态</label>
                <select
                  v-model="form.status"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink bg-white outline-none focus:border-brand transition-all"
                >
                  <option :value="1">发布</option>
                  <option :value="0">草稿</option>
                </select>
              </div>
            </div>

            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1.5">摘要</label>
              <input
                v-model="form.summary"
                type="text"
                maxlength="500"
                placeholder="一句话摘要（可选）"
                class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand transition-all"
              />
            </div>

            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1.5">
                正文 <span class="text-red-400">*</span>
                <span class="text-xs font-normal text-gray-400 ml-1">
                  直接输入文本，发布后自动排版
                </span>
              </label>
              <textarea
                v-model="form.content"
                rows="12"
                placeholder="直接写普通文本即可，支持轻量标记：&#10;&#10;## 小标题&#10;第一段内容……&#10;&#10;- 列表项一&#10;- 列表项二&#10;&#10;> 引用一段话&#10;&#10;**加粗** 与 `行内代码`"
                class="w-full px-4 py-3 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand transition-all resize-y leading-relaxed"
              ></textarea>
              <p class="text-xs text-gray-400 mt-1.5">
                支持：# 标题 · 空行分段 · - 列表 · &gt; 引用 · ``` 代码块 · **加粗**
              </p>
            </div>
          </div>

          <!-- 底 -->
          <div class="px-6 pb-5 pt-3 flex justify-end gap-3 border-t border-slate-100 shrink-0">
            <button
              class="px-5 py-2.5 rounded-xl text-sm text-gray-500 border border-slate-200 hover:bg-slate-50 transition-all"
              @click="close"
            >
              取消
            </button>
            <button
              class="px-5 py-2.5 rounded-xl text-sm font-medium transition-all"
              :class="
                loading
                  ? 'bg-slate-200 text-gray-400 cursor-not-allowed'
                  : 'bg-brand text-white shadow-[0_4px_14px_rgba(59,130,246,0.3)] hover:bg-blue-600 active:scale-95'
              "
              :disabled="loading"
              @click="submit"
            >
              <i v-if="loading" class="fa fa-circle-o-notch fa-spin mr-1.5"></i>
              <i v-else class="fa fa-check mr-1.5"></i>
              {{ isEdit ? '保存修改' : '发布文章' }}
            </button>
          </div>
        </div>
      </div>
    </transition>
  </teleport>
</template>
