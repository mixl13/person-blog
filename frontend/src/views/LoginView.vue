<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuth } from '@/store/auth'
import { ApiError } from '@/api/request'

const router = useRouter()
const route = useRoute()
const { login } = useAuth()

const username = ref('')
const password = ref('')
const errorMsg = ref('')
const loading = ref(false)

async function onSubmit() {
  errorMsg.value = ''
  if (!username.value.trim()) {
    errorMsg.value = '请输入用户名'
    return
  }
  if (!password.value) {
    errorMsg.value = '请输入密码'
    return
  }

  loading.value = true
  try {
    await login(username.value.trim(), password.value)
    // 登录成功 → 回跳（默认首页）
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e) {
    errorMsg.value =
      e instanceof ApiError ? e.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-white flex items-center justify-center px-4 relative overflow-hidden">
    <!-- 背景装饰 -->
    <div class="pointer-events-none absolute inset-0" aria-hidden="true">
      <div class="decor-circle w-[320px] h-[320px] bg-brand/10 -left-[120px] -bottom-[80px]"></div>
      <div class="decor-circle w-[260px] h-[260px] bg-accent/10 -right-[80px] -top-[80px]"></div>
      <div class="decor-circle w-[40px] h-[40px] bg-violet-400/20 right-[22%] top-[18%]"></div>
      <div class="decor-circle w-[28px] h-[28px] bg-orange-400/25 left-[24%] bottom-[16%]"></div>
    </div>

    <div class="relative z-10 w-full max-w-md animate-fade-up">
      <!-- 站点标识 -->
      <router-link to="/" class="flex items-center justify-center gap-2.5 mb-8 group">
        <span
          class="w-11 h-11 rounded-2xl bg-gradient-to-br from-brand to-accent flex items-center justify-center text-white shadow-[0_6px_18px_rgba(59,130,246,0.35)] group-hover:-translate-y-0.5 transition-transform"
        >
          <i class="fa fa-home"></i>
        </span>
        <span class="font-display font-bold text-2xl text-ink">Mixl的博客</span>
      </router-link>

      <!-- 登录卡片 -->
      <div
        class="bg-white rounded-2xl border border-slate-200 shadow-[0_8px_32px_rgba(15,23,42,0.08)] p-8"
      >
        <h1 class="font-display font-bold text-2xl text-ink">欢迎回来</h1>
        <p class="text-sm text-gray-500 mt-1.5">请登录你的账号继续</p>

        <!-- 错误提示 -->
        <transition
          enter-active-class="transition-all duration-200"
          leave-active-class="transition-all duration-200"
          enter-from-class="opacity-0 -translate-y-1"
          enter-to-class="opacity-100 translate-y-0"
          leave-from-class="opacity-100"
          leave-to-class="opacity-0"
        >
          <div
            v-if="errorMsg"
            class="mt-5 px-4 py-3 rounded-xl bg-red-50 border border-red-200 text-sm text-red-600 flex items-center gap-2"
          >
            <i class="fa fa-exclamation-circle"></i>{{ errorMsg }}
          </div>
        </transition>

        <form class="mt-6 space-y-4" @submit.prevent="onSubmit">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1.5">用户名</label>
            <div class="relative">
              <i
                class="fa fa-user absolute left-4 top-1/2 -translate-y-1/2 text-gray-400 text-sm"
              ></i>
              <input
                v-model="username"
                type="text"
                autocomplete="username"
                placeholder="请输入用户名"
                class="w-full pl-11 pr-4 py-3 rounded-xl border border-slate-200 text-[15px] text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.12)] transition-all bg-slate-50/50 focus:bg-white"
              />
            </div>
          </div>

          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1.5">密码</label>
            <div class="relative">
              <i
                class="fa fa-lock absolute left-4 top-1/2 -translate-y-1/2 text-gray-400 text-sm"
              ></i>
              <input
                v-model="password"
                type="password"
                autocomplete="current-password"
                placeholder="请输入密码"
                class="w-full pl-11 pr-4 py-3 rounded-xl border border-slate-200 text-[15px] text-ink placeholder-gray-400 outline-none focus:border-brand focus:shadow-[0_0_0_3px_rgba(59,130,246,0.12)] transition-all bg-slate-50/50 focus:bg-white"
              />
            </div>
          </div>

          <button
            type="submit"
            class="w-full py-3 rounded-xl bg-brand text-white text-[15px] font-medium shadow-[0_6px_20px_rgba(59,130,246,0.35)] hover:bg-blue-600 hover:-translate-y-0.5 active:scale-[0.98] transition-all disabled:opacity-60 disabled:cursor-not-allowed disabled:hover:translate-y-0"
            :disabled="loading"
          >
            <i v-if="loading" class="fa fa-circle-o-notch fa-spin mr-2"></i>
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </form>

        <div class="mt-6 pt-5 border-t border-slate-100 text-center text-xs text-gray-400">
          仅限博主登录 · 注册功能暂未开放
        </div>
      </div>

      <p class="text-center text-sm text-gray-500 mt-6">
        <router-link to="/" class="inline-block py-2 hover:text-brand transition-colors">
          <i class="fa fa-angle-left mr-1"></i>返回首页
        </router-link>
      </p>
    </div>
  </div>
</template>
