/**
 * 登录态管理（轻量 reactive，不引入 pinia）
 * token / user 持久化到 localStorage
 */
import { reactive, computed } from 'vue'
import * as authApi from '@/api/auth'

const TOKEN_KEY = 'blog_token'
const USER_KEY = 'blog_user'

const state = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: safeParse(localStorage.getItem(USER_KEY)),
})

function safeParse(json) {
  try {
    return json ? JSON.parse(json) : null
  } catch {
    return null
  }
}

/** 监听 401 过期事件 */
window.addEventListener('auth-expired', () => {
  state.token = ''
  state.user = null
})

export function useAuth() {
  const isLoggedIn = computed(() => !!state.token)
  const nickname = computed(() => state.user?.nickname || state.user?.username || '')

  /** 登录：调后端校验并持久化 */
  async function login(username, password) {
    const data = await authApi.login(username, password)
    state.token = data.token
    state.user = data.user
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(data.user))
    return data
  }

  /** 退出：调后端注销并清理本地 */
  async function logout() {
    try {
      await authApi.logout()
    } catch {
      // 后端失败也清理本地
    }
    state.token = ''
    state.user = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  /** 仅清理本地（401 时） */
  function clear() {
    state.token = ''
    state.user = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { state, isLoggedIn, nickname, login, logout, clear }
}
