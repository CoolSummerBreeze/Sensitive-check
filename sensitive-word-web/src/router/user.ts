import type { RouteRecordRaw } from 'vue-router'

export const userRoutes: RouteRecordRaw[] = [
  {
    path: '/register',
    component: () => import('../views/user/UserRegister.vue')
  },
  {
    path: '/login',
    component: () => import('../views/user/UserLogin.vue')
  },
  {
    path: '/check',
    component: () => import('../views/user/TextCheck.vue')
  }
]
