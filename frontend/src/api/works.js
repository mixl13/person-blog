/**
 * 作品画廊接口
 * - 列表公开；增删改与图片上传需 mixl 登录（后端 @OwnerOnly 校验）
 * - 新增/编辑入参：{ title, description, year, tags[], link, linkLabel, images[], sort }
 */
import { request } from './request'

/** 作品列表（公开） */
export function listWorks() {
  return request('/works')
}

/** 新增作品（仅 mixl） */
export function createWork(data) {
  return request('/works', { method: 'POST', body: data })
}

/** 修改作品（仅 mixl） */
export function updateWork(id, data) {
  return request(`/works/${id}`, { method: 'PUT', body: data })
}

/** 删除作品（仅 mixl，逻辑删除） */
export function deleteWork(id) {
  return request(`/works/${id}`, { method: 'DELETE' })
}

/** 作品图片上传 OSS（仅 mixl），返回 { name, url, key, ... } */
export function uploadWorkImage(file) {
  const fd = new FormData()
  fd.append('file', file)
  return request('/works/upload', { method: 'POST', body: fd })
}
