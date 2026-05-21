import { http } from './http'

export interface AuthPayload {
  username: string
  password: string
}

export interface WordEntryPayload {
  word: string
  category?: string
  tags?: string[]
  replacement?: string
  reason?: string
  enabled?: boolean
}

export const adminApi = {
  register(payload: AuthPayload) {
    return http.post('/admin/auth/register', payload)
  },
  login(payload: AuthPayload) {
    return http.post('/admin/auth/login', payload)
  },
  me() {
    return http.get('/admin/auth/me')
  },
  listWords(keyword = '', page = 1, size = 20) {
    return http.get('/admin/words', { params: { keyword, page, size } })
  },
  createWord(payload: WordEntryPayload) {
    return http.post('/admin/words', payload)
  },
  updateWord(id: number, payload: WordEntryPayload) {
    return http.put(`/admin/words/${id}`, payload)
  },
  deleteWord(id: number) {
    return http.delete(`/admin/words/${id}`)
  },
  enableWord(id: number) {
    return http.post(`/admin/words/${id}/enable`)
  },
  disableWord(id: number) {
    return http.post(`/admin/words/${id}/disable`)
  },
  importSystemWords() {
    return http.post('/admin/words/import-system')
  },
  listAllowWords(keyword = '', page = 1, size = 20) {
    return http.get('/admin/allow-words', { params: { keyword, page, size } })
  },
  createAllowWord(payload: WordEntryPayload) {
    return http.post('/admin/allow-words', payload)
  },
  deleteAllowWord(id: number) {
    return http.delete(`/admin/allow-words/${id}`)
  }
}
