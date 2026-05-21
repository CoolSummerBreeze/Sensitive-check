import { defineStore } from 'pinia'
import { userApi, type AuthPayload } from '../api/user'

export const useUserAuthStore = defineStore('userAuth', {
  state: () => ({
    token: localStorage.getItem('user_token') || '',
    username: localStorage.getItem('user_name') || ''
  }),
  actions: {
    async register(payload: AuthPayload) {
      const response = await userApi.register(payload)
      this.applyAuth(response.data.data)
    },
    async login(payload: AuthPayload) {
      const response = await userApi.login(payload)
      this.applyAuth(response.data.data)
    },
    logout() {
      this.token = ''
      this.username = ''
      localStorage.removeItem('user_token')
      localStorage.removeItem('user_name')
    },
    applyAuth(data: any) {
      this.token = data.token
      this.username = data.user.username
      localStorage.setItem('user_token', this.token)
      localStorage.setItem('user_name', this.username)
    }
  }
})
