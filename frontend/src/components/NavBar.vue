<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from '@/store/auth'
import UserAvatar from '@/components/UserAvatar.vue'

const router = useRouter()
const { isLoggedIn, nickname, state, logout } = useAuth()

const menuOpen = ref(false)       // 移动端导航
const userMenuOpen = ref(false)   // 用户下拉菜单

const navLinks = [
  { to: '/', label: '首页' },
  { to: '/articles', label: '文章' },
  { to: '/works', label: '作品' },
  { to: '/archive', label: '归档' },
  { to: '/plans', label: '计划' },
  { to: '/about', label: '成长' },
  { to: '/rag', label: '知识库' },
  { to: '/workspace', label: 'AGENT' },
]

function goLogin() {
  userMenuOpen.value = false
  router.push('/login')
}

async function onLogout() {
  userMenuOpen.value = false
  await logout()
  router.push('/login')
}
</script>

<template>
  <header class="glass-header sticky top-0 z-40">
    <div class="relative z-10 px-4 sm:px-6 py-4 flex items-center gap-3 sm:gap-8 max-w-7xl mx-auto">
      <!-- Logo -->
      <router-link to="/" class="flex items-center gap-2 p-1.5 -m-1.5 text-blue-600 shrink-0" @click="menuOpen = false">
        <i class="fa fa-home text-xl"></i>
        <span class="font-display font-bold text-lg text-ink hidden sm:inline">Mixl的博客</span>
      </router-link>

      <!-- 桌面端导航 -->
      <nav class="hidden md:flex items-center gap-1">
        <router-link
          v-for="link in navLinks"
          :key="link.to"
          :to="link.to"
          class="nav-link px-3 py-1.5 rounded-full text-gray-600 text-lg transition-all duration-200 hover:text-blue-600 hover:bg-slate-100"
        >
          {{ link.label }}
        </router-link>
      </nav>

      <!-- 右侧 -->
      <div class="ml-auto flex items-center gap-3 sm:gap-4">
        <!-- AGENT 快捷入口 -->
        <router-link
          to="/workspace"
          class="flex items-center p-1.5 -m-1.5 text-gray-600 hover:text-blue-600 transition-colors"
          title="AGENT"
        >
          <i class="fa fa-android text-xl"></i>
        </router-link>

        <!-- 未登录：点击去登录页 -->
        <button
          v-if="!isLoggedIn"
          class="flex items-center gap-2 group"
          title="登录"
          @click="goLogin"
        >
          <span
            class="w-10 h-10 rounded-full flex items-center justify-center transition-all group-hover:scale-105"
          >
            <UserAvatar :size="40" />
          </span>
          <span class="hidden sm:inline text-sm text-gray-500 group-hover:text-brand transition-colors">
            登录
          </span>
        </button>

        <!-- 已登录：头像 + 昵称 + 下拉菜单 -->
        <div v-else class="relative">
          <button
            class="flex items-center gap-2 rounded-full pl-1 pr-2 py-1 hover:bg-slate-100 transition-all"
            @click="userMenuOpen = !userMenuOpen"
          >
            <UserAvatar :size="36" />
            <span class="hidden sm:inline text-sm font-medium text-ink max-w-[90px] truncate">
              {{ nickname }}
            </span>
            <i class="fa fa-angle-down text-xs text-gray-400 hidden sm:inline"></i>
          </button>

          <!-- 下拉菜单 -->
          <transition
            enter-active-class="transition-all duration-200 ease-out"
            leave-active-class="transition-all duration-150 ease-in"
            enter-from-class="opacity-0 -translate-y-1"
            enter-to-class="opacity-100 translate-y-0"
            leave-from-class="opacity-100"
            leave-to-class="opacity-0 -translate-y-1"
          >
            <div
              v-if="userMenuOpen"
              class="absolute right-0 mt-2 w-44 bg-white rounded-xl border border-slate-200 shadow-[0_8px_28px_rgba(15,23,42,0.12)] overflow-hidden py-1.5"
            >
              <div class="px-4 py-2.5 border-b border-slate-100">
                <div class="text-sm font-medium text-ink truncate">{{ nickname }}</div>
                <div class="text-xs text-gray-400 mt-0.5">已登录</div>
              </div>
              <button
                class="w-full text-left px-4 py-2.5 text-sm text-gray-600 hover:bg-slate-50 transition-colors flex items-center gap-2"
                @click="onLogout"
              >
                <i class="fa fa-sign-out text-gray-400"></i>退出登录
              </button>
            </div>
          </transition>
        </div>

        <!-- 移动端菜单按钮 -->
        <button
          class="md:hidden text-gray-600 text-xl p-2 -m-1"
          aria-label="菜单"
          @click="menuOpen = !menuOpen"
        >
          <i :class="menuOpen ? 'fa fa-times' : 'fa fa-bars'"></i>
        </button>
      </div>
    </div>

    <!-- 移动端下拉菜单 -->
    <transition
      enter-active-class="transition-all duration-300 ease-out"
      leave-active-class="transition-all duration-200 ease-in"
      enter-from-class="opacity-0 -translate-y-2"
      enter-to-class="opacity-100 translate-y-0"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0 -translate-y-2"
    >
      <nav
        v-if="menuOpen"
        class="md:hidden px-4 pb-4 flex flex-col gap-1 border-t border-white/60 bg-bgMain/90 backdrop-blur-md"
      >
        <router-link
          v-for="link in navLinks"
          :key="link.to"
          :to="link.to"
          class="nav-link px-3 py-2.5 rounded-xl text-gray-600 text-base transition-all hover:bg-slate-100"
          @click="menuOpen = false"
        >
          {{ link.label }}
        </router-link>
      </nav>
    </transition>
  </header>
</template>

<style scoped>
/* 当前路由高亮：胶囊底 + 品牌色 */
.nav-link.router-link-exact-active {
  @apply text-blue-600 font-semibold bg-slate-100 shadow-sm;
}
</style>
