import http from './http'

export const adminApi = {
  getDashboard() {
    return http.get('/admin/dashboard').then((response) => response.data)
  },
  getQueries(params = {}) {
    return http.get('/admin/queries', { params }).then((response) => response.data)
  },
  getUsers(params = {}) {
    return http.get('/admin/users', { params }).then((response) => response.data)
  },
  createUser(payload) {
    return http.post('/admin/users', payload).then((response) => response.data)
  },
  updateUser(id, payload) {
    return http.put(`/admin/users/${id}`, payload).then((response) => response.data)
  },
  setUserActive(id, active) {
    return http.patch(`/admin/users/${id}/status`, { active }).then((response) => response.data)
  },
  deleteUser(id) {
    return http.delete(`/admin/users/${id}`)
  },
  getRoles() {
    return http.get('/admin/roles').then((response) => response.data)
  },
  updateRole(id, payload) {
    return http.put(`/admin/roles/${id}`, payload).then((response) => response.data)
  },
  createCategory(payload) {
    return http.post('/admin/categories', payload).then((response) => response.data)
  },
  updateCategory(id, payload) {
    return http.put(`/admin/categories/${id}`, payload).then((response) => response.data)
  },
  deleteCategory(id) {
    return http.delete(`/admin/categories/${id}`)
  },
  createCourse(payload) {
    return http.post('/admin/courses', payload).then((response) => response.data)
  },
  updateCourse(id, payload) {
    return http.put(`/admin/courses/${id}`, payload).then((response) => response.data)
  },
  deleteCourse(id) {
    return http.delete(`/admin/courses/${id}`)
  },
  listDocuments(params = {}) {
    return http.get('/admin/documents', { params }).then((response) => response.data)
  },
  updateDocument(id, payload) {
    return http.patch(`/admin/documents/${id}`, payload).then((response) => response.data)
  },
  reprocessDocument(id) {
    return http.post(`/admin/documents/${id}/reprocess`).then((response) => response.data)
  },
  deleteDocument(id) {
    return http.delete(`/admin/documents/${id}`)
  },
  getFaqs(params = {}) {
    return http.get('/admin/faqs', { params }).then((response) => response.data)
  },
}
