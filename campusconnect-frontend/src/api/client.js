import axios from 'axios'
import { getAuthToken } from '../context/AuthContext.jsx'

const rawBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
export const API_BASE_URL = rawBaseUrl.replace(/\/+$/, '')

let unauthorizedCallback = null

export function setUnauthorizedHandler(handler) {
  unauthorizedCallback = typeof handler === 'function' ? handler : null
}

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor: attach Authorization header if valid non-expired token exists, remove if not
apiClient.interceptors.request.use(
  (config) => {
    const token = getAuthToken()
    if (token) {
      if (config.headers?.set) {
        config.headers.set('Authorization', `Bearer ${token}`)
      } else {
        config.headers = config.headers || {}
        config.headers.Authorization = `Bearer ${token}`
      }
    } else if (config.headers) {
      if (config.headers.delete) {
        config.headers.delete('Authorization')
        config.headers.delete('authorization')
      }
      delete config.headers.Authorization
      delete config.headers.authorization
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Response interceptor: clear client auth state on 401 for protected endpoints
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    const requestUrl = error?.config?.url || ''
    const isAuthEndpoint =
      requestUrl.includes('/login') || requestUrl.includes('/register')

    if (status === 401 && !isAuthEndpoint && unauthorizedCallback) {
      unauthorizedCallback()
    }
    return Promise.reject(error)
  }
)

export default apiClient
