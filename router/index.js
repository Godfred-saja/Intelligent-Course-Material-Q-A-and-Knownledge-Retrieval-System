import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true, title: 'Sign in' },
  },
  {
    path: '/unauthorized',
    name: 'unauthorized',
    component: () => import('../views/UnauthorizedView.vue'),
    meta: { public: true, title: 'Access restricted' },
  },
  {
    path: '/',
    component: () => import('../layout/AppLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: 'student/dashboard',
        name: 'student-dashboard',
        component: () => import('../views/student/StudentDashboard.vue'),
        meta: { roles: ['STUDENT'], title: 'Student dashboard', eyebrow: 'Student workspace' },
      },
      {
        path: 'student/courses',
        name: 'student-courses',
        component: () => import('../views/student/CourseBrowse.vue'),
        meta: { roles: ['STUDENT'], title: 'Browse courses', eyebrow: 'Course catalogue' },
      },
      {
        path: 'student/courses/:id',
        name: 'student-course-detail',
        component: () => import('../views/student/CourseDetailView.vue'),
        meta: { roles: ['STUDENT'], title: 'Course materials', eyebrow: 'Course catalogue' },
      },
      {
        path: 'student/ask',
        name: 'student-ask',
        component: () => import('../views/student/AskView.vue'),
        meta: { roles: ['STUDENT'], title: 'Ask & search', eyebrow: 'Knowledge retrieval' },
      },
      {
        path: 'student/queries/:id',
        name: 'student-query',
        component: () => import('../views/student/QueryDetailView.vue'),
        meta: { roles: ['STUDENT'], title: 'Retrieved passages', eyebrow: 'Knowledge retrieval' },
      },
      {
        path: 'student/history',
        name: 'student-history',
        component: () => import('../views/student/HistoryView.vue'),
        meta: { roles: ['STUDENT'], title: 'My history', eyebrow: 'Your learning trail' },
      },
      {
        path: 'instructor/dashboard',
        name: 'instructor-dashboard',
        component: () => import('../views/instructor/InstructorDashboard.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'Instructor dashboard', eyebrow: 'Instructor workspace' },
      },
      {
        path: 'instructor/courses',
        name: 'instructor-courses',
        component: () => import('../views/instructor/InstructorCourses.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'My courses', eyebrow: 'Teaching workspace' },
      },
      {
        path: 'instructor/upload',
        name: 'instructor-upload',
        component: () => import('../views/instructor/InstructorUpload.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'Upload material', eyebrow: 'Document pipeline' },
      },
      {
        path: 'instructor/materials',
        name: 'instructor-materials',
        component: () => import('../views/instructor/InstructorMaterials.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'My materials', eyebrow: 'Document pipeline' },
      },
      {
        path: 'instructor/search',
        name: 'instructor-search',
        component: () => import('../views/instructor/InstructorSearch.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'Search my library', eyebrow: 'Teaching workspace' },
      },
      {
        path: 'instructor/faqs',
        name: 'instructor-faqs',
        component: () => import('../views/instructor/InstructorFaqs.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'Course FAQs', eyebrow: 'Curated answers' },
      },
      {
        path: 'instructor/insights',
        name: 'instructor-insights',
        component: () => import('../views/instructor/InstructorInsights.vue'),
        meta: { roles: ['INSTRUCTOR'], title: 'Query insights', eyebrow: 'Common questions' },
      },
      {
        path: 'admin/dashboard',
        name: 'admin-dashboard',
        component: () => import('../views/admin/AdminDashboard.vue'),
        meta: { roles: ['ADMIN'], title: 'Administration overview', eyebrow: 'Administrator workspace' },
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('../views/admin/UserManagement.vue'),
        meta: { roles: ['ADMIN'], title: 'User management', eyebrow: 'People & access' },
      },
      {
        path: 'admin/roles',
        name: 'admin-roles',
        component: () => import('../views/admin/RoleManagement.vue'),
        meta: { roles: ['ADMIN'], title: 'Role management', eyebrow: 'People & access' },
      },
      {
        path: 'admin/categories',
        name: 'admin-categories',
        component: () => import('../views/admin/CategoryManagement.vue'),
        meta: { roles: ['ADMIN'], title: 'Course categories', eyebrow: 'Academic catalogue' },
      },
      {
        path: 'admin/courses',
        name: 'admin-courses',
        component: () => import('../views/admin/CourseManagement.vue'),
        meta: { roles: ['ADMIN'], title: 'Course management', eyebrow: 'Academic catalogue' },
      },
      {
        path: 'admin/documents',
        name: 'admin-documents',
        component: () => import('../views/admin/DocumentRepository.vue'),
        meta: { roles: ['ADMIN'], title: 'Document repository', eyebrow: 'Knowledge operations' },
      },
      {
        path: 'admin/faqs',
        name: 'admin-faqs',
        component: () => import('../views/admin/AdminFaqs.vue'),
        meta: { roles: ['ADMIN'], title: 'FAQ oversight', eyebrow: 'Curated answers' },
      },
      {
        path: 'admin/queries',
        name: 'admin-queries',
        component: () => import('../views/admin/QueryMonitor.vue'),
        meta: { roles: ['ADMIN'], title: 'Query activity', eyebrow: 'Usage monitoring' },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/ProfileView.vue'),
        meta: { roles: ['STUDENT', 'INSTRUCTOR', 'ADMIN'], title: 'Your profile', eyebrow: 'Account settings' },
      },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0, behavior: 'smooth' }
  },
})

router.beforeEach(async (to) => {
  await authStore.bootstrap()

  if (to.meta.public) {
    if (to.name === 'login' && authStore.isAuthenticated.value) {
      return authStore.homePath.value
    }
    return true
  }

  if (!authStore.isAuthenticated.value) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.path === '/') {
    return authStore.homePath.value
  }

  if (to.meta.roles && !to.meta.roles.includes(authStore.role.value)) {
    return { name: 'unauthorized' }
  }

  return true
})

router.afterEach((to) => {
  const title = to.meta.title ? `${to.meta.title} · CourseLens` : 'CourseLens'
  document.title = title
})

export default router
