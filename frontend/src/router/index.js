import { createRouter, createWebHistory } from 'vue-router'
import { getAuthMe } from '../api/admin'

const base = import.meta.env.BASE_URL

// 认证状态缓存，避免并发重复请求
let authPromise = null
let authCache = null
let authCacheTime = 0
const AUTH_CACHE_TTL = 3000 // 3秒内缓存

// 获取缓存的认证信息（供路由守卫和组件使用）
export function getCachedAuthMe() {
  const now = Date.now()
  if (authCache && now - authCacheTime < AUTH_CACHE_TTL) {
    return Promise.resolve(authCache)
  }
  if (authPromise) {
    return authPromise
  }
  authPromise = getAuthMe().then((me) => {
    authCache = me
    authCacheTime = Date.now()
    authPromise = null
    return me
  }).catch((err) => {
    authPromise = null
    throw err
  })
  return authPromise
}

// 清除认证缓存（供登录/登出后调用）
export function clearAuthCache() {
  authCache = null
  authCacheTime = 0
  authPromise = null
}

export function getAuthCacheSnapshot() {
  const now = Date.now()
  if (authCache && now - authCacheTime < AUTH_CACHE_TTL) {
    return authCache
  }
  return null
}

const routes = [
  { path: '/', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '首页' } },
  { path: '/landmarks', name: 'Landmarks', component: () => import('../views/Landmarks.vue'), meta: { title: '红色地标' } },
  { path: '/landmarks/:id', name: 'LandmarkDetail', component: () => import('../views/LandmarkDetail.vue'), meta: { title: '景点详情' } },
  { path: '/history', name: 'History', component: () => import('../views/History.vue'), meta: { title: '红色历史' } },
  { path: '/ar', name: 'AR', component: () => import('../views/AR.vue'), meta: { title: 'AR/VR导览' } },
  { path: '/routes', name: 'CustomRoute', component: () => import('../views/CustomRoute.vue'), meta: { title: '定制路线', requiresAuth: true } },
  { path: '/routes/:id', name: 'RouteDetail', component: () => import('../views/RouteDetail.vue'), meta: { title: '路线详情', requiresAuth: true } },
  { path: '/qa', name: 'QA', component: () => import('../views/QA.vue'), meta: { title: '知识问答', requiresAuth: true } },
  { path: '/about', name: 'About', component: () => import('../views/About.vue'), meta: { title: '关于我们' } },
  { path: '/profile', name: 'Profile', component: () => import('../views/Profile.vue'), meta: { title: '我的' } },
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { requiresAdmin: true, title: '管理后台' },
    children: [
      { path: '', redirect: '/admin/landmarks' },
      { path: 'landmarks', name: 'AdminLandmarks', component: () => import('../views/admin/LandmarkList.vue'), meta: { title: '景点管理' } },
      { path: 'landmarks/:id', name: 'AdminLandmarkEdit', component: () => import('../views/admin/LandmarkEdit.vue'), meta: { title: '编辑景点' } },
      { path: 'quiz', name: 'AdminQuiz', component: () => import('../views/admin/QuizList.vue'), meta: { title: '题目管理' } },
      { path: 'quiz/:id', name: 'AdminQuizEdit', component: () => import('../views/admin/QuizEdit.vue'), meta: { title: '编辑题目' } },
      { path: 'history', name: 'AdminHistory', component: () => import('../views/admin/HistoryList.vue'), meta: { title: '历史管理' } },
      { path: 'history/:id', name: 'AdminHistoryEdit', component: () => import('../views/admin/HistoryEdit.vue'), meta: { title: '编辑历史' } },
      { path: 'qa', name: 'AdminQa', component: () => import('../views/admin/QaList.vue'), meta: { title: '问答管理' } },
      { path: 'qa/:id', name: 'AdminQaEdit', component: () => import('../views/admin/QaEdit.vue'), meta: { title: '编辑问答' } },
      { path: 'import', name: 'AdminImport', component: () => import('../views/admin/AdminImport.vue'), meta: { title: '导入导出' } },
      { path: 'stats', name: 'AdminStats', component: () => import('../views/admin/StatsDashboard.vue'), meta: { title: '数据统计' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(base),
  routes,
})

router.beforeEach(async (to) => {
  const requiresAdmin = to.matched.some(r => r.meta.requiresAdmin)
  const requiresAuth = to.matched.some(r => r.meta.requiresAuth || r.meta.requiresAdmin)
  if (!requiresAuth) return true

  try {
    const me = await getCachedAuthMe()
    if (!requiresAdmin) return true
    if (me.role === 'ADMIN') return true
    return { path: '/' }
  } catch {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
})

const DEFAULT_PROJECT_NAME = '疆红数创'

function getProjectName() {
  return window.__projectName || DEFAULT_PROJECT_NAME
}

router.afterEach((to) => {
  const pn = getProjectName()
  document.title = to.meta.title ? `${to.meta.title} - ${pn}` : pn
})

export default router
