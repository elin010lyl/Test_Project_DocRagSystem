import { createRouter, createWebHistory } from 'vue-router'
import { restoreSession, session } from '../stores/session'
import { ElMessage } from 'element-plus'

/**
 * 路由按角色分区（图-3 导航结构）：
 * /student/** 学生、/teacher/** 教师、/admin/** 管理员。
 * M1 登录页为完整功能；M2 起各角色区逐里程碑填充（teacher-docs / admin-review / admin-docs 已实现）。
 * M3 记录与反馈三页已实现（student-records / teacher-records / admin-records）。
 */
const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
  {
    path: '/student',
    component: () => import('../views/SharedLayout.vue'),
    meta: { roles: ['student'] },
    children: [
      { path: '', redirect: '/student/ask' },
      { path: 'ask', name: 'student-ask', component: () => import('../views/StudentAskView.vue'), meta: { roles: ['student'], title: '提问求助', milestone: 'M4 已实现' } },
      { path: 'records', name: 'student-records', component: () => import('../views/StudentRecordsView.vue'), meta: { roles: ['student'], title: '问答记录', milestone: 'M3 已实现' } }
    ]
  },
  {
    path: '/teacher',
    component: () => import('../views/SharedLayout.vue'),
    meta: { roles: ['teacher'] },
    children: [
      { path: '', redirect: '/teacher/docs' },
      { path: 'docs', name: 'teacher-docs', component: () => import('../views/TeacherDocsView.vue'), meta: { roles: ['teacher'], title: '我的文档', milestone: 'M2 已实现' } },
      { path: 'records', name: 'teacher-records', component: () => import('../views/TeacherRecordsView.vue'), meta: { roles: ['teacher'], title: '问答与反馈', milestone: 'M3 已实现' } }
    ]
  },
  {
    path: '/admin',
    component: () => import('../views/SharedLayout.vue'),
    meta: { roles: ['admin'] },
    children: [
      { path: '', redirect: '/admin/review' },
      { path: 'review', name: 'admin-review', component: () => import('../views/AdminReviewView.vue'), meta: { roles: ['admin'], title: '文档审核', milestone: 'M2 已实现' } },
      { path: 'docs', name: 'admin-docs', component: () => import('../views/AdminDocsView.vue'), meta: { roles: ['admin'], title: '全部文档', milestone: 'M2 已实现' } },
      { path: 'records', name: 'admin-records', component: () => import('../views/AdminRecordsView.vue'), meta: { roles: ['admin'], title: '记录与反馈', milestone: 'M3 已实现' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const user = await restoreSession()
  if (to.path === '/login') {
    // 已登录访问登录页 → 按角色跳首页
    if (user) return homeOf(user.role)
    return true
  }
  if (!user) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const required = to.matched.flatMap((r) => r.meta.roles || [])
  if (required.length && !required.includes(user.role)) {
    ElMessage.error('没有权限访问该页面')
    return homeOf(user.role)
  }
  return true
})

export function homeOf(role) {
  if (role === 'teacher') return '/teacher/docs'
  if (role === 'admin') return '/admin/review'
  return '/student/ask'
}

export default router
