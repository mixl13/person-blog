/**
 * AGENT 对话接口层
 * - 会话 CRUD：走统一 request（自动带 Token、解析 Result）
 * - 流式对话：fetch + ReadableStream 手动解析 SSE（POST 需带 Token，EventSource 不支持）
 *   事件协议：delta {text} 逐字 / done {sessionId,messageId,time} / error {message}
 */
import { request } from './request'

// ==================== 会话 CRUD ====================

/**
 * 体验状态（游客可调）：{ mode: 'owner'|'trial', remaining, limit }
 * owner=博主（无限）；trial=体验模式（remaining 剩余轮次，-1 不展示）
 */
export function getTrial() {
  return request('/agent/trial')
}

/** 会话列表 */
export function listSessions() {
  return request('/agent/sessions')
}

/** 新建会话 */
export function createSession(name) {
  return request('/agent/sessions', { method: 'POST', body: name ? { name } : {} })
}

/** 删除会话 */
export function deleteSession(id) {
  return request(`/agent/sessions/${id}`, { method: 'DELETE' })
}

/** 会话重命名 */
export function renameSession(id, name) {
  return request(`/agent/sessions/${id}`, { method: 'PUT', body: { name } })
}

/** 会话消息列表（分页，正序） */
export function loadMessages(id, page = 1, size = 50) {
  return request(`/agent/sessions/${id}/messages`, { params: { page, size } })
}

/** 上传附件到 OSS，返回 { name, url, key, size, ext } */
export function uploadFile(file) {
  const fd = new FormData()
  fd.append('file', file)
  return request('/agent/upload', { method: 'POST', body: fd })
}

// ==================== 流式对话 ====================

/**
 * 发送消息并流式接收回复
 * @param {{sessionId?: number, message: string, files?: {name:string,url:string}[]}} payload
 * @param {{onDelta?: (text:string)=>void, onDone?: (data:object)=>void, onError?: (msg:string)=>void}} handlers
 */
export async function chatStream(payload, { onDelta, onDone, onError } = {}) {
  const token = localStorage.getItem('blog_token') || ''

  let res
  try {
    res = await fetch('/api/agent/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({
        sessionId: payload.sessionId ?? null,
        message: payload.message ?? '',
        files: payload.files ?? [],
      }),
    })
  } catch {
    onError?.('网络异常，请检查服务是否已启动')
    return
  }

  // 401：登录失效
  if (res.status === 401) {
    localStorage.removeItem('blog_token')
    localStorage.removeItem('blog_user')
    window.dispatchEvent(new Event('auth-expired'))
    onError?.('登录已过期，请重新登录')
    return
  }

  const contentType = res.headers.get('content-type') || ''

  // 业务错误：HTTP 200 + Result JSON（未进 SSE）
  if (!contentType.includes('text/event-stream')) {
    const data = await res.json().catch(() => ({ code: 500, message: '响应解析失败' }))
    onError?.(data.message || '请求失败')
    return
  }

  // 解析 SSE 流
  const reader = res.body.getReader()
  const decoder = new TextDecoder()
  let buf = ''

  const handleBlock = (block) => {
    let event = 'message'
    let data = ''
    for (const line of block.split('\n')) {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) data += line.slice(5).trim()
    }
    if (!data) return
    let payload = data
    try {
      payload = JSON.parse(data)
    } catch {
      // 非 JSON：按纯文本处理
    }
    if (event === 'delta') {
      onDelta?.(typeof payload === 'object' && payload !== null ? payload.text ?? '' : payload)
    } else if (event === 'done') {
      onDone?.(typeof payload === 'object' ? payload : {})
    } else if (event === 'error') {
      onError?.(typeof payload === 'object' ? payload.message : '生成失败')
    }
  }

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buf += decoder.decode(value, { stream: true })
      let idx
      while ((idx = buf.indexOf('\n\n')) !== -1) {
        handleBlock(buf.slice(0, idx))
        buf = buf.slice(idx + 2)
      }
    }
    if (buf.trim()) handleBlock(buf)
  } catch {
    onError?.('连接中断，请重试')
  }
}
