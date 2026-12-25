import http from './http'

export const catalogApi = {
  getCourses() {
    return http.get('/courses').then((response) => response.data)
  },
  getCourse(id) {
    return http.get(`/courses/${id}`).then((response) => response.data)
  },
  getCategories() {
    return http.get('/categories').then((response) => response.data)
  },
  getMaterials(params = {}) {
    return http.get('/materials', { params }).then((response) => response.data)
  },
  getActiveFaqs(params = {}) {
    return http.get('/faqs', { params }).then((response) => response.data)
  },
}
