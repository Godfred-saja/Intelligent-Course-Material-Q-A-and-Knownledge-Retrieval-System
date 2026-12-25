import http from './http'

export const studentApi = {
  getDashboard() {
    return http.get('/student/dashboard').then((response) => response.data)
  },
  search(payload) {
    return http.post('/student/search', payload).then((response) => response.data)
  },
  getHistory(params = {}) {
    return http.get('/student/queries', { params }).then((response) => response.data)
  },
  getQuery(id) {
    return http.get(`/student/queries/${id}`).then((response) => response.data)
  },
  deleteQuery(id) {
    return http.delete(`/student/queries/${id}`)
  },
}
