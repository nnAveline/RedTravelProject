/**
 * 知识问答 - 答题与积分 API（对应后端待实现）
 * 规则：未登录不积分；登录每日上限 50 分，答对 +5 分，答错不扣分；可免费查看答案（不积分）。
 * 题型：单选(single)、多选(multiple)、填字(fill)。见 docs/API.md、docs/FEATURE-QUIZ-AND-ROUTE-PLAN.md
 */
import api from './client'

/**
 * 随机获取题目（答题用）
 * @param {number} [count=5] 题目数量
 * @param {string} [locale] 语言 zh|en|ug
 */
export function getQuizRandom(count = 5, locale) {
  const params = { count }
  if (locale) params.locale = locale
  return api.get('/api/quiz/random', { params }).then((res) => res.data)
}

/**
 * 提交答案（按题型传参）；可传 locale 以获取对应语言的解析
 * @param {object} payload { questionId, selectedIndex|selectedIndices|fillText, locale? }
 */
export function submitQuizAnswer(payload) {
  return api.post('/api/quiz/submit', payload).then((res) => res.data)
}

/**
 * 免费查看答案
 * @param {string} questionId 题目 id
 * @param {string} [locale] 语言 zh|en|ug
 */
export function viewQuizAnswer(questionId, locale) {
  const body = { questionId }
  if (locale) body.locale = locale
  return api.post('/api/quiz/viewAnswer', body).then((res) => res.data)
}

/**
 * 获取当前用户积分（未登录不积分，可返回 0 或 401）
 * 后端待实现: GET /api/quiz/score
 * @returns {Promise<{ totalScore: number, dailyScore?: number, dailyRemaining?: number }>}
 */
export function getQuizScore() {
  return api.get('/api/quiz/score').then((res) => res.data)
}
