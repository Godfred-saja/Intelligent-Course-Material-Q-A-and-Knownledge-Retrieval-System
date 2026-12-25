import http from './http'

export const faqApi = {
  create(payload) {
    return http.post('/faqs', payload).then((response) => response.data)
  },
  update(id, payload) {
    return http.put(`/faqs/${id}`, payload).then((response) => response.data)
  },
  setActive(id, active) {
    return http.patch(`/faqs/${id}/status`, { active }).then((response) => response.data)
  },
  remove(id) {
    return http.delete(`/faqs/${id}`)
  },
  getInstructorFaqs(params = {}) {
    return http.get('/instructor/faqs', { params }).then((response) => response.data)
  },
  getAdminFaqs(params = {}) {
    return http.get('/admin/faqs', { params }).then((response) => response.data)
  },
}
