/**
 * RAG 知识库接口层
 * - 文件列表：走统一 request（自动带 Token）
 * - 上传：复用 AGENT 的 OSS 上传接口（OSS 上传 + file_upload 登记）
 */
import { request } from './request'
import { uploadFile as agentUploadFile } from './agent'

/** 知识库已上传文件列表（仅博主） */
export function listFiles() {
  return request('/rag/files')
}

/** 重命名文件（仅博主，后缀不可变） */
export function renameFile(id, name) {
  return request(`/rag/files/${id}`, { method: 'PUT', body: { name } })
}

/** 删除文件（仅博主，OSS 对象 + 记录一并删除） */
export function deleteFile(id) {
  return request(`/rag/files/${id}`, { method: 'DELETE' })
}

/** 替换文件内容（仅博主，OSS 同 key 覆盖上传，后缀不可变） */
export function replaceFile(id, file) {
  const fd = new FormData()
  fd.append('file', file)
  return request(`/rag/files/${id}/content`, { method: 'PUT', body: fd })
}

/** OSS 对象存储列表（仅博主，直接列举 bucket，与数据库记录独立） */
export function listOssFiles(prefix) {
  return request('/rag/oss/files', { params: prefix ? { prefix } : {} })
}

/** 上传文件到 OSS，返回 { name, url, key, size, ext, id } */
export function uploadFile(file) {
  return agentUploadFile(file)
}
