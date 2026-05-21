import { defineStore } from 'pinia'
import { adminApi, type AuthPayload } from '../api/admin'

export const useAdminAuthStore = defineStore('adminAuth', {
  state: () => ({
    token: localStorage.getItem('admin_token') || '',
    username: localStorage.getItem('admin_name') || ''
  }),
  actions: {
    async register(payload: AuthPayload) {
      const response = await adminApi.register(payload)
      this.applyAuth(response.data.data)
    },
    async login(payload: AuthPayload) {
      const response = await adminApi.login(payload)
      this.applyAuth(response.data.data)
    },
    logout() {
      this.token = ''
      this.username = ''
      localStorage.removeItem('admin_token')
      localStorage.removeItem('admin_name')
    },
    applyAuth(data: any) {
      this.token = data.token
      this.username = data.user.username
      localStorage.setItem('admin_token', this.token)
      localStorage.setItem('admin_name', this.username)
    }
  }
})
