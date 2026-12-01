<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import * as planApi from '@/api/plan'
import { ApiError } from '@/api/request'
import { useAuth } from '@/store/auth'
import PageHeader from '@/components/PageHeader.vue'

const { isLoggedIn } = useAuth()

// —— 计划列表（数据库） ——
const plans = ref([])
const allPlans = ref([]) // 全量（筛选角标计数用）
const loading = ref(true)
const errorMsg = ref('')

// —— 状态筛选（后端参数过滤） ——
const FILTERS = [
  { key: 'all', label: '全部' },
  { key: 'not_started', label: '未开始' },
  { key: 'doing', label: '进行中' },
  { key: 'done', label: '已完成' },
]
const activeFilter = ref('all')

const counts = computed(() => {
  const c = { not_started: 0, doing: 0, done: 0 }
  allPlans.value.forEach((p) => {
    if (c[p.status] !== undefined) c[p.status]++
  })
  return c
})

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const status = activeFilter.value === 'all' ? undefined : activeFilter.value
    const [cur, all] = await Promise.all([
      planApi.list(status ? { status } : {}),
      planApi.list({}),
    ])
    plans.value = cur
    allPlans.value = all
  } catch (e) {
    errorMsg.value = e instanceof ApiError ? e.message : '加载失败'
    plans.value = []
    allPlans.value = []
  } finally {
    loading.value = false
  }
}

watch(activeFilter, load)

const statusMeta = {
  not_started: { label: '未开始', badge: 'bg-slate-100 text-slate-500 border-slate-200', bar: 'bg-slate-300', dot: 'bg-slate-400' },
  doing: { label: '进行中', badge: 'bg-brand/10 text-brand border-brand/20', bar: 'bg-brand', dot: 'bg-brand' },
  done: { label: '已完成', badge: 'bg-emerald-50 text-emerald-600 border-emerald-200', bar: 'bg-emerald-500', dot: 'bg-emerald-500' },
}

// —— 新建计划弹窗 ——
const showForm = ref(false)
const form = ref(defaultForm())
const formError = ref('')
const formLoading = ref(false)

function defaultForm() {
  return { title: '', start: '', end: '', goal: '', progress: 0, status: 'not_started' }
}

function openForm() {
  form.value = defaultForm()
  formError.value = ''
  showForm.value = true
}

async function submitForm() {
  const f = form.value
  formError.value = ''
  if (!f.title.trim() || !f.start || !f.end) {
    formError.value = '请填写标题与起止时间'
    return
  }
  formLoading.value = true
  try {
    await planApi.create({
      title: f.title.trim(),
      goal: f.goal.trim(),
      start: f.start,
      end: f.end,
      progress: Number(f.progress) || 0,
      status: f.status,
    })
    showForm.value = false
    activeFilter.value = 'all'
    await load()
  } catch (e) {
    formError.value = e instanceof ApiError ? e.message : '创建失败'
  } finally {
    formLoading.value = false
  }
}

// —— 编辑进度弹窗 ——
const showEdit = ref(false)
const editForm = ref(null)
const editError = ref('')
const editLoading = ref(false)

function openEdit(plan) {
  editForm.value = { ...plan }
  editError.value = ''
  showEdit.value = true
}

async function submitEdit() {
  const f = editForm.value
  if (!f) return
  editError.value = ''
  f.progress = Math.min(100, Math.max(0, Number(f.progress) || 0))
  // 前端预联动（后端会再按规则校验一遍）
  if (f.progress === 100) f.status = 'done'
  else if (f.status === 'done') f.status = 'doing'
  else if (f.progress > 0 && f.status === 'not_started') f.status = 'doing'

  editLoading.value = true
  try {
    await planApi.update(f.id, { progress: f.progress, status: f.status })
    showEdit.value = false
    await load()
  } catch (e) {
    editError.value = e instanceof ApiError ? e.message : '保存失败'
  } finally {
    editLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="-mt-4 lg:-mt-6 animate-fade-up">
    <!-- 标题行 -->
    <PageHeader
      eyebrow="Plans"
      title="我的计划"
      desc="记录时间、内容与目标，追踪每一步进度"
      header-class="mb-8"
    >
      <template #right>
        <button
          v-if="isLoggedIn"
          class="px-5 py-2.5 rounded-full bg-brand text-white text-sm font-medium shadow-[0_6px_20px_rgba(59,130,246,0.3)] hover:bg-blue-600 hover:-translate-y-0.5 active:scale-[0.98] transition-all"
          @click="openForm"
        >
          <i class="fa fa-plus mr-1.5"></i>新建计划
        </button>
      </template>
    </PageHeader>

    <!-- 状态筛选 -->
    <div class="flex flex-wrap gap-2.5 mb-8">
      <button
        v-for="f in FILTERS"
        :key="f.key"
        class="px-4 py-2 rounded-full text-sm border transition-all"
        :class="
          activeFilter === f.key
            ? 'bg-brand text-white border-brand shadow-[0_4px_12px_rgba(59,130,246,0.25)] font-medium'
            : 'bg-white text-gray-600 border-slate-200 hover:border-brand/40 hover:text-brand'
        "
        @click="activeFilter = f.key"
      >
        {{ f.label }}
        <span v-if="f.key !== 'all'" class="ml-1 text-xs opacity-70">
          {{ counts[f.key] ?? 0 }}
        </span>
      </button>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="grid grid-cols-1 md:grid-cols-2 gap-5">
      <div v-for="i in 4" :key="i" class="bg-white rounded-2xl border border-slate-200 p-6 animate-pulse">
        <div class="h-5 w-24 bg-slate-200 rounded mb-4"></div>
        <div class="h-6 w-2/3 bg-slate-200 rounded mb-3"></div>
        <div class="h-4 w-full bg-slate-100 rounded mb-5"></div>
        <div class="h-2 w-full bg-slate-100 rounded"></div>
      </div>
    </div>

    <!-- 错误 -->
    <div v-else-if="errorMsg" class="panel text-center py-14">
      <i class="fa fa-exclamation-circle text-3xl text-red-300 mb-3"></i>
      <p class="text-gray-500 mb-4">{{ errorMsg }}</p>
      <button class="px-4 py-2 rounded-lg bg-brand text-white text-sm" @click="load">重试</button>
    </div>

    <!-- 计划卡片 -->
    <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-5">
      <div
        v-for="(plan, i) in plans"
        :key="plan.id"
        class="bg-white card p-6 hover:-translate-y-1 hover:border-brand/30 hover:shadow-cardLift transition-all animate-fade-up"
        :style="{ animationDelay: `${i * 0.06}s` }"
      >
        <!-- 顶部：状态 + 时间 -->
        <div class="flex items-center justify-between gap-3 mb-3">
          <span
            class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border"
            :class="statusMeta[plan.status].badge"
          >
            <span class="w-1.5 h-1.5 rounded-full" :class="statusMeta[plan.status].dot"></span>
            {{ statusMeta[plan.status].label }}
          </span>
          <span class="text-xs text-gray-400 font-mono shrink-0">
            <i class="fa fa-calendar-o mr-1"></i>{{ plan.start }} ~ {{ plan.end }}
          </span>
        </div>

        <!-- 标题 -->
        <h3 class="font-display font-bold text-lg text-ink leading-snug">
          {{ plan.title }}
        </h3>

        <!-- 目标 -->
        <p class="text-sm text-gray-600 mt-2 leading-relaxed">
          <i class="fa fa-flag-o text-brand mr-1.5"></i>{{ plan.goal }}
        </p>

        <!-- 进度 -->
        <div class="mt-5">
          <div class="flex items-center justify-between text-xs mb-1.5">
            <span class="text-gray-400">进度</span>
            <span
              class="font-medium"
              :class="plan.status === 'done' ? 'text-emerald-600' : 'text-ink'"
            >
              {{ plan.progress }}%
            </span>
          </div>
          <div class="h-2 rounded-full bg-slate-100 overflow-hidden">
            <div
              class="h-full rounded-full transition-all duration-700"
              :class="statusMeta[plan.status].bar"
              :style="{ width: plan.progress + '%' }"
            ></div>
          </div>
          <!-- 编辑进度 -->
          <button
            class="mt-3 inline-flex items-center gap-1.5 py-2 -mb-1.5 text-xs text-gray-400 hover:text-brand transition-colors"
            @click="openEdit(plan)"
          >
            <i class="fa fa-sliders"></i>调整进度
          </button>
        </div>
      </div>
    </div>

    <!-- 空状态（在卡片容器外判断） -->
    <div
      v-if="!loading && !errorMsg && !plans.length"
      class="panel text-center py-16 animate-fade-up"
    >
      <i class="fa fa-calendar-times-o text-4xl text-gray-300 mb-4"></i>
      <p class="text-gray-500">该状态下暂无计划</p>
    </div>

    <!-- ============ 新建计划弹窗 ============ -->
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
          v-if="showForm"
          class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/30 backdrop-blur-sm"
          @click.self="showForm = false"
        >
          <div
            class="bg-white rounded-2xl w-full max-w-lg shadow-2xl border border-slate-200 animate-fade-up max-h-[90vh] overflow-y-auto"
          >
            <!-- 弹窗头 -->
            <div class="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-100">
              <h3 class="font-display font-bold text-lg text-ink">
                <i class="fa fa-calendar-plus-o text-brand mr-2"></i>新建计划
              </h3>
              <button
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-gray-600 hover:bg-slate-100 transition-colors"
                @click="showForm = false"
              >
                <i class="fa fa-times"></i>
              </button>
            </div>

            <!-- 表单 -->
            <div class="px-6 py-5 space-y-4">
              <div
                v-if="formError"
                class="px-4 py-3 rounded-xl bg-red-50 border border-red-200 text-sm text-red-600 flex items-center gap-2"
              >
                <i class="fa fa-exclamation-circle"></i>{{ formError }}
              </div>
              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">
                  计划标题 <span class="text-red-400">*</span>
                </label>
                <input
                  v-model="form.title"
                  type="text"
                  placeholder="如：软考高级备考冲刺"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all"
                />
              </div>

              <div class="grid grid-cols-2 gap-4">
                <div>
                  <label class="block text-sm font-medium text-gray-700 mb-1.5">
                    开始时间 <span class="text-red-400">*</span>
                  </label>
                  <input
                    v-model="form.start"
                    type="month"
                    class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all"
                  />
                </div>
                <div>
                  <label class="block text-sm font-medium text-gray-700 mb-1.5">
                    结束时间 <span class="text-red-400">*</span>
                  </label>
                  <input
                    v-model="form.end"
                    type="month"
                    class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all"
                  />
                </div>
              </div>

              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">目标</label>
                <textarea
                  v-model="form.goal"
                  rows="2"
                  placeholder="这个计划要达成什么目标？"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all resize-none"
                ></textarea>
              </div>

              <div class="grid grid-cols-2 gap-4">
                <div>
                  <label class="block text-sm font-medium text-gray-700 mb-1.5">状态</label>
                  <select
                    v-model="form.status"
                    class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all bg-white"
                  >
                    <option value="not_started">未开始</option>
                    <option value="doing">进行中</option>
                    <option value="done">已完成</option>
                  </select>
                </div>
                <div>
                  <label class="block text-sm font-medium text-gray-700 mb-1.5">
                    进度（{{ form.progress }}%）
                  </label>
                  <input
                    v-model.number="form.progress"
                    type="range"
                    min="0"
                    max="100"
                    step="5"
                    class="w-full mt-2.5 accent-brand"
                  />
                </div>
              </div>
            </div>

            <!-- 弹窗底 -->
            <div class="px-6 pb-6 pt-2 flex justify-end gap-3">
              <button
                class="px-5 py-2.5 rounded-xl text-sm text-gray-500 border border-slate-200 hover:bg-slate-50 transition-all"
                @click="showForm = false"
              >
                取消
              </button>
              <button
                class="px-5 py-2.5 rounded-xl text-sm font-medium transition-all"
                :class="
                  formLoading
                    ? 'bg-slate-200 text-gray-400 cursor-not-allowed'
                    : form.title.trim() && form.start && form.end
                      ? 'bg-brand text-white shadow-[0_4px_14px_rgba(59,130,246,0.3)] hover:bg-blue-600 active:scale-95'
                      : 'bg-slate-200 text-gray-400 cursor-not-allowed'
                "
                :disabled="formLoading || !form.title.trim() || !form.start || !form.end"
                @click="submitForm"
              >
                  <i v-if="formLoading" class="fa fa-circle-o-notch fa-spin mr-1.5"></i>
                  <i v-else class="fa fa-check mr-1.5"></i>创建
                </button>
            </div>
          </div>
        </div>
      </transition>
    </teleport>

    <!-- ============ 编辑进度弹窗 ============ -->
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
          v-if="showEdit && editForm"
          class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/30 backdrop-blur-sm"
          @click.self="showEdit = false"
        >
          <div class="bg-white rounded-2xl w-full max-w-md shadow-2xl border border-slate-200 animate-fade-up">
            <!-- 弹窗头 -->
            <div class="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-100">
              <h3 class="font-display font-bold text-lg text-ink">
                <i class="fa fa-sliders text-brand mr-2"></i>调整进度
              </h3>
              <button
                class="w-8 h-8 rounded-lg flex items-center justify-center text-gray-400 hover:text-gray-600 hover:bg-slate-100 transition-colors"
                @click="showEdit = false"
              >
                <i class="fa fa-times"></i>
              </button>
            </div>

            <!-- 表单 -->
            <div class="px-6 py-5 space-y-5">
              <div
                v-if="editError"
                class="px-4 py-3 rounded-xl bg-red-50 border border-red-200 text-sm text-red-600 flex items-center gap-2"
              >
                <i class="fa fa-exclamation-circle"></i>{{ editError }}
              </div>
              <!-- 计划名 -->
              <div class="bg-slate-50 rounded-xl px-4 py-3 border border-slate-100">
                <div class="text-xs text-gray-400 mb-1">计划</div>
                <div class="font-display font-bold text-ink">{{ editForm.title }}</div>
              </div>

              <!-- 进度滑块 -->
              <div>
                <div class="flex items-center justify-between mb-3">
                  <label class="text-sm font-medium text-gray-700">进度</label>
                  <span
                    class="text-2xl font-display font-bold"
                    :class="editForm.progress === 100 ? 'text-emerald-600' : 'text-brand'"
                  >
                    {{ editForm.progress }}%
                  </span>
                </div>
                <input
                  v-model.number="editForm.progress"
                  type="range"
                  min="0"
                  max="100"
                  step="5"
                  class="w-full accent-brand"
                />
                <!-- 快捷档位 -->
                <div class="flex gap-2 mt-3">
                  <button
                    v-for="p in [0, 25, 50, 75, 100]"
                    :key="p"
                    class="flex-1 py-1.5 rounded-lg text-xs border transition-all"
                    :class="
                      editForm.progress === p
                        ? 'bg-brand text-white border-brand'
                        : 'bg-white text-gray-500 border-slate-200 hover:border-brand/40 hover:text-brand'
                    "
                    @click="editForm.progress = p"
                  >
                    {{ p }}%
                  </button>
                </div>
              </div>

              <!-- 状态（可选覆盖，进度会自动联动） -->
              <div>
                <label class="block text-sm font-medium text-gray-700 mb-1.5">状态</label>
                <select
                  v-model="editForm.status"
                  class="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm text-ink outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.1)] transition-all bg-white"
                >
                  <option value="not_started">未开始</option>
                  <option value="doing">进行中</option>
                  <option value="done">已完成</option>
                </select>
                <p class="text-xs text-gray-400 mt-1.5">
                  提示：进度调至 100% 会自动标记为已完成
                </p>
              </div>
            </div>

            <!-- 弹窗底 -->
            <div class="px-6 pb-6 pt-2 flex justify-end gap-3">
              <button
                class="px-5 py-2.5 rounded-xl text-sm text-gray-500 border border-slate-200 hover:bg-slate-50 transition-all"
                @click="showEdit = false"
              >
                取消
              </button>
              <button
                class="px-5 py-2.5 rounded-xl text-sm font-medium transition-all"
                :class="
                  editLoading
                    ? 'bg-slate-200 text-gray-400 cursor-not-allowed'
                    : 'bg-brand text-white shadow-[0_4px_14px_rgba(59,130,246,0.3)] hover:bg-blue-600 active:scale-95'
                "
                :disabled="editLoading"
                @click="submitEdit"
              >
                <i v-if="editLoading" class="fa fa-circle-o-notch fa-spin mr-1.5"></i>
                <i v-else class="fa fa-check mr-1.5"></i>保存
              </button>
            </div>
          </div>
        </div>
      </transition>
    </teleport>
  </div>
</template>
