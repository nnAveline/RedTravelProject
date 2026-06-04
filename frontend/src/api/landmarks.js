import api from './client'

/**
 * @param {string} [locale] 语言 zh|en|ug，与 i18n 一致
 */
export function getLandmarksList(locale) {
  const params = locale ? { locale } : {}
  return api.get('/api/landmarks', { params }).then((res) => res.data)
}

/**
 * @param {string} id 地标 id
 * @param {string} [locale] 语言 zh|en|ug
 */
export function getLandmarkDetail(id, locale) {
  const params = locale ? { locale } : {}
  return api.get(`/api/landmarks/${id}`, { params }).then((res) => res.data)
}

/** 获取某地标的评价列表 */
export function getReviews(landmarkId) {
  return api.get(`/api/reviews/${landmarkId}`).then((res) => res.data)
}

/** 提交评价 */
export function submitReview(landmarkId, rating, content) {
  return api.post('/api/reviews', { landmarkId, rating, content }).then((res) => res.data)
}
