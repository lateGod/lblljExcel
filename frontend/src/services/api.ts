import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json'
  }
})

/* 登录功能已取消
// 请求拦截器 - 添加 JWT Token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器 - 处理 401 错误
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  register: (username: string, password: string, email: string) =>
    api.post('/auth/register', { username, password, email }),

  login: (username: string, password: string) =>
    api.post('/auth/login', { username, password }),

  getHello: () =>
    api.get('/hello')
}
*/

export const excelApi = {
  preview: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/excel/preview', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  uploadAndMerge: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/excel/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      responseType: 'blob'
    })
  }
}

export default api
