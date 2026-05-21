import { createRouter, createWebHistory } from 'vue-router'
import { adminRoutes } from './admin'
import { userRoutes } from './user'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    ...adminRoutes,
    ...userRoutes,
    { path: '/', redirect: '/check' }
  ]
})
