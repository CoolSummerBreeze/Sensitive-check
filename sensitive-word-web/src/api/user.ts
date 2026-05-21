import { http } from './http'

export interface AuthPayload {
  username: string
  password: string
}

export interface DetectRequest {
  text: string
  replaceMode: 'SUGGESTION' | 'MASK' | 'NONE'
  includeDetails: boolean
}

export const userApi = {
  register(payload: AuthPayload) {
    return http.post('/auth/register', payload)
  },
  login(payload: AuthPayload) {
    return http.post('/auth/login', payload)
  },
  me() {
    return http.get('/auth/me')
  },
  detect(payload: DetectRequest) {
    return http.post('/v1/detect', payload)
  }
}
