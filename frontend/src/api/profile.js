/** 个人资料接口（数据来自 sys_user 表） */
import { http } from './request'

/** 博主资料：name/intro/email/github/avatar 等 */
export function get() {
  return http.get('/profile')
}
