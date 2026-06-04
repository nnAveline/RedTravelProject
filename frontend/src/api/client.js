import axios from 'axios'

const baseURL = '/travel'

export const api = axios.create({
  baseURL,
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true, // 登录后 session 随请求发送，答题积分、我的页面等需带 cookie
})

// 响应拦截器：统一处理登录失效
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // 发现 401 未登录，立即清理本地残留的“假”用户信息
      localStorage.removeItem('xjred_user')
      // 触发 storage 事件，让导航栏等组件感知到状态变化
      window.dispatchEvent(new Event('storage'))
      
      // 如果不是在登录页触发的，可以考虑跳转
      if (!window.location.hash.includes('/login') && !window.location.pathname.includes('/login')) {
        // 使用 window.location 跳转最彻底，或者在各组件内处理
        console.warn('Session expired, user data cleared.')
      }
    }
    return Promise.reject(error)
  }
)

export default api
