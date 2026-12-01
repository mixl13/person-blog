/** 计划相关接口（无删除） */
import { http } from './request'

/** 计划列表：status 筛选 / limit 预览 */
export function list(params) {
  return http.get('/plans', params)
}

/** 新建计划 */
export function create(data) {
  return http.post('/plans', data)
}

/** 更新计划（含进度） */
export function update(id, data) {
  return http.put(`/plans/${id}`, data)
}
