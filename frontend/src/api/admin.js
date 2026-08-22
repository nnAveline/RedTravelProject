import api from './client'

export function getAuthMe() {
  return api.get('/api/auth/me').then((res) => res.data)
}

export function listAdminLandmarks(page = 0, size = 20) {
  return api.get('/api/admin/landmarks', { params: { page, size } }).then((res) => res.data)
}

export function getAdminLandmark(id) {
  return api.get(`/api/admin/landmarks/${id}`).then((res) => res.data)
}

export function createAdminLandmark(body) {
  return api.post('/api/admin/landmarks', body).then((res) => res.data)
}

export function updateAdminLandmark(id, body) {
  return api.put(`/api/admin/landmarks/${id}`, body).then((res) => res.data)
}

export function disableAdminLandmark(id) {
  return api.delete(`/api/admin/landmarks/${id}`).then((res) => res.data)
}

export function uploadLandmarkImage(id, file, cover = false) {
  const form = new FormData()
  form.append('file', file)
  form.append('cover', cover ? 'true' : 'false')
  return api.post(`/api/admin/landmarks/${id}/images`, form).then((res) => res.data)
}

export function reorderLandmarkImages(id, items) {
  return api.put(`/api/admin/landmarks/${id}/images/order`, items).then((res) => res.data)
}

export function deleteLandmarkImage(landmarkId, imageId) {
  return api.delete(`/api/admin/landmarks/${landmarkId}/images/${imageId}`).then((res) => res.data)
}

export function listAdminQuiz(page = 0, size = 20) {
  return api.get('/api/admin/quiz', { params: { page, size } }).then((res) => res.data)
}

export function getAdminQuiz(id) {
  return api.get(`/api/admin/quiz/${id}`).then((res) => res.data)
}

export function createAdminQuiz(body) {
  return api.post('/api/admin/quiz', body).then((res) => res.data)
}

export function updateAdminQuiz(id, body) {
  return api.put(`/api/admin/quiz/${id}`, body).then((res) => res.data)
}

export function disableAdminQuiz(id) {
  return api.delete(`/api/admin/quiz/${id}`).then((res) => res.data)
}

export function listAdminHistory(page = 0, size = 100) {
  return api.get('/api/admin/history', { params: { page, size } }).then((res) => res.data)
}

export function getAdminHistory(id) {
  return api.get(`/api/admin/history/${id}`).then((res) => res.data)
}

export function createAdminHistory(body) {
  return api.post('/api/admin/history', body).then((res) => res.data)
}

export function updateAdminHistory(id, body) {
  return api.put(`/api/admin/history/${id}`, body).then((res) => res.data)
}

export function disableAdminHistory(id) {
  return api.delete(`/api/admin/history/${id}`).then((res) => res.data)
}

export function listAdminQa(page = 0, size = 20) {
  return api.get('/api/admin/qa', { params: { page, size } }).then((res) => res.data)
}

export function getAdminQa(id) {
  return api.get(`/api/admin/qa/${id}`).then((res) => res.data)
}

export function createAdminQa(body) {
  return api.post('/api/admin/qa', body).then((res) => res.data)
}

export function updateAdminQa(id, body) {
  return api.put(`/api/admin/qa/${id}`, body).then((res) => res.data)
}

export function disableAdminQa(id) {
  return api.delete(`/api/admin/qa/${id}`).then((res) => res.data)
}

export function importLandmarks() {
  return api.post('/api/admin/import/landmarks').then((res) => res.data)
}

export function importQuiz() {
  return api.post('/api/admin/import/quiz').then((res) => res.data)
}

export function exportLandmarks() {
  return api.get('/api/admin/export/landmarks').then((res) => res.data)
}

export function exportQuiz() {
  return api.get('/api/admin/export/quiz').then((res) => res.data)
}

export function getProjectName() {
  return api.get('/api/config/project-name').then((res) => res.data)
}

/** 管理员统计 */
export function getAdminStats() {
  return api.get('/api/admin/stats').then((res) => res.data)
}

/** 管理员删除评价 */
export function deleteAdminReview(id) {
  return api.delete(`/api/admin/reviews/${id}`).then((res) => res.data)
}

export function updateProjectName(name) {
  return api.put('/api/admin/config/project-name', { projectName: name }).then((res) => res.data)
}
