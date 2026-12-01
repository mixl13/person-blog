import { createRouter, createWebHistory } from 'vue-router'
import { nextTick } from 'vue'
import DefaultLayout from '@/layouts/DefaultLayout.vue'
// 静态引入：AGENT 页切换零异步加载延迟
import WorkspaceView from '@/views/WorkspaceView.vue'
import { articles } from '@/mock'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { title: '登录' },
    },
    {
      path: '/',
      component: DefaultLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: () => import('@/views/HomeView.vue'),
          meta: { title: '首页' },
        },
        {
          path: 'articles',
          name: 'articles',
          component: () => import('@/views/ArticleView.vue'),
          meta: { title: '文章' },
        },
        {
          path: 'articles/:id',
          name: 'article-detail',
          component: () => import('@/views/ArticleDetailView.vue'),
          meta: { title: '文章' },
        },
        {
          path: 'archive',
          name: 'archive',
          component: () => import('@/views/ArchiveView.vue'),
          meta: { title: '归档' },
        },
        {
          path: 'plans',
          name: 'plans',
          component: () => import('@/views/PlanView.vue'),
          meta: { title: '计划' },
        },
        {
          path: 'about',
          name: 'about',
          component: () => import('@/views/AboutView.vue'),
          meta: { title: '成长' },
        },
        {
          path: 'rag',
          name: 'rag',
          component: () => import('@/views/RagView.vue'),
          meta: { title: '知识库' },
        },
        {
          path: 'works',
          name: 'works',
          component: () => import('@/views/WorksView.vue'),
          meta: { title: '作品' },
        },
        {
          path: 'workspace',
          name: 'workspace',
          component: WorkspaceView,
          meta: { title: 'AGENT' },
        },
      ],
    },
  ],
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    // AGENT 页为固定视口，无需滚动
    if (to.name === 'workspace') return false
    return { top: 0 }
  },
})

// —— View Transitions API：浏览器级平滑导航过渡 ——
// 旧/新页面交叉淡化，掩盖 AGENT 固定视口的高度跳变；
// 不支持的浏览器自动回退到 Vue <transition>。
function prefersReducedMotion() {
  return (
    typeof window !== 'undefined' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )
}

router.beforeResolve((to, from) => {
  // 首次加载、同页导航、不支持或用户减弱动效时：走默认流程
  if (!from.name) return
  if (to.fullPath === from.fullPath) return
  if (typeof document === 'undefined' || !document.startViewTransition) return
  if (prefersReducedMotion()) return

  return new Promise((resolve) => {
    let released = false
    const release = () => {
      if (!released) {
        released = true
        resolve()
      }
    }
    try {
      const vt = document.startViewTransition(async () => {
        // 放行导航 → 路由更新、组件替换
        release()
        // 等待 Vue 完成 DOM 提交（双保险）
        await nextTick()
        await nextTick()
      })
      // transition 失败时也放行，避免导航卡死
      vt.finished.catch(release)
    } catch {
      release()
    }
  })
})

router.afterEach((to) => {
  let title = to.meta.title
  // 详情页用文章标题
  if (to.name === 'article-detail') {
    const art = articles.find((a) => a.id === Number(to.params.id))
    title = art ? art.title : '文章'
  }
  document.title = title ? `${title} - Mixl的博客` : 'Mixl的博客'
})

export default router
