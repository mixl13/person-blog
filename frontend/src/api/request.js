/**
 * 统一请求封装：/api 前缀、自动带 Token、统一解析 Result 结构
 */

const BASE = '/api'

export class ApiError extends Error {
  constructor(code, message) {
    super(message)
    this.code = code
  }
}

function getToken() {
  return localStorage.getItem('blog_token') || ''
}

/** 清除登录态（401 时调用） */
function clearAuth() {
  localStorage.removeItem('blog_token')
  localStorage.removeItem('blog_user')
  window.dispatchEvent(new Event('auth-expired'))
}

export async function request(path, options = {}) {
  const { method = 'GET', body, params, headers = {} } = options

  let url = BASE + path
  if (params) {
    const qs = new URLSearchParams(
      Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''),
    ).toString()
    if (qs) url += `?${qs}`
  }

  const finalHeaders = { ...headers }
  const token = getToken()
  if (token) finalHeaders['Authorization'] = `Bearer ${token}`

  let payload
  if (body instanceof FormData) {
    payload = body
  } else if (body !== undefined) {
    payload = JSON.stringify(body)
    finalHeaders['Content-Type'] = 'application/json'
  }

  let res
  try {
    res = await fetch(url, {
      method,
      headers: finalHeaders,
      body: payload,
    })
  } catch {
    throw new ApiError(500, '网络异常，请检查服务是否已启动')
  }

  if (res.status === 401) {
    clearAuth()
    throw new ApiError(401, '登录已过期，请重新登录')
  }

  const data = await res.json().catch(() => ({ code: 500, message: '响应解析失败' }))
  if (data.code !== 200) {
    throw new ApiError(data.code, data.message || '请求失败')
  }
  return data.data
}

export const http = {
  get: (path, params) => request(path, { method: 'GET', params }),
  post: (path, body) => request(path, { method: 'POST', body }),
  put: (path, body) => request(path, { method: 'PUT', body }),
  del: (path) => request(path, { method: 'DELETE' }),
}
