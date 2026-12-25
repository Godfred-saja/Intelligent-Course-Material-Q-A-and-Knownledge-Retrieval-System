import { computed, reactive } from 'vue'
import { authApi } from '../api/auth'
import { TOKEN_KEY } from '../api/http'
import { HOME_BY_ROLE, ROLE_LABELS } from '../utils/labels'

const state = reactive({
  token: sessionStorage.getItem(TOKEN_KEY) || '',
  user: null,
  initialized: false,
})

const role = computed(() => state.user?.role || null)
const isAuthenticated = computed(() => Boolean(state.token && state.user))
const homePath = computed(() => HOME_BY_ROLE[role.value] || '/login')
const roleLabel = computed(() => ROLE_LABELS[role.value] || '')

function setSession(token, user) {
  state.token = token
  state.user = user
  sessionStorage.setItem(TOKEN_KEY, token)
}

function setUser(user) {
  state.user = user
}

function clearSession() {
  state.token = ''
  state.user = null
  sessionStorage.removeItem(TOKEN_KEY)
}

async function bootstrap() {
  if (state.initialized) return
  if (state.token) {
    try {
      state.user = await authApi.me()
    } catch {
      clearSession()
    }
  }
  state.initialized = true
}

async function login(credentials) {
  const result = await authApi.login(credentials)
  setSession(result.token, result.user)
  state.initialized = true
  return result.user
}

async function logout() {
  try {
    if (state.token) await authApi.logout()
  } catch {
    // Clearing the local session is enough if the server request cannot complete.
  } finally {
    clearSession()
  }
}

export const authStore = {
  state,
  role,
  roleLabel,
  isAuthenticated,
  homePath,
  setSession,
  setUser,
  clearSession,
  bootstrap,
  login,
  logout,
}
