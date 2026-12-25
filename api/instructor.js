import http from './http'

export const instructorApi = {
  getDashboard() {
    return http.get('/instructor/dashboard').then((response) => response.data)
  },
  getInsights() {
    return http.get('/instructor/insights').then((response) => response.data)
  },
  getCourses() {
    return http.get('/instructor/courses').then((response) => response.data)
  },
  updateCourse(id, payload) {
    return http.put(`/instructor/courses/${id}`, payload).then((response) => response.data)
  },
  uploadDocument(formData) {
    return http.post('/instructor/documents', formData).then((response) => response.data)
  },
  listDocuments(params = {}) {
    return http.get('/instructor/documents', { params }).then((response) => response.data)
  },
  getDocument(id) {
    return http.get(`/instructor/documents/${id}`).then((response) => response.data)
  },
  updateDocument(id, payload) {
    return http.patch(`/instructor/documents/${id}`, payload).then((response) => response.data)
  },
  reprocessDocument(id) {
    return http.post(`/instructor/documents/${id}/reprocess`).then((response) => response.data)
  },
  deleteDocument(id) {
    return http.delete(`/instructor/documents/${id}`)
  },
  searchMaterials(payload) {
    return http.post('/instructor/search', payload).then((response) => response.data)
  },
  getFaqs(params = {}) {
    return http.get('/instructor/faqs', { params }).then((response) => response.data)
  },
}
