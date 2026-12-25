import http from './http'

export const authApi = {
  login(payload) {
    return http.post('/auth/login', payload).then((response) => response.data)
  },
  me() {
    return http.get('/auth/me').then((response) => response.data)
  },
  logout() {
    return http.post('/auth/logout')
  },
  updateProfile(payload) {
    return http.put('/profile', payload).then((response) => response.data)
  },
  changePassword(payload) {
    return http.put('/profile/password', payload)
  },
}
