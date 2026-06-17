import axios from 'axios'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/travel'

export const api = axios.create({
  baseURL,
  timeout: 10000,
  withCredentials: true,
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('xjred_user')
      window.dispatchEvent(new Event('storage'))

      if (!window.location.hash.includes('/login') && !window.location.pathname.includes('/login')) {
        console.warn('Session expired, user data cleared.')
      }
    }
    return Promise.reject(error)
  }
)

export default api
