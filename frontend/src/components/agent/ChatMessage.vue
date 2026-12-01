<script setup>
import { computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import UserAvatar from '@/components/UserAvatar.vue'
import { profile } from '@/mock'

const props = defineProps({
  message: {
    type: Object,
    required: true, // { id, role: 'ai' | 'user', content, time, files?, streaming? }
  },
})

marked.setOptions({ gfm: true, breaks: true })

/** AI 消息按 Markdown 渲染（DOMPurify 防 XSS）；用户消息保持纯文本 */
const renderedHtml = computed(() => {
  if (props.message.role !== 'ai' || !props.message.content) return ''
  let html = DOMPurify.sanitize(marked.parse(props.message.content))
  if (props.message.streaming) {
    html += '<span class="type-cursor">▍</span>'
  }
  return html
})
</script>

<template>
  <div
    class="flex gap-3 animate-fade-up"
    :class="message.role === 'user' ? 'flex-row-reverse' : 'flex-row'"
  >
    <!-- 头像 -->
    <!-- AI：原型头像 -->
    <div v-if="message.role === 'ai'" class="relative shrink-0">
      <img
        src="/agent-avatar.png"
        alt="AI 助手"
        class="w-10 h-10 rounded-full object-cover ring-2 ring-white shadow-[0_4px_14px_rgba(59,130,246,0.35)] border-2 border-brand/30"
      />
      <!-- 在线点 -->
      <span
        class="absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full bg-emerald-400 ring-2 ring-white shadow-sm"
      ></span>
    </div>

    <!-- 用户：统一头像组件 -->
    <div v-else class="shrink-0">
      <UserAvatar :size="40" />
    </div>

    <!-- 气泡 -->
    <div class="max-w-[90%] sm:max-w-[80%] min-w-0">
      <!-- AI 署名行 -->
      <div
        v-if="message.role === 'ai'"
        class="flex items-center gap-1.5 mb-1.5 px-1.5 text-[11px] text-gray-400 tracking-wide"
      >
        <span class="w-1.5 h-1.5 rounded-full bg-gradient-to-r from-brand to-accent"></span>
        MiMo · AI 写作助手
      </div>

      <div
        class="relative rounded-2xl px-5 py-3.5 text-[15px] leading-relaxed transition-all duration-300"
        :class="
          message.role === 'ai'
            ? 'pl-6 bg-white border border-slate-200/80 text-gray-700 rounded-tl-sm shadow-card hover:shadow-[0_10px_28px_-16px_rgba(15,23,42,0.18)] hover:-translate-y-0.5'
            : 'bg-slate-100 border border-slate-200/80 text-gray-700 rounded-tr-sm shadow-sm whitespace-pre-wrap break-words'
        "
      >
        <!-- AI 气泡左侧渐变发丝线 -->
        <span
          v-if="message.role === 'ai'"
          class="absolute left-2 top-3.5 bottom-3.5 w-[3px] rounded-full bg-gradient-to-b from-brand to-accent"
          aria-hidden="true"
        ></span>

        <!-- AI：Markdown 渲染 -->
        <div v-if="message.role === 'ai'" class="chat-md" v-html="renderedHtml"></div>
        <!-- 用户：纯文本 -->
        <template v-else>{{ message.content }}</template>

        <!-- 附件：可点击打开 OSS 文件 -->
        <div v-if="message.files && message.files.length" class="flex flex-wrap gap-1.5 mt-2.5">
          <a
            v-for="f in message.files"
            :key="f.name"
            :href="f.url || undefined"
            :target="f.url ? '_blank' : undefined"
            :rel="f.url ? 'noopener' : undefined"
            class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg border text-xs transition-colors"
            :class="
              message.role === 'ai'
                ? 'bg-slate-50 border-slate-200 text-gray-600 hover:border-brand/40 hover:text-brand'
                : 'bg-white border-slate-200 text-gray-600 hover:border-brand/40 hover:text-brand'
            "
            :title="f.url ? '打开附件' : '附件未上传成功'"
          >
            <i class="fa fa-paperclip text-[11px]"></i>
            <span class="max-w-[160px] truncate">{{ f.name }}</span>
            <i v-if="f.url" class="fa fa-external-link text-[10px] opacity-60"></i>
          </a>
        </div>
      </div>
      <div
        class="text-[11px] text-gray-400 mt-1.5 px-1"
        :class="message.role === 'user' ? 'text-right' : 'text-left'"
      >
        {{ message.role === 'user' ? profile.name + ' · ' : '' }}{{ message.time }}
      </div>
    </div>
  </div>
</template>

<!-- 非 scoped：Markdown 渲染内容（v-html）无组件 scope 属性，样式须全局生效 -->
<style>
.chat-md {
  font-size: 15px;
  line-height: 1.75;
  color: #374151;
  word-break: break-word;
}
.chat-md > *:first-child {
  margin-top: 0 !important;
}
.chat-md > *:last-child {
  margin-bottom: 0 !important;
}
.chat-md p {
  margin: 0.55em 0;
}
.chat-md h1,
.chat-md h2,
.chat-md h3,
.chat-md h4 {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', 'Kaiti SC', STKaiti, KaiTi, serif;
  font-weight: 700;
  color: #0f172a;
  margin: 1em 0 0.5em;
  line-height: 1.4;
}
.chat-md h1 {
  font-size: 1.3em;
}
.chat-md h2 {
  font-size: 1.18em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid #eef2f7;
}
.chat-md h3 {
  font-size: 1.06em;
}
.chat-md h4 {
  font-size: 1em;
}
.chat-md strong {
  color: #0f172a;
  font-weight: 700;
}
.chat-md a {
  color: #2563eb;
  text-decoration: underline;
  text-underline-offset: 2px;
}
.chat-md ul,
.chat-md ol {
  margin: 0.55em 0;
  padding-left: 1.5em;
}
.chat-md ul {
  list-style: disc;
}
.chat-md ol {
  list-style: decimal;
}
.chat-md li {
  margin: 0.28em 0;
}
.chat-md li::marker {
  color: #3b82f6;
}
.chat-md blockquote {
  margin: 0.7em 0;
  padding: 0.55em 0.9em;
  background: rgba(59, 130, 246, 0.05);
  border-left: 3px solid #3b82f6;
  border-radius: 0 10px 10px 0;
  color: #64748b;
}
.chat-md code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 0.88em;
  background: #f1f5f9;
  color: #e11d48;
  padding: 0.12em 0.4em;
  border-radius: 5px;
  border: 1px solid #e2e8f0;
}
.chat-md pre {
  margin: 0.7em 0;
  padding: 0.85em 1em;
  background: #0f172a;
  border-radius: 12px;
  overflow-x: auto;
}
.chat-md pre code {
  background: transparent;
  border: 0;
  color: #e2e8f0;
  padding: 0;
  font-size: 13px;
  line-height: 1.65;
}
.chat-md hr {
  margin: 1em 0;
  border: 0;
  height: 1px;
  background: linear-gradient(90deg, rgba(59, 130, 246, 0.35), transparent);
}
.chat-md table {
  margin: 0.7em 0;
  border-collapse: collapse;
  font-size: 13.5px;
  width: 100%;
  overflow: hidden;
  border-radius: 10px;
}
.chat-md th,
.chat-md td {
  border: 1px solid #e2e8f0;
  padding: 0.45em 0.75em;
  text-align: left;
}
.chat-md th {
  background: #f8fafc;
  color: #0f172a;
  font-weight: 600;
}
.chat-md img {
  max-width: 100%;
  border-radius: 10px;
}

/* 流式打字光标（v-html 注入，非 scoped） */
.chat-md .type-cursor {
  display: inline-block;
  margin-left: 1px;
  color: #3b82f6;
  font-weight: 700;
  animation: chat-cursor-blink 0.9s step-end infinite;
}
@keyframes chat-cursor-blink {
  50% {
    opacity: 0;
  }
}
</style>
