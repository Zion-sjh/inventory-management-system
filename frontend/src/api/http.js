import axios from 'axios'

const http = axios.create({ baseURL: '/api', timeout: 10000, withCredentials: true })
let csrf
let pending
let generation = 0
let sessionExpired = () => {}

export function clearCsrf() {
  generation++
  csrf = pending = undefined
}

export function onSessionExpired(handler) {
  sessionExpired = handler
}

export async function csrfToken() {
  if (csrf) return csrf
  if (!pending) {
    const version = generation
    pending = http.get('/auth/csrf', { quiet401: true }).then(token => {
      if (version === generation) csrf = token
      return token
    }).finally(() => {
      if (version === generation) pending = undefined
    })
  }
  return pending
}

http.interceptors.request.use(async config => {
  if (['post', 'put', 'patch', 'delete'].includes(config.method)) {
    const { headerName, token } = await csrfToken()
    config.headers.set(headerName, token)
  }
  return config
})

export class ApiError extends Error {
  constructor(message, status, code) {
    super(message)
    this.status = status
    this.code = code
  }
}

http.interceptors.response.use(response => {
  const envelope = response.data
  if (typeof envelope?.code === 'number' && envelope.code >= 200 && envelope.code < 300) return envelope.data
  if (response.config.url === '/health' && envelope?.status) return envelope
  throw new ApiError('服务器返回了无法识别的数据', response.status)
}, error => {
  if (error instanceof ApiError) return Promise.reject(error)
  const status = error.response?.status
  const { message, error: code } = error.response?.data || {}
  if (status === 401 && code !== 'INVALID_CREDENTIALS' && !error.config?.quiet401) {
    clearCsrf()
    sessionExpired()
  }
  let detail = typeof message === 'string' && code ? message : status ? '请求失败，请稍后重试' : '网络连接失败，请检查服务是否运行'
  if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') detail = '请求超时，请稍后重试'
  if (code === 'CSRF_INVALID') {
    clearCsrf()
    detail = '安全令牌已失效，请手动重试。'
  } else if (status === 403 && !code) {
    detail = '权限不足'
  }
  return Promise.reject(new ApiError(detail, status, code))
})

export default http
