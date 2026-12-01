<script setup>
/**
 * 统一用户头像组件
 * 头像地址前端写死（暂不依赖登录态/后端），全站所有用户头像位置共用此组件，保证一致。
 */
const AVATAR_URL = 'https://picsum.photos/id/1005/200/200'

defineProps({
  /** 直径 px */
  size: { type: Number, default: 40 },
  /** 白色描边 */
  border: { type: Boolean, default: true },
})
</script>

<template>
  <span
    class="inline-flex shrink-0 rounded-full overflow-hidden"
    :class="border ? 'border-2 border-white shadow-sm' : ''"
    :style="{ width: size + 'px', height: size + 'px' }"
  >
    <img :src="AVATAR_URL" alt="头像" class="w-full h-full object-cover" />
  </span>
</template>
