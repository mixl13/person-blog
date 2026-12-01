<script setup>
import { ref, reactive, watch } from 'vue'
import * as worksApi from '@/api/works'

/**
 * 作品新增 / 编辑弹窗（仅 mixl 可见入口）
 * 图片选择后立即上传 OSS，保存时只提交 url 列表
 */
const props = defineProps({
  show: { type: Boolean, default: false },
  /** 编辑时传作品对象，新增传 null */
  work: { type: Object, default: null },
})
const emit = defineEmits(['close', 'saved'])

const form = reactive({
  title: '',
  description: '',
  year: '',
  tags: '',
  link: '',
  linkLabel: '',
  sort: 0,
})
/** 图片项：{ url, status: uploading | done | error } */
const images = ref([])
const uploadingCount = ref(0)
const saving = ref(false)
const err = ref('')
const fileRef = ref(null)

const isEdit = () => !!props.work?.id
const titleText = () => (isEdit() ? '编辑作品' : '新增作品')

// 打开时灌入表单
watch(
  () => props.show,
  (v) => {
    if (!v) return
    err.value = ''
    saving.value = false
    if (props.work) {
      form.title = props.work.title || ''
      form.description = props.work.desc || ''
      form.year = props.work.year || ''
      form.tags = (props.work.tags || []).join(', ')
      form.link = props.work.link || ''
      form.linkLabel = props.work.linkLabel || ''
      form.sort = props.work.sort ?? 0
      images.value = (props.work.images || []).map((url) => ({ url, status: 'done' }))
    } else {
      Object.assign(form, {
        title: '',
        description: '',
        year: '',
        tags: '',
        link: '',
        linkLabel: '',
        sort: 0,
      })
      images.value = []
    }
  },
)

function openPicker() {
  fileRef.value?.click()
}

/** 选中即逐张上传 OSS */
function onPick(e) {
  const picked = Array.from(e.target.files || [])
  for (const f of picked) {
    if (!f.type.startsWith('image/')) continue
    const item = reactive({ url: '', status: 'uploading', name: f.name })
    images.value.push(item)
    uploadingCount.value++
    worksApi
      .uploadWorkImage(f)
      .then((d) => {
        item.url = d.url
        item.status = 'done'
      })
      .catch(() => {
        item.status = 'error'
      })
      .finally(() => {
        uploadingCount.value--
      })
  }
  e.target.value = ''
}

function removeImg(i) {
  images.value.splice(i, 1)
}

function retryImg(i) {
  // 失败项移除后重新选择
  images.value.splice(i, 1)
}

/** 前端校验（后端 @OwnerOnly 再校验一次身份） */
async function submit() {
  err.value = ''
  if (!form.title.trim()) {
    err.value = '请填写作品标题'
    return
  }
  if (uploadingCount.value > 0) {
    err.value = '图片还在上传中，请稍候'
    return
  }
  const done = images.value.filter((x) => x.status === 'done' && x.url)
  if (!done.length) {
    err.value = '请至少上传一张图片'
    return
  }
  if (form.year && !/^\d{4}$/.test(form.year.trim())) {
    err.value = '年份为 4 位数字，如 2026（可留空）'
    return
  }

  const payload = {
    title: form.title.trim(),
    description: form.description.trim(),
    year: form.year.trim(),
    tags: form.tags
      .split(/[,，]/)
      .map((s) => s.trim())
      .filter(Boolean),
    link: form.link.trim(),
    linkLabel: form.linkLabel.trim(),
    images: done.map((x) => x.url),
    sort: Number(form.sort) || 0,
  }

  saving.value = true
  try {
    if (isEdit()) await worksApi.updateWork(props.work.id, payload)
    else await worksApi.createWork(payload)
    emit('saved')
  } catch (e) {
    err.value = e.message || '保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <Teleport to="body">
    <transition name="we">
      <div v-if="show" class="we-mask" @click.self="emit('close')">
        <div class="we-panel" role="dialog" :aria-label="titleText()">
          <!-- 头 -->
          <div class="we-head">
            <div>
              <p class="we-eyebrow">Works · {{ isEdit() ? 'Edit' : 'New' }}</p>
              <h3 class="we-title">{{ titleText() }}</h3>
            </div>
            <button class="we-close" aria-label="关闭" @click="emit('close')">
              <i class="fa fa-times"></i>
            </button>
          </div>

          <!-- 表单 -->
          <div class="we-body">
            <label class="we-field">
              <span class="we-label">标题 <em>*</em></span>
              <input v-model="form.title" type="text" maxlength="100" placeholder="作品标题" />
            </label>

            <label class="we-field">
              <span class="we-label">介绍</span>
              <textarea
                v-model="form.description"
                rows="3"
                maxlength="500"
                placeholder="一两句话介绍这个作品"
              ></textarea>
            </label>

            <div class="we-row">
              <label class="we-field">
                <span class="we-label">时间</span>
                <input v-model="form.year" type="text" maxlength="4" placeholder="2026" />
              </label>
              <label class="we-field">
                <span class="we-label">排序（小在前）</span>
                <input v-model.number="form.sort" type="number" placeholder="0" />
              </label>
            </div>

            <label class="we-field">
              <span class="we-label">标签</span>
              <input v-model="form.tags" type="text" placeholder="Spring Boot, Vue3（逗号分隔）" />
            </label>

            <div class="we-row">
              <label class="we-field">
                <span class="we-label">链接地址</span>
                <input v-model="form.link" type="text" placeholder="https://…（可留空）" />
              </label>
              <label class="we-field">
                <span class="we-label">链接文案</span>
                <input v-model="form.linkLabel" type="text" maxlength="20" placeholder="源码 / 建设中" />
              </label>
            </div>

            <!-- 图片（上传 OSS） -->
            <div class="we-field">
              <span class="we-label">图片 <em>*</em>（至少一张，上传至 OSS）</span>
              <div class="we-images">
                <div
                  v-for="(img, i) in images"
                  :key="img.url || img.name || i"
                  class="we-img"
                  :class="`is-${img.status}`"
                >
                  <img v-if="img.url" :src="img.url" alt="" />
                  <div v-else class="we-img__ph">
                    <i class="fa fa-circle-o-notch fa-spin"></i>
                  </div>
                  <span v-if="img.status === 'uploading'" class="we-img__tip">上传中…</span>
                  <span v-else-if="img.status === 'error'" class="we-img__tip we-img__tip--err">
                    失败
                  </span>
                  <button
                    class="we-img__del"
                    :title="img.status === 'error' ? '移除' : '移除图片'"
                    @click="removeImg(i)"
                  >
                    <i class="fa fa-times"></i>
                  </button>
                  <button
                    v-if="img.status === 'error'"
                    class="we-img__retry"
                    title="移除后重新上传"
                    @click="retryImg(i)"
                  >
                    <i class="fa fa-refresh"></i>
                  </button>
                </div>

                <button class="we-img-add" type="button" @click="openPicker">
                  <i class="fa fa-plus"></i>
                  <span>添加图片</span>
                </button>
                <input
                  ref="fileRef"
                  type="file"
                  accept="image/*"
                  multiple
                  hidden
                  @change="onPick"
                />
              </div>
            </div>
          </div>

          <!-- 底 -->
          <div class="we-foot">
            <p v-if="err" class="we-err"><i class="fa fa-exclamation-circle mr-1"></i>{{ err }}</p>
            <div class="we-actions">
              <button class="we-btn we-btn--ghost" @click="emit('close')">取消</button>
              <button class="we-btn we-btn--primary" :disabled="saving" @click="submit">
                <i v-if="saving" class="fa fa-circle-o-notch fa-spin mr-1.5"></i>
                {{ saving ? '保存中…' : '保存' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<style scoped>
.we-mask {
  position: fixed;
  inset: 0;
  z-index: 110;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  overflow-y: auto;
  background: rgba(246, 248, 251, 0.8);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}
.we-panel {
  width: min(640px, 100%);
  background: #ffffff;
  border: 1px solid #e5e0d6;
  border-radius: 14px;
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 30px 60px -24px rgba(15, 23, 42, 0.3);
  overflow: hidden;
}

.we-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 24px 14px;
  border-bottom: 1px solid #f1efe9;
}
.we-eyebrow {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10.5px;
  letter-spacing: 0.28em;
  color: #94a3b8;
  text-transform: uppercase;
  margin-bottom: 4px;
}
.we-title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-weight: 700;
  font-size: 20px;
  color: #1e293b;
}
.we-close {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 1px solid #e5e0d6;
  background: #faf9f6;
  color: #64748b;
  cursor: pointer;
  transition: all 0.25s ease;
}
.we-close:hover {
  color: #0f172a;
  transform: rotate(90deg);
}

.we-body {
  padding: 18px 24px 8px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-height: min(62vh, 560px);
  overflow-y: auto;
}
.we-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
  min-width: 0;
}
.we-label {
  font-size: 12.5px;
  font-weight: 600;
  color: #64748b;
  letter-spacing: 0.04em;
}
.we-label em {
  color: #ef4444;
  font-style: normal;
}
.we-field input,
.we-field textarea {
  width: 100%;
  padding: 10px 13px;
  border: 1px solid #e2e0da;
  border-radius: 9px;
  background: #fbfaf8;
  font-size: 14px;
  color: #1e293b;
  outline: none;
  transition: border-color 0.25s ease, box-shadow 0.25s ease, background 0.25s ease;
  resize: vertical;
}
.we-field input:focus,
.we-field textarea:focus {
  border-color: rgba(59, 130, 246, 0.55);
  background: #fff;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.12);
}
.we-field input::placeholder,
.we-field textarea::placeholder {
  color: #b6b2a8;
}
.we-row {
  display: flex;
  gap: 12px;
}

/* 图片网格 */
.we-images {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.we-img {
  position: relative;
  width: 96px;
  height: 72px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e5e0d6;
  background: #f6f5f2;
}
.we-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.we-img__ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
}
.we-img__tip {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 2px 0;
  font-size: 10px;
  text-align: center;
  color: #fff;
  background: rgba(15, 23, 42, 0.62);
}
.we-img__tip--err {
  background: rgba(220, 38, 38, 0.78);
}
.we-img__del,
.we-img__retry {
  position: absolute;
  top: 3px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 0;
  background: rgba(15, 23, 42, 0.65);
  color: #fff;
  font-size: 9px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.2s ease;
}
.we-img__del { right: 3px; }
.we-img__retry { left: 3px; }
.we-img:hover .we-img__del,
.we-img:hover .we-img__retry {
  opacity: 1;
}
.we-img.is-error .we-img__del,
.we-img.is-error .we-img__retry {
  opacity: 1;
}
.we-img-add {
  width: 96px;
  height: 72px;
  border-radius: 8px;
  border: 1.5px dashed #d6d2c8;
  background: #fbfaf8;
  color: #94a3b8;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 11.5px;
  transition: all 0.25s ease;
}
.we-img-add:hover {
  border-color: rgba(59, 130, 246, 0.5);
  color: #3b82f6;
  background: rgba(59, 130, 246, 0.04);
}
.we-img-add i {
  font-size: 15px;
}

.we-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 24px 18px;
  border-top: 1px solid #f1efe9;
  background: #fcfbf9;
}
.we-err {
  font-size: 12.5px;
  color: #dc2626;
  flex: 1;
  min-width: 0;
}
.we-actions {
  display: flex;
  gap: 10px;
  margin-left: auto;
}
.we-btn {
  padding: 10px 24px;
  border-radius: 999px;
  font-size: 13.5px;
  letter-spacing: 0.08em;
  cursor: pointer;
  transition: all 0.25s ease;
}
.we-btn--ghost {
  border: 1px solid #e2e0da;
  background: #fff;
  color: #64748b;
}
.we-btn--ghost:hover {
  border-color: #cbd5e1;
  color: #0f172a;
}
.we-btn--primary {
  border: 0;
  color: #fff;
  background: linear-gradient(90deg, #3b82f6, #06b6d4);
  box-shadow: 0 8px 20px -10px rgba(59, 130, 246, 0.8);
}
.we-btn--primary:hover:not(:disabled) {
  transform: translateY(-1px);
}
.we-btn--primary:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

/* 进出场 */
.we-enter-active { transition: opacity 0.3s ease; }
.we-leave-active { transition: opacity 0.25s ease; }
.we-enter-from,
.we-leave-to { opacity: 0; }
.we-enter-active .we-panel {
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.3s ease;
}
.we-enter-from .we-panel {
  transform: translateY(18px) scale(0.97);
  opacity: 0;
}

@media (max-width: 480px) {
  .we-head,
  .we-body,
  .we-foot {
    padding-left: 16px;
    padding-right: 16px;
  }
  .we-row {
    flex-direction: column;
    gap: 14px;
  }
  .we-img,
  .we-img-add {
    width: calc(50% - 5px);
    height: 84px;
  }
}
</style>
