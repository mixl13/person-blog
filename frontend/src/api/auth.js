/** 认证相关接口 */
import { http } from './request'

/** 登录 */
export function login(username, password) {
  return http.post('/auth/login', { username, password })
}

/** 退出登录 */
export function logout() {
  return http.post('/auth/logout')
}
