import { createRouter, createWebHistory } from 'vue-router'
import { getAuthMe } from '../api/admin'

const base = import.meta.env.BASE_URL

const routes = [
  { path: '/', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '首页' } },
  { path: '/landmarks', name: 'Landmarks', component: () => import('../views/Landmarks.vue'), meta: { title: '红色地标' } },
  { path: '/landmarks/:id', name: 'LandmarkDetail', component: () => import('../views/LandmarkDetail.vue'), meta: { title: '景点详情' } },
  { path: '/history', name: 'History', component: () => import('../views/History.vue'), meta: { title: '红色历史' } },
  { path: '/ar', name: 'AR', component: () => import('../views/AR.vue'), meta: { title: 'AR/VR导览' } },
  { path: '/routes', name: 'CustomRoute', component: () => import('../views/CustomRoute.vue'), meta: { title: '定制路线' } },
  { path: '/routes/:id', name: 'RouteDetail', component: () => import('../views/RouteDetail.vue'), meta: { title: '路线详情' } },
  { path: '/qa', name: 'QA', component: () => import('../views/QA.vue'), meta: { title: '知识问答' } },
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
  if (!requiresAdmin) return true
  try {
    const me = await getAuthMe()
    if (me.role === 'ADMIN') return true
  } catch {
    /* not logged in */
  }
  return { path: '/login', query: { redirect: to.fullPath } }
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
