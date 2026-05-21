import type { RouteRecordRaw } from 'vue-router'

export const adminRoutes: RouteRecordRaw[] = [
  {
    path: '/admin/register',
    component: () => import('../views/admin/AdminRegister.vue')
  },
  {
    path: '/admin/login',
    component: () => import('../views/admin/AdminLogin.vue')
  },
  {
    path: '/admin/words',
    component: () => import('../views/admin/WordManage.vue')
  },
  {
    path: '/admin',
    redirect: '/admin/words'
  }
]
