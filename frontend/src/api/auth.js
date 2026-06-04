/**
 * 登录、注册、会话、登出（与后端 /api/login、register、getSession、logout 对接）
 */
import api from './client'

export function login(phone, password) {
  const params = new URLSearchParams()
  params.append('phone', phone)
  params.append('password', password)
  return api.post('/api/login', params, {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
  }).then((res) => res.data)
}

export function register(phone, password) {
  const params = new URLSearchParams()
  params.append('phone', phone)
  params.append('password', password)
  return api.post('/api/register', params, {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
  }).then((res) => res.data)
}

export function getSession() {
  return api.get('/api/getSession').then((res) => res.data)
}

export function logout() {
  return api.post('/api/logout').then((res) => res.data)
}

export function resetPassword(phone, password) {
  const params = new URLSearchParams()
  params.append('phone', phone)
  params.append('password', password)
  return api.post('/api/resetPassword', params, {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
  }).then((res) => res.data)
}
