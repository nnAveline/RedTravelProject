/**
 * 定制路线 API（部分后端待实现）
 * 当前路线列表与保存使用 localStorage；一键生成、持久化见 docs/API.md 与 docs/FEATURE-QUIZ-AND-ROUTE-PLAN.md
 */
import api from './client'

/**
 * 获取当前用户的已保存路线列表
 * 后端已实现: GET /api/routes/list
 */
export function getRoutesList() {
  return api.get('/api/routes/list').then((res) => res.data)
}

/**
 * 保存或更新路线
 * 后端已实现: POST /api/routes/save
 * @param {object} payload 路线数据 { name, landmarkIds, startDate?, endDate?, days? }
 */
export function saveRoute(payload) {
  return api.post('/api/routes/save', payload).then((res) => res.data)
}

/**
 * 删除路线
 * 后端已实现: DELETE /api/routes/:id
 */
export function deleteRouteById(id) {
  return api.delete(`/api/routes/${id}`)
}

/**
 * 获取指定 ID 的路线详情
 * @param {number|string} id 路线 ID
 */
export function getRouteById(id) {
  return api.get(`/api/routes/${id}`).then((res) => res.data)
}

/**
 * 一键生成行程
 * @param {object} params { landmarkIds, startDate, endDate, locale?, preference? }
 */
export function generateRoute(params) {
  // 为这个耗时接口单独设置 60 秒超时
  return api.post('/api/routes/generate', params, { timeout: 60000 }).then((res) => res.data)

}
