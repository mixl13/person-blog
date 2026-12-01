<script setup>
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import WorkEditor from '@/components/WorkEditor.vue'
import * as worksApi from '@/api/works'
import { getTrial } from '@/api/agent'

/**
 * 作品集 · 浅色画廊
 * - 网格：多个浅色小画框，框下是作品介绍与时间
 * - 点击小画框：FLIP 动画飞向页面中心，展开为质感大画框
 * - 大画框：米白外框 + 白卡纸 + 铭牌；画作以滑动+淡入淡出切换
 * - 数据：优先接口（work 表），接口不可用时回退内置数据
 * - 管理：mixl 登录（后端 trial.mode=owner）才显示增删改，后端 @OwnerOnly 二次校验
 */
const DEFAULT_WORKS = [
  {
    id: 'blog',
    title: 'Mixl 的博客',
    desc: '个人博客全栈项目：Spring Boot + Vue3，涵盖文章归档、3D 螺旋书架、计划系统与 AGENT 智能写作台，从 0 到 1 持续打磨。',
    year: '2026',
    tags: ['Spring Boot', 'Vue3', 'MyBatis-Plus', 'Redis'],
    link: 'https://github.com/mixl13',
    linkLabel: '源码',
    images: ['/works/blog-1.jpg', '/works/blog-2.jpg'],
  },
  {
    id: 'rag',
    title: 'RAG 知识库',
    desc: '基于 OSS 语料的检索增强问答系统：文档管理、向量化与语义检索（建设中）。',
    year: '2026',
    tags: ['Spring AI', '向量检索', 'OSS'],
    link: '',
    linkLabel: '建设中',
    images: ['/works/rag-1.jpg', '/works/rag-2.jpg'],
  },
  {
    id: 'agent',
    title: 'AGENT 写作台',
    desc: '流式 AI 对话 + 工具调用：文章管理、时间工具、体验权限体系与 20 轮对话配额。',
    year: '2026',
    tags: ['Spring AI', 'SSE', 'Tool Calling'],
    link: '',
    linkLabel: '站内功能',
    images: ['/works/agent-1.jpg', '/works/agent-2.jpg'],
  },
  {
    id: 'shelf',
    title: '螺旋书架',
    desc: '纯 CSS 3D 归档书架：转塔入场、书籍依次落位、拖拽惯性旋转，把归档页变成可玩的场景。',
    year: '2026',
    tags: ['CSS 3D', 'Vue', '动画'],
    link: '',
    linkLabel: '站内页面',
    images: ['/works/shelf-1.jpg', '/works/shelf-2.jpg'],
  },
  {
    id: 'lock',
    title: '分布式锁实验场',
    desc: '从 Redis 单机锁到 Redisson 源码级实战的技术文章系列与示例代码库。',
    year: '2025',
    tags: ['Redis', 'Redisson', '并发'],
    link: '',
    linkLabel: '文章系列',
    images: ['/works/lock-1.jpg', '/works/lock-2.jpg'],
  },
]

const works = ref([...DEFAULT_WORKS])
const isOwner = ref(false)

const pad2 = (n) => String(n).padStart(2, '0')

/** 后端实体 → 前端视图模型 */
function fromApi(w) {
  let images = []
  try {
    images = JSON.parse(w.images || '[]')
  } catch {
    images = []
  }
  return {
    id: w.id,
    title: w.title || '',
    desc: w.description || '',
    year: w.year || '',
    tags: w.tags ? String(w.tags).split(',').filter(Boolean) : [],
    link: w.link || '',
    linkLabel: w.linkLabel || '',
    images,
    sort: w.sort ?? 0,
  }
}

/** 拉取作品列表；接口不可用（表未建 / 后端未起）时保留内置数据 */
async function loadWorks() {
  try {
    const list = await worksApi.listWorks()
    if (Array.isArray(list) && list.length) {
      works.value = list.map(fromApi)
    }
  } catch {
    // 静默回退内置数据
  }
}

/** 是否 mixl：服务端 trial.mode=owner 为准，本地用户名兜底 */
async function loadOwner() {
  try {
    const t = await getTrial()
    isOwner.value = t?.mode === 'owner'
  } catch {
    isOwner.value = false
  }
  if (!isOwner.value) {
    try {
      const u = JSON.parse(localStorage.getItem('blog_user') || 'null')
      if (u?.username === 'mixl') isOwner.value = true
    } catch {
      /* 忽略 */
    }
  }
}

// ———— 增删改（入口仅 mixl 可见，后端 @OwnerOnly 校验身份） ————
const editorShow = ref(false)
const editing = ref(null)

function openCreate() {
  editing.value = null
  editorShow.value = true
}

function openEdit(w, e) {
  e.stopPropagation()
  if (!w.id && w.id !== 0) return
  editing.value = w
  editorShow.value = true
}

async function removeWork(w, e) {
  e.stopPropagation()
  if (!w.id && w.id !== 0) {
    alert('内置演示数据不可删除（接口未连接）')
    return
  }
  if (!confirm(`确认删除「${w.title}」？`)) return
  try {
    await worksApi.deleteWork(w.id)
    await loadWorks()
  } catch (err) {
    alert(err.message || '删除失败')
  }
}

async function onSaved() {
  editorShow.value = false
  await loadWorks()
}

// ———— 聚焦画框 ————
const current = ref(null)
const frameEl = ref(null)
const showContent = ref(false) // 铭牌与框外信息的显现
const artIdx = ref(0)
const slideDir = ref(1) // 1 向左滑出（下一张）/ -1 反向
const reduced = ref(false)

let srcRect = null
let flyTimer = null
let autoTimer = null

const curImgs = computed(() => current.value?.images ?? [])

/** FLIP 飞入：先无过渡地落到源位置（First），恢复过渡后再飞向中心（Last） */
function flyTransform(el, dx, dy, s) {
  el.style.transition = 'none'
  el.style.transform = `translate(${dx}px, ${dy}px) scale(${s})`
  // 强制重排，确保 First 在本帧被绘制
  void el.offsetHeight
  requestAnimationFrame(() => {
    el.style.transition = '' // 回落到 CSS 的 transform 过渡
    el.style.transform = 'translate(0px, 0px) scale(1)'
  })
}

function openWork(w, e) {
  if (current.value) return
  reduced.value = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  // 源：被点击的小画框（画作区）
  const box = e.currentTarget.querySelector('.mini__box')
  srcRect = box.getBoundingClientRect()

  current.value = w
  artIdx.value = 0
  slideDir.value = 1
  showContent.value = false
  document.body.style.overflow = 'hidden'

  nextTick(() => {
    const el = frameEl.value
    if (!el) return
    const dst = el.getBoundingClientRect()

    const dx = srcRect.left + srcRect.width / 2 - (dst.left + dst.width / 2)
    const dy = srcRect.top + srcRect.height / 2 - (dst.top + dst.height / 2)
    const s = srcRect.width / dst.width

    if (reduced.value) {
      el.style.transform = ''
      showContent.value = true
    } else {
      flyTransform(el, dx, dy, s)
      flyTimer = setTimeout(() => {
        showContent.value = true
      }, 480)
    }

    // 自动轮播画作
    clearInterval(autoTimer)
    autoTimer = setInterval(() => stepArt(1), 3000)
  })
}

function closeWork() {
  if (!current.value) return
  clearInterval(autoTimer)
  showContent.value = false

  const finish = () => {
    current.value = null
    document.body.style.overflow = ''
  }

  const el = frameEl.value
  if (reduced.value || !srcRect || !el) {
    finish()
    return
  }

  // FLIP 反向：飞回源画框（直接写样式，单次变更由 CSS transition 接管）
  const dst = el.getBoundingClientRect()
  const dx = srcRect.left + srcRect.width / 2 - (dst.left + dst.width / 2)
  const dy = srcRect.top + srcRect.height / 2 - (dst.top + dst.height / 2)
  const s = srcRect.width / dst.width
  el.style.transform = `translate(${dx}px, ${dy}px) scale(${s})`
  flyTimer = setTimeout(finish, 560)
}

function stepArt(delta) {
  const n = curImgs.value.length
  if (n < 2) return
  slideDir.value = delta
  artIdx.value = (artIdx.value + delta + n) % n
  // 手动切换后重置自动轮播节奏
  clearInterval(autoTimer)
  autoTimer = setInterval(() => stepArt(1), 3000)
}

function onKey(e) {
  if (!current.value) return
  if (e.key === 'Escape') closeWork()
  if (e.key === 'ArrowRight') stepArt(1)
  if (e.key === 'ArrowLeft') stepArt(-1)
}

onMounted(() => {
  window.addEventListener('keydown', onKey)
  loadWorks()
  loadOwner()
})
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  clearTimeout(flyTimer)
  clearInterval(autoTimer)
  document.body.style.overflow = ''
})
</script>

<template>
  <div class="-mt-4 lg:-mt-6">
    <!-- 页头（保留发光能量立方） -->
    <PageHeader
      eyebrow="Works · 画廊"
      title="个人作品"
      desc="亲手构建的项目与实验——挂在墙上的每一幅，都值得走近细看。"
      header-class="mb-8"
    >
      <template #right>
        <div class="cube-stage hidden sm:block" aria-hidden="true">
          <span class="cube-shadow"></span>
          <div class="cube-float">
            <div class="cube">
              <span class="cube__face cube__face--front"></span>
              <span class="cube__face cube__face--back"></span>
              <span class="cube__face cube__face--right"></span>
              <span class="cube__face cube__face--left"></span>
              <span class="cube__face cube__face--top"></span>
              <span class="cube__face cube__face--bottom"></span>
            </div>
          </div>
        </div>
      </template>
    </PageHeader>

    <!-- 管理工具条（仅 mixl 显示；后端 @OwnerOnly 二次校验） -->
    <div v-if="isOwner" class="gallery-tools">
      <button class="gallery-tools__add" @click="openCreate">
        <i class="fa fa-plus mr-1.5"></i>新增作品
      </button>
      <span class="gallery-tools__hint">
        <i class="fa fa-shield mr-1.5"></i>管理模式 · 仅 Mixl 可增删改
      </span>
    </div>

    <!-- ============ 小画框网格 ============ -->
    <section class="gallery-grid">
      <div
        v-for="(w, i) in works"
        :key="w.id"
        class="mini"
        role="button"
        tabindex="0"
        :style="{ animationDelay: `${0.1 + i * 0.09}s` }"
        :aria-label="`放大查看：${w.title}`"
        @click="openWork(w, $event)"
        @keydown.enter="openWork(w, $event)"
      >
        <!-- 浅色小画框 -->
        <span class="mini__box">
          <span class="mini__mat">
            <img :src="w.images?.[0] || ''" :alt="w.title" loading="lazy" />
          </span>
          <span class="mini__no" aria-hidden="true">{{ pad2(i + 1) }}</span>

          <!-- 源码/外链入口（有地址才显示） -->
          <a
            v-if="w.link"
            :href="w.link"
            target="_blank"
            rel="noopener"
            class="mini__link"
            :title="w.linkLabel || '打开链接'"
            @click.stop
          >
            <i class="fa fa-external-link"></i>
          </a>

          <!-- 管理角标（仅 mixl，hover 浮现） -->
          <span v-if="isOwner" class="mini__ops">
            <span
              class="mini__op mini__op--edit"
              title="编辑"
              role="button"
              tabindex="0"
              @click.stop="openEdit(w, $event)"
              @keydown.enter.stop="openEdit(w, $event)"
            >
              <i class="fa fa-pencil"></i>
            </span>
            <span
              class="mini__op mini__op--del"
              title="删除"
              role="button"
              tabindex="0"
              @click.stop="removeWork(w, $event)"
              @keydown.enter.stop="removeWork(w, $event)"
            >
              <i class="fa fa-trash-o"></i>
            </span>
          </span>
        </span>

        <!-- 框下：作品介绍 + 时间 -->
        <span class="mini__caption">
          <span class="mini__row">
            <span class="mini__title">{{ w.title }}</span>
            <span class="mini__time">{{ w.year }}</span>
          </span>
          <span class="mini__desc">{{ w.desc }}</span>
        </span>
      </div>
    </section>

    <p class="text-center text-xs text-gray-400 mt-10 animate-fade-up" style="animation-delay: 0.6s">
      <i class="fa fa-picture-o mr-1.5 text-brand/70"></i>
      点击画框走近看 · 更多作品在路上
    </p>

    <!-- ============ 中心大画框（聚焦层） ============ -->
    <Teleport to="body">
      <transition name="lightbox">
        <div v-if="current" class="lightbox" @click.self="closeWork">
          <button class="lightbox__close" title="关闭 (ESC)" @click="closeWork">
            <i class="fa fa-times"></i>
          </button>

          <div class="lightbox__stage">
            <!-- 质感大画框（浅色调） -->
            <div
              ref="frameEl"
              class="gallery-frame"
            >
              <!-- 白卡纸 -->
              <div class="gallery-mat">
                <!-- 画作区：滑动 + 淡化切换 -->
                <div class="artwork">
                  <transition :name="slideDir > 0 ? 'art-next' : 'art-prev'" mode="out-in">
                    <img
                      :key="artIdx"
                      :src="curImgs[artIdx]"
                      :alt="current.title"
                      class="artwork__img"
                    />
                  </transition>

                  <button
                    v-if="curImgs.length > 1"
                    class="artwork__nav artwork__nav--prev"
                    aria-label="上一幅"
                    @click.stop="stepArt(-1)"
                  >
                    <i class="fa fa-chevron-left"></i>
                  </button>
                  <button
                    v-if="curImgs.length > 1"
                    class="artwork__nav artwork__nav--next"
                    aria-label="下一幅"
                    @click.stop="stepArt(1)"
                  >
                    <i class="fa fa-chevron-right"></i>
                  </button>
                </div>

                <!-- 画框铭牌 -->
                <div class="plaque" :class="{ on: showContent }">
                  <span class="plaque__title">{{ current.title }}</span>
                  <span class="plaque__sep" aria-hidden="true">·</span>
                  <span class="plaque__year">{{ current.year }}</span>
                </div>
              </div>
            </div>

            <!-- 框外信息 -->
            <div class="gallery-caption" :class="{ on: showContent }">
              <!-- 画作指示点 -->
              <div v-if="curImgs.length > 1" class="dots">
                <button
                  v-for="(img, di) in curImgs"
                  :key="img"
                  class="dots__d"
                  :class="{ on: di === artIdx }"
                  :aria-label="`第 ${di + 1} 幅`"
                  @click="di !== artIdx && stepArt(di > artIdx ? 1 : -1)"
                ></button>
              </div>

              <p class="gallery-caption__desc">{{ current.desc }}</p>

              <div class="gallery-caption__foot">
                <div class="gallery-caption__tags">
                  <span v-for="t in current.tags" :key="t" class="tag">{{ t }}</span>
                </div>
                <a
                  v-if="current.link"
                  :href="current.link"
                  target="_blank"
                  rel="noopener"
                  class="gallery-link"
                >
                  <i class="fa fa-external-link mr-1.5"></i>{{ current.linkLabel }}
                </a>
                <span v-else class="gallery-status">
                  <i class="fa fa-hourglass-half mr-1.5"></i>{{ current.linkLabel }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </transition>
    </Teleport>

    <!-- 新增 / 编辑弹窗（仅 mixl 入口可见） -->
    <WorkEditor
      :show="editorShow"
      :work="editing"
      @close="editorShow = false"
      @saved="onSaved"
    />
  </div>
</template>

<style scoped>
/* ================= 管理工具条（仅 mixl） ================= */
.gallery-tools {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  max-width: 980px;
  margin: 0 auto 20px;
  animation: mini-in 0.6s ease 0.05s both;
}
.gallery-tools__add {
  display: inline-flex;
  align-items: center;
  padding: 10px 22px;
  border-radius: 999px;
  border: 0;
  font-size: 13.5px;
  letter-spacing: 0.08em;
  color: #fff;
  background: linear-gradient(90deg, #3b82f6, #06b6d4);
  box-shadow: 0 8px 22px -10px rgba(59, 130, 246, 0.8);
  cursor: pointer;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}
.gallery-tools__add:hover {
  transform: translateY(-2px);
  box-shadow: 0 14px 28px -10px rgba(59, 130, 246, 0.9);
}
.gallery-tools__hint {
  font-size: 11.5px;
  letter-spacing: 0.1em;
  color: #94a3b8;
}

/* ================= 小画框网格 ================= */
.gallery-grid {
  display: grid;
  grid-template-columns: repeat(1, 1fr);
  gap: 34px 26px;
  max-width: 980px;
  margin: 0 auto;
}
@media (min-width: 640px) {
  .gallery-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (min-width: 1024px) {
  .gallery-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

.mini {
  display: block;
  padding: 0;
  border: 0;
  background: none;
  text-align: left;
  cursor: pointer;
  animation: mini-in 0.7s cubic-bezier(0.22, 1, 0.36, 1) both;
  -webkit-tap-highlight-color: transparent;
}
@keyframes mini-in {
  from { opacity: 0; transform: translateY(22px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 浅色小画框 */
.mini__box {
  position: relative;
  display: block;
  padding: 9px 9px 9px;
  background: linear-gradient(158deg, #faf8f3 0%, #f1ede4 100%);
  border: 1px solid #e3ddd1;
  border-radius: 6px;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 10px 24px -14px rgba(15, 23, 42, 0.28);
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.4s ease, border-color 0.4s ease;
}
.mini__mat {
  display: block;
  padding: 7px;
  background: #ffffff;
  border: 1px solid #eeebe4;
  border-radius: 3px;
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.02);
  overflow: hidden;
}
.mini__mat img {
  display: block;
  width: 100%;
  aspect-ratio: 16 / 10;
  object-fit: cover;
  object-position: top center;
  border-radius: 2px;
  background: #f6f5f2;
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1), filter 0.4s ease;
}
.mini__no {
  position: absolute;
  top: 15px;
  left: 15px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgba(255, 255, 255, 0.92);
  background: rgba(15, 23, 42, 0.44);
  border: 1px solid rgba(255, 255, 255, 0.35);
  padding: 2px 8px;
  border-radius: 999px;
  backdrop-filter: blur(3px);
  pointer-events: none;
}

/* 源码/外链入口：画框右下角圆钮（有 link 才渲染） */
.mini__link {
  position: absolute;
  right: 14px;
  bottom: 14px;
  z-index: 4;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(255, 255, 255, 0.7);
  color: #475569;
  font-size: 13px;
  box-shadow: 0 4px 12px -5px rgba(15, 23, 42, 0.45);
  backdrop-filter: blur(3px);
  transition: all 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}
.mini__link:hover {
  background: #3b82f6;
  border-color: #3b82f6;
  color: #fff;
  transform: translateY(-3px);
  box-shadow: 0 8px 18px -6px rgba(59, 130, 246, 0.6);
}

/* ———— 管理角标：仅 mixl，hover 画框时浮现 ———— */
.mini__ops {
  position: absolute;
  top: 13px;
  right: 13px;
  z-index: 5;
  display: flex;
  gap: 6px;
  opacity: 0;
  visibility: hidden;
  transform: translateY(-4px);
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.mini:hover .mini__ops,
.mini:focus-within .mini__ops {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}
/* 触屏无 hover：管理角标常显，保证移动端可点 */
@media (hover: none) {
  .mini__ops {
    opacity: 1;
    visibility: visible;
    transform: none;
  }
}
.mini__op {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.55);
  background: rgba(255, 255, 255, 0.92);
  color: #475569;
  font-size: 11.5px;
  cursor: pointer;
  box-shadow: 0 3px 10px -4px rgba(15, 23, 42, 0.4);
  transition: all 0.2s ease;
  backdrop-filter: blur(3px);
}
.mini__op:hover {
  transform: scale(1.1);
}
.mini__op--edit:hover {
  color: #2563eb;
  border-color: rgba(59, 130, 246, 0.6);
}
.mini__op--del:hover {
  color: #dc2626;
  border-color: rgba(239, 68, 68, 0.6);
}
.mini:hover .mini__box,
.mini:focus-visible .mini__box {
  transform: translateY(-6px);
  border-color: rgba(59, 130, 246, 0.4);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    0 2px 4px rgba(15, 23, 42, 0.06),
    0 24px 40px -18px rgba(15, 23, 42, 0.4),
    0 0 0 3px rgba(59, 130, 246, 0.1);
}
.mini:hover .mini__mat img,
.mini:focus-visible .mini__mat img {
  transform: scale(1.045);
  filter: brightness(1.03);
}
.mini:focus-visible {
  outline: none;
}

/* 框下说明 */
.mini__caption {
  display: block;
  padding: 13px 4px 0;
}
.mini__row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}
.mini__title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-weight: 700;
  font-size: 17px;
  color: #1e293b;
  letter-spacing: 0.02em;
  transition: color 0.3s ease;
}
.mini:hover .mini__title {
  color: #1d4ed8;
}
.mini__time {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 11.5px;
  letter-spacing: 0.14em;
  color: #94a3b8;
  flex-shrink: 0;
}
.mini__desc {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  overflow: hidden;
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.75;
  color: #64748b;
}

/* ================= 聚焦层 ================= */
.lightbox {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 56px 16px 40px;
  overflow-y: auto;
  background: rgba(246, 248, 251, 0.78);
  backdrop-filter: blur(14px) saturate(1.1);
  -webkit-backdrop-filter: blur(14px) saturate(1.1);
}
.lightbox__close {
  position: fixed;
  top: 18px;
  right: 18px;
  z-index: 3;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid #e2e0da;
  background: rgba(255, 255, 255, 0.85);
  color: #64748b;
  font-size: 15px;
  cursor: pointer;
  box-shadow: 0 4px 14px -6px rgba(15, 23, 42, 0.2);
  transition: all 0.3s ease;
}
.lightbox__close:hover {
  color: #0f172a;
  transform: rotate(90deg);
  border-color: rgba(59, 130, 246, 0.45);
}
.lightbox__stage {
  width: min(980px, 100%);
  margin: auto;
}

/* ———— 大画框：米白外框 + 线脚 ———— */
.gallery-frame {
  position: relative;
  padding: 26px 26px 22px;
  background: linear-gradient(158deg, #f8f5ef 0%, #efebe1 46%, #f4f1ea 100%);
  border: 1px solid #ddd6c8;
  border-radius: 9px;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    inset 0 -3px 8px rgba(130, 118, 95, 0.07),
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 28px 56px -20px rgba(15, 23, 42, 0.32),
    0 70px 110px -50px rgba(15, 23, 42, 0.4);
  /* FLIP 飞行 */
  transform-origin: center center;
  transition: transform 0.68s cubic-bezier(0.65, 0, 0.3, 1);
  will-change: transform;
}
/* 外框上的细线脚（画框线） */
.gallery-frame::before {
  content: '';
  position: absolute;
  inset: 7px;
  border: 1px solid rgba(146, 134, 110, 0.32);
  border-radius: 5px;
  pointer-events: none;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.55);
}

/* 白卡纸（matting） */
.gallery-mat {
  position: relative;
  background: #ffffff;
  border-radius: 4px;
  padding: 18px 18px 16px;
  box-shadow:
    inset 0 0 0 1px #edeae3,
    0 1px 3px rgba(15, 23, 42, 0.08),
    0 0 0 1px rgba(255, 255, 255, 0.7);
}

/* 画作区：更高的视口占比 */
.artwork {
  position: relative;
  height: clamp(320px, 60vh, 620px);
  background: #f7f6f3;
  overflow: hidden;
  box-shadow:
    inset 0 0 0 1px rgba(15, 23, 42, 0.08),
    inset 0 3px 10px rgba(15, 23, 42, 0.08);
}
.artwork__img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #f7f6f3;
}

/* 画作切换：滑动 + 淡化 */
.art-next-enter-active,
.art-next-leave-active,
.art-prev-enter-active,
.art-prev-leave-active {
  transition:
    opacity 0.5s ease,
    transform 0.55s cubic-bezier(0.22, 1, 0.36, 1);
}
.art-next-leave-to {
  opacity: 0;
  transform: translateX(-42px) scale(0.985);
}
.art-next-enter-from {
  opacity: 0;
  transform: translateX(42px) scale(0.985);
}
.art-prev-leave-to {
  opacity: 0;
  transform: translateX(42px) scale(0.985);
}
.art-prev-enter-from {
  opacity: 0;
  transform: translateX(-42px) scale(0.985);
}

/* 画作切换钮 */
.artwork__nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 1px solid rgba(226, 232, 240, 0.9);
  background: rgba(255, 255, 255, 0.88);
  color: #64748b;
  font-size: 13px;
  cursor: pointer;
  opacity: 0;
  transition: all 0.3s ease;
  box-shadow: 0 4px 14px -6px rgba(15, 23, 42, 0.3);
}
.artwork:hover .artwork__nav,
.artwork__nav:focus-visible {
  opacity: 1;
}
.artwork__nav:hover {
  color: #1d4ed8;
  border-color: rgba(59, 130, 246, 0.5);
}
.artwork__nav--prev { left: 12px; }
.artwork__nav--next { right: 12px; }

/* 铭牌 */
.plaque {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  width: fit-content;
  margin: 13px auto 0;
  padding: 6px 20px;
  background: linear-gradient(#fdfdfb, #f4f2ec);
  border: 1px solid #ddd6c8;
  border-radius: 3px;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.9),
    0 1px 2px rgba(15, 23, 42, 0.08);
  opacity: 0;
  transform: translateY(6px);
  transition: opacity 0.55s ease 0.1s, transform 0.55s ease 0.1s;
}
.plaque.on {
  opacity: 1;
  transform: translateY(0);
}
.plaque__title {
  font-family: 'LXGW WenKai', 'LXGW WenKai Screen', serif;
  font-weight: 700;
  font-size: 14.5px;
  color: #292524;
  letter-spacing: 0.04em;
}
.plaque__sep {
  color: #c8c2b4;
}
.plaque__year {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 11.5px;
  letter-spacing: 0.16em;
  color: #8b8578;
}

/* 框外信息 */
.gallery-caption {
  margin-top: 22px;
  text-align: center;
  opacity: 0;
  transform: translateY(12px);
  transition: opacity 0.6s ease 0.15s, transform 0.6s ease 0.15s;
}
.gallery-caption.on {
  opacity: 1;
  transform: translateY(0);
}
.dots {
  display: flex;
  justify-content: center;
  gap: 9px;
  margin-bottom: 14px;
}
.dots__d {
  width: 8px;
  height: 8px;
  padding: 0;
  border-radius: 50%;
  border: 1px solid #b9b3a6;
  background: transparent;
  cursor: pointer;
  transition: all 0.3s ease;
}
.dots__d.on {
  background: #3b82f6;
  border-color: #3b82f6;
  transform: scale(1.2);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.18);
}
.gallery-caption__desc {
  max-width: 640px;
  margin: 0 auto;
  font-size: 14.5px;
  line-height: 1.9;
  color: #475569;
}
.gallery-caption__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 14px;
  margin-top: 16px;
}
.gallery-caption__tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}
.tag {
  padding: 4px 13px;
  border-radius: 999px;
  font-size: 11.5px;
  letter-spacing: 0.05em;
  color: #2563eb;
  background: rgba(59, 130, 246, 0.07);
  border: 1px solid rgba(59, 130, 246, 0.22);
}
.gallery-link {
  display: inline-flex;
  align-items: center;
  padding: 10px 26px;
  border-radius: 999px;
  font-size: 13.5px;
  letter-spacing: 0.1em;
  color: #fff;
  background: linear-gradient(90deg, #3b82f6, #06b6d4);
  box-shadow: 0 8px 22px -10px rgba(59, 130, 246, 0.7);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}
.gallery-link:hover {
  transform: translateY(-2px);
  box-shadow: 0 14px 28px -10px rgba(59, 130, 246, 0.8);
}
.gallery-status {
  display: inline-flex;
  align-items: center;
  padding: 9px 22px;
  border-radius: 999px;
  font-size: 12.5px;
  letter-spacing: 0.1em;
  color: #94a3b8;
  border: 1px dashed #cbd5e1;
}

/* 聚焦层进出场 */
.lightbox-enter-active { transition: opacity 0.4s ease; }
.lightbox-leave-active { transition: opacity 0.35s ease; }
.lightbox-enter-from,
.lightbox-leave-to { opacity: 0; }

/* ================= 页头立方体（保留原设计） ================= */
.cube-stage {
  position: relative;
  width: 84px;
  height: 84px;
  perspective: 640px;
  flex-shrink: 0;
  filter: drop-shadow(0 6px 16px rgba(59, 130, 246, 0.28))
    drop-shadow(0 0 10px rgba(139, 92, 246, 0.16));
}
.cube-shadow {
  position: absolute;
  left: 14%;
  right: 14%;
  bottom: -16px;
  height: 14px;
  border-radius: 50%;
  background: radial-gradient(ellipse at center, rgba(79, 70, 229, 0.42), rgba(59, 130, 246, 0.22) 55%, transparent 72%);
  filter: blur(5px);
  animation: cube-shadow 4s ease-in-out infinite;
}
@keyframes cube-shadow {
  0%, 100% { transform: scale(1); opacity: 0.85; }
  50% { transform: scale(0.72); opacity: 0.45; }
}
.cube-float {
  width: 100%;
  height: 100%;
  transform-style: preserve-3d;
  animation: cube-float 4s ease-in-out infinite;
}
@keyframes cube-float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-9px); }
}
.cube {
  position: relative;
  width: 100%;
  height: 100%;
  transform-style: preserve-3d;
  animation: cube-spin 14s linear infinite;
}
@keyframes cube-spin {
  0% { transform: rotateX(-20deg) rotateY(0deg); }
  50% { transform: rotateX(-34deg) rotateY(180deg); }
  100% { transform: rotateX(-20deg) rotateY(360deg); }
}
.cube__face {
  position: absolute;
  inset: 0;
  border-radius: 10px;
  border: 1px solid rgba(147, 197, 253, 0.75);
  background:
    linear-gradient(150deg, rgba(255, 255, 255, 0.32) 0%, rgba(255, 255, 255, 0.04) 38%, transparent 55%),
    linear-gradient(145deg, rgba(96, 165, 250, 0.42) 0%, rgba(6, 182, 214, 0.26) 52%, rgba(139, 92, 246, 0.2) 100%);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.55),
    inset 0 -14px 26px rgba(99, 102, 241, 0.16),
    0 0 16px rgba(59, 130, 246, 0.22),
    0 0 34px rgba(6, 182, 214, 0.12);
}
.cube__face--front {
  transform: translateZ(42px);
  background:
    linear-gradient(150deg, rgba(255, 255, 255, 0.36) 0%, rgba(255, 255, 255, 0.05) 40%, transparent 58%),
    linear-gradient(145deg, rgba(96, 165, 250, 0.48) 0%, rgba(34, 211, 238, 0.3) 55%, rgba(59, 130, 246, 0.24) 100%);
  border-color: rgba(165, 219, 254, 0.85);
}
.cube__face--top {
  transform: rotateX(90deg) translateZ(42px);
  background:
    linear-gradient(150deg, rgba(255, 255, 255, 0.5) 0%, rgba(255, 255, 255, 0.08) 45%, transparent 60%),
    linear-gradient(145deg, rgba(103, 232, 249, 0.55) 0%, rgba(45, 212, 191, 0.34) 55%, rgba(59, 130, 246, 0.26) 100%);
  border-color: rgba(186, 245, 255, 0.9);
}
.cube__face--right {
  transform: rotateY(90deg) translateZ(42px);
  background:
    linear-gradient(145deg, rgba(37, 99, 235, 0.36) 0%, rgba(79, 70, 229, 0.26) 60%, rgba(14, 116, 144, 0.18) 100%);
  border-color: rgba(129, 140, 248, 0.6);
  filter: brightness(0.8);
}
.cube__face--left {
  transform: rotateY(-90deg) translateZ(42px);
  background:
    linear-gradient(150deg, rgba(255, 255, 255, 0.2) 0%, transparent 40%),
    linear-gradient(145deg, rgba(129, 140, 248, 0.34) 0%, rgba(59, 130, 246, 0.24) 55%, rgba(6, 182, 214, 0.16) 100%);
  border-color: rgba(196, 181, 253, 0.6);
  filter: brightness(0.74);
}
.cube__face--bottom {
  transform: rotateX(-90deg) translateZ(42px);
  background: linear-gradient(145deg, rgba(67, 56, 202, 0.3), rgba(30, 64, 175, 0.2));
  border-color: rgba(129, 140, 248, 0.45);
  filter: brightness(0.55);
}
.cube__face--back {
  transform: rotateY(180deg) translateZ(42px);
  background: linear-gradient(145deg, rgba(30, 64, 175, 0.3), rgba(14, 116, 144, 0.2));
  filter: brightness(0.6);
}

/* ================= 无障碍：减弱动效 ================= */
@media (prefers-reduced-motion: reduce) {
  .mini,
  .cube,
  .cube-float,
  .cube-shadow {
    animation: none !important;
  }
  .mini {
    opacity: 1;
    transform: none;
  }
  .gallery-frame,
  .art-next-enter-active,
  .art-next-leave-active,
  .art-prev-enter-active,
  .art-prev-leave-active,
  .plaque,
  .gallery-caption,
  .lightbox-enter-active,
  .lightbox-leave-active {
    transition: none !important;
  }
}
</style>
