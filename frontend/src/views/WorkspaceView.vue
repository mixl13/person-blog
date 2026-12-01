<script setup>
import { ref, reactive, computed, nextTick, watch, onMounted } from 'vue'
import ChatMessage from '@/components/agent/ChatMessage.vue'
import ChatInput from '@/components/agent/ChatInput.vue'
import * as agentApi from '@/api/agent'
import { agentSuggestions, agentWelcome } from '@/mock'

// —— 会话状态（真实接口） ——
const sessions = ref([])
const activeId = ref(null)
const activeSession = computed(() => sessions.value.find((s) => s.id === activeId.value))

// —— 对话状态 ——
const aiLoading = ref(false)
const listError = ref('')
const chatBoxRef = ref(null)

// —— 体验模式（未登录 / 非 mixl 登录：20 轮、只读工具） ——
/** 服务端体验状态 { mode:'owner'|'trial', remaining, limit }；null=未取到 */
const trial = ref(null)
/** 持有有效登录态（401 时置 false，降级为游客体验） */
const loggedIn = ref(!!localStorage.getItem('blog_token'))
/** 游客本地会话（不落库，刷新即失） */
const trialSession = reactive({
  id: null,
  name: '体验会话',
  time: '刚刚',
  messages: [],
  loaded: true,
})
/** 游客体验中（无有效登录态即可聊，不依赖体验状态接口是否取到） */
const isGuest = computed(() => !loggedIn.value)

/** 401 降级：登录态失效 → 游客体验模式（并按 IP 维度刷新剩余轮次） */
function degradeToTrial() {
  loggedIn.value = false
  agentApi
    .getTrial()
    .then((t) => {
      trial.value = t
    })
    .catch(() => {})
}

// —— 模式：ai 对话 / write 手写 ——
const mode = ref('ai')

// —— 移动端侧栏 ——
const sidebarOpen = ref(false)

// —— 手写模式 ——
const draft = ref({ title: '', content: '' })
const savedTip = ref('')
let savedTimer = null

const wordCount = computed(() => draft.value.content.replace(/\s/g, '').length)

/** 当前消息流：游客用本地体验会话，登录用户用激活会话 */
const messages = computed(() => {
  if (isGuest.value) return trialSession.messages
  return activeSession.value?.messages ?? []
})

/** 拉取会话列表（保留已加载的消息与当前激活项） */
async function loadSessions() {
  // 体验状态（游客可调，先取）
  try {
    trial.value = await agentApi.getTrial()
  } catch {
    trial.value = null
  }
  loggedIn.value = !!localStorage.getItem('blog_token')

  if (!loggedIn.value) {
    // 游客：本地体验会话，无需拉历史
    return
  }
  try {
    const list = await agentApi.listSessions()
    sessions.value = list.map((s) => ({ ...s, messages: [], loaded: false }))
    listError.value = ''
    if (sessions.value.length) {
      activeId.value = sessions.value[0].id
      await ensureMessages(sessions.value[0])
    } else {
      activeId.value = null
    }
  } catch (e) {
    if (e.code === 401) degradeToTrial()
    else listError.value = e.message || '会话加载失败'
  }
}

/** 会话消息按需加载（MySQL 历史） */
async function ensureMessages(s) {
  if (!s || s.loaded) return
  try {
    const page = await agentApi.loadMessages(s.id)
    s.messages = (page.records || []).map((m) => ({ ...m }))
    s.loaded = true
  } catch (e) {
    if (e.code === 401) degradeToTrial()
  }
}

/** 会话列表与服务端同步（重排/改名后调用） */
async function refreshSessions() {
  try {
    const list = await agentApi.listSessions()
    const msgMap = new Map(sessions.value.map((s) => [s.id, s.messages]))
    const loadedMap = new Map(sessions.value.map((s) => [s.id, s.loaded]))
    sessions.value = list.map((s) => ({
      ...s,
      messages: msgMap.get(s.id) || [],
      loaded: loadedMap.get(s.id) || false,
    }))
    if (activeId.value && !sessions.value.some((s) => s.id === activeId.value)) {
      activeId.value = sessions.value[0]?.id ?? null
    }
  } catch {
    // 静默失败，不影响对话
  }
}

async function newSession() {
  if (isGuest.value) return
  try {
    const s = await agentApi.createSession()
    sessions.value.unshift({ ...s, messages: [], loaded: true })
    activeId.value = s.id
    mode.value = 'ai'
    sidebarOpen.value = false
    scrollToBottom()
  } catch (e) {
    if (e.code === 401) degradeToTrial()
    else alert(e.message || '新建会话失败')
  }
}

async function pickSession(id) {
  activeId.value = id
  sidebarOpen.value = false
  await ensureMessages(sessions.value.find((s) => s.id === id))
  scrollToBottom()
}

async function deleteSession(id, event) {
  event.stopPropagation()
  try {
    await agentApi.deleteSession(id)
  } catch (e) {
    if (e.code === 401) degradeToTrial()
    else alert(e.message || '删除失败')
    return
  }
  const idx = sessions.value.findIndex((s) => s.id === id)
  if (idx !== -1) sessions.value.splice(idx, 1)
  if (activeId.value === id) {
    activeId.value = sessions.value[0]?.id ?? null
    if (activeId.value) await ensureMessages(sessions.value[0])
  }
}

async function renameSession(s, event) {
  event.stopPropagation()
  const name = prompt('重命名会话', s.name)
  if (name == null || !name.trim() || name.trim() === s.name) return
  try {
    const updated = await agentApi.renameSession(s.id, name.trim())
    s.name = updated.name
    s.time = updated.time
  } catch (e) {
    if (e.code === 401) degradeToTrial()
    else alert(e.message || '重命名失败')
  }
}

function nowTime() {
  const d = new Date()
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

async function sendMessage(payload) {
  // 兼容字符串（建议问题）与 { text, files }（输入框）
  const text = typeof payload === 'string' ? payload : payload.text || ''
  const fileList = typeof payload === 'string' ? [] : payload.files || []
  if (!text.trim() && !fileList.length) return

  // 目标会话：游客用本地体验会话（sessionId=null 不落库）；登录用户无会话则先建
  let session
  if (isGuest.value) {
    session = trialSession
  } else {
    if (!activeSession.value) {
      await newSession()
      if (!activeSession.value) return
    }
    session = activeSession.value
  }

  // 附件：{ name, url }，渲染交给消息组件的附件 chip
  const attachList = fileList.map((f) => ({ name: f.name, url: f.url || '' }))

  session.messages.push({
    id: Date.now(),
    role: 'user',
    content: text,
    files: attachList,
    time: nowTime(),
  })
  // 首条消息后用摘要命名（本地即时反馈，服务端完成后会再同步）
  if (session.name === '新会话') {
    const nameSource = text || fileList[0]?.name || '新会话'
    session.name = nameSource.length > 12 ? nameSource.slice(0, 12) + '…' : nameSource
  }
  session.time = '刚刚'

  // AI 占位消息：流式逐字填充（必须 reactive，否则 raw 对象改 content 不触发视图更新）
  const aiMsg = reactive({
    id: 'streaming-' + Date.now(),
    role: 'ai',
    content: '',
    time: nowTime(),
    streaming: true,
  })
  session.messages.push(aiMsg)
  aiLoading.value = true
  scrollToBottom()

  let gotDelta = false
  await agentApi.chatStream(
    {
      sessionId: session.id,
      message: text,
      files: attachList,
    },
    {
      onDelta(t) {
        if (!gotDelta) {
          gotDelta = true
          aiLoading.value = false
        }
        aiMsg.content += t
        scrollToBottom()
      },
      onDone(data) {
        aiLoading.value = false
        aiMsg.streaming = false
        if (data.messageId) aiMsg.id = data.messageId
        if (data.time) aiMsg.time = data.time
        // 体验轮次同步（第 20 轮用完 → remaining=0，横幅提示体验结束）
        if (data.trialRemaining != null && trial.value) {
          trial.value.remaining = data.trialRemaining
        }
        if (!isGuest.value) refreshSessions()
      },
      onError(msg) {
        aiLoading.value = false
        aiMsg.streaming = false
        aiMsg.content = aiMsg.content ? `${aiMsg.content}\n⚠️ ${msg}` : `⚠️ ${msg}`
        if (String(msg).includes('登录')) degradeToTrial()
        scrollToBottom()
      },
    },
  )
}

function scrollToBottom() {
  nextTick(() => {
    const el = chatBoxRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function saveDraft() {
  if (!draft.value.title.trim() && !draft.value.content.trim()) return
  savedTip.value = '草稿已本地保存（文章发布待接入后端）'
  clearTimeout(savedTimer)
  savedTimer = setTimeout(() => (savedTip.value = ''), 2600)
}

watch(mode, () => scrollToBottom())
onMounted(loadSessions)
</script>

<template>
  <div
    class="relative h-full flex overflow-hidden bg-slate-50/60 rounded-2xl border border-slate-200 shadow-[0_2px_16px_rgba(15,23,42,0.06)]"
  >
    <!-- 顶部品牌渐变光条 -->
    <span
      class="absolute inset-x-0 top-0 h-1 bg-gradient-to-r from-brand via-accent to-violet-400 z-20"
      aria-hidden="true"
    ></span>
    <!-- 移动端遮罩 -->
    <div
      v-if="sidebarOpen"
      class="fixed inset-0 bg-black/20 z-30 lg:hidden"
      @click="sidebarOpen = false"
    ></div>

    <!-- 左侧栏 -->
    <aside
      class="w-72 shrink-0 bg-white border-r border-slate-200 flex flex-col z-40 transition-transform duration-300
        max-lg:fixed max-lg:inset-y-0 max-lg:left-0 max-lg:-translate-x-full"
      :class="{ 'max-lg:translate-x-0': sidebarOpen }"
    >
      <!-- 新会话（游客显示登录引导） -->
      <div class="p-3 border-b border-slate-100">
        <button
          v-if="!isGuest"
          class="w-full py-2.5 rounded-xl text-white text-sm font-medium bg-gradient-to-r from-brand to-accent shadow-[0_6px_18px_-6px_rgba(59,130,246,0.5)] hover:shadow-[0_10px_24px_-8px_rgba(59,130,246,0.55)] hover:-translate-y-0.5 active:scale-[0.98] transition-all"
          @click="newSession"
        >
          <i class="fa fa-plus mr-1.5"></i>新建会话
        </button>
        <router-link
          v-else
          to="/login"
          class="block w-full py-2.5 rounded-xl text-white text-sm font-medium text-center bg-gradient-to-r from-brand to-accent shadow-[0_6px_18px_-6px_rgba(59,130,246,0.5)] hover:shadow-[0_10px_24px_-8px_rgba(59,130,246,0.55)] hover:-translate-y-0.5 active:scale-[0.98] transition-all"
        >
          <i class="fa fa-sign-in mr-1.5"></i>登录解锁完整功能
        </router-link>
      </div>

      <!-- 会话列表 -->
      <div class="flex-1 overflow-y-auto p-2 space-y-1 session-scroll">
        <!-- 游客：体验占位 -->
        <div v-if="isGuest" class="text-center py-10 px-4 text-sm text-gray-400">
          <i class="fa fa-user-o text-2xl mb-3 block opacity-40"></i>
          <p class="leading-relaxed">当前为体验模式<br />登录后可保存会话历史</p>
          <router-link to="/login" class="inline-block px-1 py-1.5 mt-3 text-brand hover:underline">
            去登录
          </router-link>
        </div>

        <template v-if="!isGuest">
        <div class="px-2 pt-1 pb-2 text-xs font-medium text-gray-400 uppercase tracking-wider">
          历史会话
        </div>
        <button
          v-for="s in sessions"
          :key="s.id"
          class="group/session w-full text-left px-3 py-2.5 rounded-xl text-sm transition-all relative"
          :class="
            s.id === activeId
              ? 'bg-gradient-to-r from-brand/12 to-accent/8 text-brand font-medium border border-brand/25 shadow-[0_4px_14px_-10px_rgba(59,130,246,0.6)]'
              : 'text-gray-600 hover:bg-slate-100 hover:translate-x-0.5 border border-transparent'
          "
          @click="pickSession(s.id)"
        >
          <div class="flex items-center gap-2 pr-6">
            <i class="fa fa-comments-o text-xs opacity-60 shrink-0"></i>
            <span class="truncate">{{ s.name }}</span>
          </div>
          <div class="text-[11px] text-gray-400 mt-0.5 ml-5">{{ s.time }}</div>

          <!-- 删除会话 -->
          <span
            class="absolute right-8 top-1/2 -translate-y-1/2 w-6 h-6 rounded-md flex items-center justify-center text-gray-400 opacity-0 group-hover/session:opacity-100 hover:text-brand hover:bg-brand/10 transition-all"
            title="重命名会话"
            @click="renameSession(s, $event)"
          >
            <i class="fa fa-pencil text-xs"></i>
          </span>
          <span
            class="absolute right-2 top-1/2 -translate-y-1/2 w-6 h-6 rounded-md flex items-center justify-center text-gray-400 opacity-0 group-hover/session:opacity-100 hover:text-red-500 hover:bg-red-50 transition-all"
            title="删除会话"
            @click="deleteSession(s.id, $event)"
          >
            <i class="fa fa-trash-o text-xs"></i>
          </span>
        </button>

        <!-- 空状态 -->
        <div v-if="!sessions.length" class="text-center py-8 text-sm text-gray-400">
          <i class="fa fa-comments-o text-2xl mb-2 block opacity-40"></i>
          暂无会话
        </div>
        </template>
      </div>

      <!-- 模式切换 -->
      <div class="p-3 border-t border-slate-100">
        <div class="text-xs font-medium text-gray-400 uppercase tracking-wider mb-2 px-1">
          写作模式
        </div>
        <div class="bg-slate-100 rounded-xl p-1 flex gap-1">
          <button
            class="flex-1 py-2 rounded-lg text-sm transition-all flex items-center justify-center gap-1.5"
            :class="mode === 'ai' ? 'bg-white text-brand font-medium shadow-sm' : 'text-gray-500 hover:text-gray-700'"
            @click="mode = 'ai'"
          >
            <i class="fa fa-android text-xs"></i>AI 写作
          </button>
          <button
            class="flex-1 py-2 rounded-lg text-sm transition-all flex items-center justify-center gap-1.5"
            :class="mode === 'write' ? 'bg-white text-orange-500 font-medium shadow-sm' : 'text-gray-500 hover:text-gray-700'"
            @click="mode = 'write'"
          >
            <i class="fa fa-pencil text-xs"></i>手写
          </button>
        </div>
      </div>
    </aside>

    <!-- 右侧主区 -->
    <section class="flex-1 flex flex-col min-w-0">
      <!-- 顶栏 -->
      <header class="bg-white border-b border-slate-200 px-5 py-3.5 flex items-center gap-3 shrink-0">
        <button
          class="lg:hidden w-9 h-9 rounded-lg flex items-center justify-center text-gray-500 hover:bg-slate-100"
          @click="sidebarOpen = true"
        >
          <i class="fa fa-bars"></i>
        </button>

        <div class="min-w-0 flex-1">
          <div class="font-display font-bold text-ink truncate flex items-center gap-2">
            <span
              class="shrink-0 px-2.5 py-0.5 rounded-full text-[11px] font-semibold text-white"
              :class="
                mode === 'ai'
                  ? 'bg-gradient-to-r from-brand to-accent shadow-[0_4px_12px_-6px_rgba(59,130,246,0.6)]'
                  : 'bg-orange-500 shadow-[0_4px_12px_-6px_rgba(249,115,22,0.6)]'
              "
            >
              {{ mode === 'ai' ? 'AGENT · AI 写作' : '手写模式' }}
            </span>
            <span class="truncate">{{ mode === 'ai' ? (activeSession?.name || '新会话') : '未命名草稿' }}</span>
          </div>
        </div>

        <div class="hidden sm:flex items-center gap-2 text-xs text-gray-400 shrink-0">
          <span class="w-2 h-2 rounded-full bg-emerald-500 shadow-[0_0_6px_2px_rgba(16,185,129,0.45)]"></span>
          MiMo 流式对话已就绪
        </div>
      </header>

      <!-- ============ AI 对话区 ============ -->
      <template v-if="mode === 'ai'">
        <!-- 体验模式横幅（游客 / 非 mixl 登录） -->
        <div
          v-if="trial?.mode === 'trial'"
          class="px-3 sm:px-4 pt-3 shrink-0 animate-fade-up"
        >
          <div
            class="rounded-xl px-4 py-2.5 text-sm flex items-center gap-2.5 border"
            :class="
              trial.remaining > 0
                ? 'bg-amber-50/80 border-amber-200 text-amber-700'
                : 'bg-red-50 border-red-200 text-red-600'
            "
          >
            <i
              class="fa shrink-0"
              :class="trial.remaining > 0 ? 'fa-hourglass-half' : 'fa-hourglass-end'"
            ></i>
            <span v-if="trial.remaining > 0">
              体验模式 · 剩余
              <b class="font-semibold tabular-nums">{{ trial.remaining }}</b> / {{ trial.limit }} 轮
              <span class="hidden sm:inline">· 可聊天与查询文章，不可修改文章</span>
            </span>
            <span v-else class="font-medium">体验时间结束，请向 Mixl 申请体验时间或权限</span>
            <router-link
              to="/login"
              class="ml-auto shrink-0 py-1.5 text-brand hover:underline font-medium"
            >
              去登录
            </router-link>
          </div>
        </div>

        <div ref="chatBoxRef" class="flex-1 overflow-y-auto px-3 sm:px-4 py-6 chat-canvas">
          <div class="space-y-6">
            <!-- 欢迎卡 + 建议问题（无消息时展示） -->
            <div
              v-if="!messages.length"
              class="relative overflow-hidden bg-white card p-5 sm:p-6 animate-fade-up max-w-[720px]"
            >
              <!-- 角落光斑 -->
              <span class="absolute -right-14 -top-16 w-56 h-56 rounded-full bg-brand/8 pointer-events-none" aria-hidden="true"></span>
              <span class="absolute -left-12 -bottom-20 w-44 h-44 rounded-full bg-accent/8 pointer-events-none" aria-hidden="true"></span>

              <div class="relative">
                <p class="text-brand tracking-[0.4em] text-[11px] uppercase mb-2">Let's Create</p>
                <div class="flex items-center gap-3.5">
                  <!-- 与消息流一致的 AI 头像 -->
                  <div class="relative shrink-0">
                    <img
                      src="/agent-avatar.png"
                      alt="AI 助手"
                      class="w-12 h-12 rounded-full object-cover ring-2 ring-white shadow-[0_4px_14px_rgba(59,130,246,0.35)] border-2 border-brand/30"
                    />
                    <span
                      class="absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full bg-emerald-400 ring-2 ring-white shadow-sm"
                    ></span>
                  </div>
                  <div class="min-w-0">
                    <h3 class="font-display font-bold text-xl sm:text-2xl leading-snug text-ink">
                      {{ agentWelcome.title }}
                    </h3>
                    <p class="text-sm text-gray-600 leading-relaxed mt-1">
                      {{ agentWelcome.desc }}
                    </p>
                  </div>
                </div>
              </div>

              <!-- 建议问题：编辑部编号列表 -->
              <div class="relative mt-4 pt-4 border-t border-slate-100 space-y-2">
                <button
                  v-for="(q, i) in agentSuggestions"
                  :key="q"
                  class="group/q w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl border border-slate-100 hover:border-brand/30 hover:bg-brand/[0.03] transition-all text-left animate-fade-up"
                  :style="{ animationDelay: `${0.15 + i * 0.08}s` }"
                  @click="sendMessage(q)"
                >
                  <span
                    class="font-display font-bold text-[13px] text-brand/45 group-hover:text-brand transition-colors tabular-nums"
                  >
                    0{{ i + 1 }}
                  </span>
                  <span class="flex-1 text-sm text-gray-600 group-hover:text-ink transition-colors">
                    {{ q }}
                  </span>
                  <i
                    class="fa fa-arrow-right text-xs text-gray-300 transition-all group-hover:text-brand group-hover:translate-x-1.5"
                  ></i>
                </button>
              </div>
            </div>

            <!-- 消息流（流式占位消息 content 为空时不渲染，避免与加载点重复出现两个 AI） -->
            <ChatMessage
              v-for="m in messages"
              v-show="m.content"
              :key="m.id"
              :message="m"
            />

            <!-- AI 输入中 -->
            <div v-if="aiLoading" class="flex gap-3 animate-fade-up">
              <div class="relative shrink-0">
                <img
                  src="/agent-avatar.png"
                  alt="AI 助手"
                  class="w-10 h-10 rounded-full object-cover ring-2 ring-white shadow-[0_4px_14px_rgba(59,130,246,0.35)] border-2 border-brand/30"
                />
                <span
                  class="absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full bg-emerald-400 ring-2 ring-white shadow-sm"
                ></span>
              </div>
              <div
                class="bg-white border border-slate-200 rounded-2xl rounded-tl-sm px-5 py-4 shadow-sm flex items-center gap-1.5"
              >
                <span class="w-2 h-2 rounded-full bg-brand/60 animate-bounce" style="animation-delay: 0ms"></span>
                <span class="w-2 h-2 rounded-full bg-brand/60 animate-bounce" style="animation-delay: 150ms"></span>
                <span class="w-2 h-2 rounded-full bg-brand/60 animate-bounce" style="animation-delay: 300ms"></span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="px-3 sm:px-4 pb-5 pt-1 shrink-0 bg-slate-50/50">
          <div>
            <ChatInput
              :loading="aiLoading"
              :disabled="aiLoading"
              :no-upload="isGuest"
              @send="sendMessage"
            />
          </div>
        </div>
      </template>

      <!-- ============ 手写模式 ============ -->
      <template v-else>
        <div class="flex-1 overflow-y-auto px-4 sm:px-8 py-7">
          <div class="max-w-4xl mx-auto">
            <!-- 标题 -->
            <input
              v-model="draft.title"
              type="text"
              placeholder="文章标题…"
              class="w-full bg-transparent font-display text-3xl sm:text-4xl font-bold text-ink placeholder-gray-300 outline-none mb-4"
            />
            <div class="h-px bg-gradient-to-r from-brand/40 via-accent/30 to-transparent mb-7"></div>

            <!-- 正文 -->
            <textarea
              v-model="draft.content"
              placeholder="开始书写你的想法…&#10;&#10;支持手写记录技术笔记、读书思考与日常复盘；写完可保存草稿，发布功能待接入后端。"
              class="draft-paper w-full min-h-[380px] resize-none rounded-2xl border border-slate-200 px-7 py-[5px] text-[15px] text-gray-700 placeholder-gray-300 outline-none focus:border-brand/40 focus:shadow-[0_0_0_3px_rgba(59,130,246,0.08)] transition-all shadow-[0_2px_12px_rgba(15,23,42,0.04)]"
            ></textarea>
          </div>
        </div>

        <!-- 底部工具条 -->
        <div class="px-4 sm:px-8 pb-5 pt-1 shrink-0 bg-slate-50/50">
          <div class="max-w-4xl mx-auto bg-white card px-5 py-3.5 flex items-center gap-4">
            <div class="text-sm text-gray-500">
              <i class="fa fa-font mr-1.5 text-gray-400"></i>
              共 <span class="text-ink font-medium">{{ wordCount }}</span> 字
            </div>

            <transition
              enter-active-class="transition-all duration-300"
              leave-active-class="transition-all duration-300"
              enter-from-class="opacity-0 translate-y-1"
              enter-to-class="opacity-100 translate-y-0"
              leave-from-class="opacity-100"
              leave-to-class="opacity-0"
            >
              <div v-if="savedTip" class="text-sm text-emerald-600 flex items-center gap-1.5">
                <i class="fa fa-check-circle"></i>{{ savedTip }}
              </div>
            </transition>

            <div class="ml-auto flex gap-2">
              <button
                class="px-4 py-2 rounded-xl text-sm text-gray-500 border border-slate-200 hover:bg-slate-50 transition-all"
                @click="draft = { title: '', content: '' }"
              >
                清空
              </button>
              <button
                class="px-5 py-2 rounded-xl text-sm font-medium text-white transition-all"
                :class="
                  draft.title.trim() || draft.content.trim()
                    ? 'bg-gradient-to-r from-brand to-accent shadow-[0_6px_16px_-6px_rgba(59,130,246,0.5)] hover:-translate-y-0.5 active:scale-95'
                    : 'bg-slate-200 text-gray-400 cursor-not-allowed shadow-none'
                "
                :disabled="!draft.title.trim() && !draft.content.trim()"
                @click="saveDraft"
              >
                <i class="fa fa-save mr-1.5"></i>保存草稿
              </button>
            </div>
          </div>
        </div>
      </template>
    </section>
  </div>
</template>

<style scoped>
/* 聊天区场景：稿纸横线 + 双侧淡光斑（写作主题） */
.chat-canvas {
  background:
    radial-gradient(560px circle at 6% -5%, rgba(59, 130, 246, 0.055), transparent 62%),
    radial-gradient(520px circle at 102% 105%, rgba(6, 182, 214, 0.055), transparent 62%),
    repeating-linear-gradient(
      180deg,
      transparent 0 31px,
      rgba(148, 163, 184, 0.13) 31px 32px
    );
}

/* 手写稿纸：横线随文字滚动 */
.draft-paper {
  background-color: #fff;
  background-image: repeating-linear-gradient(
    180deg,
    transparent 0 29px,
    rgba(148, 163, 184, 0.22) 29px 30px
  );
  background-attachment: local;
  line-height: 30px;
}

/* 会话列表细滚动条 */
.session-scroll::-webkit-scrollbar {
  width: 6px;
}
.session-scroll::-webkit-scrollbar-track {
  background: transparent;
}
.session-scroll::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 999px;
}
.session-scroll::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}
</style>
