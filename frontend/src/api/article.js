/** 文章相关接口 */
import { http } from './request'

/** 文章列表（分页 + 搜索） */
export function list(params) {
  return http.get('/articles', params)
}

/** 最新文章 */
export function latest(limit = 3) {
  return http.get('/articles/latest', { limit })
}

/** 文章详情（含上下篇） */
export function detail(id) {
  return http.get(`/articles/${id}`)
}

/** 归档 */
export function archive() {
  return http.get('/articles/archive')
}

/** 发布文章 */
export function save(data) {
  return http.post('/articles', data)
}

/** 修改文章 */
export function update(id, data) {
  return http.put(`/articles/${id}`, data)
}

/** 删除文章 */
export function remove(id) {
  return http.del(`/articles/${id}`)
}
