import axios from 'axios'
import { useAuthStore } from '../stores/auth'
import { createNotifiedError, showErrorDialog } from '../utils/error-feedback'

// const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api'
const baseURL = '/api'

export const http = axios.create({
  baseURL,
  timeout: 200000,
})

type ApiErrorPayload = {
  code?: number | string
  msg?: string
  message?: string
}

function pickServerMessage(payload?: ApiErrorPayload): string | undefined {
  const message = payload?.message
  if (typeof message === 'string' && message.trim()) {
    return message.trim()
  }
  const msg = payload?.msg
  if (typeof msg === 'string' && msg.trim()) {
    return msg.trim()
  }
  return undefined
}

function handleUnauthorized(): void {
  const authStore = useAuthStore()
  authStore.logout()
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
}

http.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  const storedToken = authStore.token.trim()
  if (storedToken) {
    const pureToken = storedToken.startsWith('Bearer ')
      ? storedToken.slice('Bearer '.length).trim()
      : storedToken
    const bearerToken = storedToken.startsWith('Bearer ') ? storedToken : `Bearer ${storedToken}`

    config.headers = config.headers ?? {}
    config.headers.satoken = pureToken
    config.headers.Authorization = bearerToken
    config.headers.token = pureToken
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const responseData = response.data as ApiErrorPayload | undefined
    const businessCode = Number(responseData?.code ?? 0)
    if (businessCode === 401) {
      handleUnauthorized()
      const serverMessage = pickServerMessage(responseData) ?? '登录状态已失效，请重新登录'
      showErrorDialog(serverMessage, '认证失败')
      return Promise.reject(createNotifiedError(serverMessage))
    }
    return response
  },
  (error) => {
    if (axios.isCancel(error)) {
      return Promise.reject(error)
    }

    const responseData = error.response?.data as ApiErrorPayload | undefined
    const statusCode = Number(error.response?.status ?? responseData?.code ?? 0)

    if (statusCode === 401) {
      handleUnauthorized()
    }

    const serverMessage = pickServerMessage(responseData)
    const finalMessage =
      serverMessage ??
      (statusCode === 401
        ? '登录状态已失效，请重新登录'
        : error.code === 'ECONNABORTED'
          ? '请求超时，请稍后重试'
          : error.response
            ? error.message ?? '请求失败，请稍后重试'
            : '网络连接失败，请检查后端服务是否启动')

    showErrorDialog(finalMessage, statusCode === 401 ? '认证失败' : '请求失败')
    return Promise.reject(createNotifiedError(finalMessage))
  },
)
