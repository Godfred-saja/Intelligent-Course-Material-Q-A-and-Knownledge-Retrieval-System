import axios from 'axios'

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'
const TOKEN_KEY = 'courselens.token'

const http = axios.create({
  baseURL: API_BASE,
  timeout: 45000,
  headers: {
    Accept: 'application/json',
  },
})

http.interceptors.request.use((config) => {
  const token = sessionStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status
    const url = error.config?.url || ''
    const isAuthBootstrap = url.includes('/auth/login') || url.includes('/auth/me')

    if (status === 401 && !isAuthBootstrap) {
      window.dispatchEvent(new Event('courselens:unauthorized'))
    }
    return Promise.reject(error)
  },
)

export { API_BASE, TOKEN_KEY }
export default http
