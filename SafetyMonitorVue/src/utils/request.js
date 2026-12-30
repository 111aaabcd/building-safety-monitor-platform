import axios from 'axios'
import { ElMessage } from 'element-plus'
import { mockAdapter } from '@/mock'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 20000,
  headers: { 'Content-Type': 'application/json;charset=UTF-8' },
  ...(USE_MOCK
    ? {
        adapter: async (config) => {
          const data = await mockAdapter(config)
          return { data, status: 200, statusText: 'OK', headers: {}, config, request: {} }
        }
      }
    : {})
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Admin-Token'] = token
  }
  return config
})

service.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error?.response?.status
    const message = error?.response?.data?.msg || error?.response?.data?.message || error?.message || '网络异常，请稍后重试'
    if (status === 401) {
      localStorage.removeItem('token')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    if (!error?.config?.silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export default service