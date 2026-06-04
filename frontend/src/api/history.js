import api from './client'

/**
 * @param {string} [locale] 语言 zh|en|ug
 */
export function getHistoryEvents(locale) {
  const params = locale ? { locale } : {}
  return api.get('/api/history/events', { params }).then((res) => res.data)
}
