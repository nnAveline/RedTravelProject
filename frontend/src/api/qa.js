import api from './client'

/**
 * @param {string} [keyword] - 搜索关键词，空则返回全部
 * @param {string} [locale] - 语言代码 zh|en|ug，与 i18n 一致
 */
export function getQaList(keyword, locale) {
  const params = {}
  if (keyword) params.q = keyword
  if (locale) params.locale = locale
  return api.get('/api/qa', { params }).then((res) => res.data)
}

export function askMascot(question, locale) {
  return api.post('/api/mascot/ask', { question, locale }).then((res) => res.data)
}
