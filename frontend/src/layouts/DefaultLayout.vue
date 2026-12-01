<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DecorCircles from '@/components/DecorCircles.vue'
import NavBar from '@/components/NavBar.vue'

const route = useRoute()
// AGENT 页：固定视口、隐藏页脚（仅对话区内部滚动）
const isAgent = computed(() => route.name === 'workspace')

// 是否使用浏览器 View Transitions（与 router 中的判断保持一致）
const useVT =
  typeof document !== 'undefined' &&
  'startViewTransition' in document &&
  !window.matchMedia('(prefers-reduced-motion: reduce)').matches
</script>

<template>
  <div class="relative min-h-screen overflow-x-hidden" :class="{ 'overflow-hidden': isAgent }">
    <DecorCircles />
    <NavBar />

    <main
      class="relative z-10 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8"
      :class="[
        // 无 VT 时才补间内边距；有 VT 时由浏览器交叉淡化接管，避免淡入后再抖一下
        !useVT && 'transition-[padding] duration-300 ease-out',
        isAgent ? 'py-4 h-[calc(100vh-72px)] overflow-hidden' : 'py-8 lg:py-10',
      ]"
    >
      <!-- 有 View Transitions：直接替换（由浏览器做交叉淡化）；无则回退 Vue 过渡 -->
      <router-view v-slot="{ Component, route: r }">
        <transition v-if="!useVT" name="page" mode="out-in">
          <component :is="Component" :key="r.path" />
        </transition>
        <component :is="Component" v-else :key="r.path" />
      </router-view>
    </main>

    <!-- 页脚：无 VT 时淡入淡出；有 VT 时由浏览器接管（见 CSS view-transition-name） -->
    <transition
      v-if="!useVT"
      enter-active-class="transition-all duration-300 ease-out"
      leave-active-class="transition-all duration-200 ease-in"
      enter-from-class="opacity-0"
      leave-to-class="opacity-0"
    >
      <footer
        v-if="!isAgent"
        class="relative z-10 site-footer pb-10 pt-4 text-center text-sm text-gray-500"
      >
        <span class="inline-flex items-center gap-2">
          <i class="fa fa-heart text-rose-500"></i>
          © 2026 Mixl的博客 · 记录与热爱
        </span>
      </footer>
    </transition>
    <footer
      v-else-if="!isAgent"
      class="relative z-10 site-footer pb-10 pt-4 text-center text-sm text-gray-500"
    >
      <span class="inline-flex items-center gap-2">
        <i class="fa fa-heart text-rose-500"></i>
        © 2026 Mixl的博客 · 记录与热爱
      </span>
    </footer>
  </div>
</template>
