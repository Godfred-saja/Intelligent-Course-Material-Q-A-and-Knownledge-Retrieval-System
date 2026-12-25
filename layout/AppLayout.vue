<template>
  <div class="app-shell">
    <div v-if="mobileOpen" class="sidebar-scrim" @click="mobileOpen = false"></div>

    <aside class="sidebar" :class="{ 'sidebar--open': mobileOpen }">
      <div class="sidebar-brand">
        <BrandMark light />
      </div>

      <div class="workspace-pill">
        <span class="workspace-dot"></span>
        {{ workspaceName }}
      </div>

      <nav class="sidebar-nav" aria-label="Main navigation">
        <span class="nav-label">Workspace</span>
        <RouterLink
          v-for="item in menuItems"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          :class="{ 'nav-link--active': isActive(item) }"
          @click="mobileOpen = false"
        >
          <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </RouterLink>

        <span class="nav-label nav-label--spaced">Account</span>
        <RouterLink
          to="/profile"
          class="nav-link"
          :class="{ 'nav-link--active': route.name === 'profile' }"
          @click="mobileOpen = false"
        >
          <el-icon class="nav-icon"><User /></el-icon>
          <span>Profile</span>
        </RouterLink>
      </nav>

      <div class="sidebar-footer">
        <div class="sidebar-user">
          <div class="sidebar-avatar">{{ initials(currentUser?.fullName) }}</div>
          <div class="sidebar-user-copy">
            <strong>{{ currentUser?.fullName }}</strong>
            <span>{{ authStore.roleLabel.value }}</span>
          </div>
        </div>
        <button type="button" class="sidebar-logout" @click="onLogout">
          <el-icon><SwitchButton /></el-icon>
          Sign out
        </button>
        <p class="sidebar-note">University course knowledge assistant</p>
      </div>
    </aside>

    <div class="app-main">
      <header class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button
              type="button"
              class="menu-button"
              aria-label="Open navigation"
              @click="mobileOpen = true"
            >
              <el-icon><Menu /></el-icon>
            </button>
            <BrandMark icon-only compact class="mobile-brand" />
            <div class="topbar-title">
              <span class="topbar-eyebrow">{{ route.meta.eyebrow }}</span>
              <strong>{{ route.meta.title }}</strong>
            </div>
          </div>

          <div class="topbar-actions">
            <span class="chip topbar-role" :class="`chip--${roleTone}`">{{ authStore.roleLabel.value }}</span>
            <RouterLink to="/profile" class="topbar-user" aria-label="Open your profile">
              <span class="topbar-avatar">{{ initials(currentUser?.fullName) }}</span>
              <span class="topbar-user-name">{{ currentUser?.fullName }}</span>
            </RouterLink>
            <el-tooltip content="Sign out" placement="bottom">
              <button type="button" class="icon-button" aria-label="Sign out" @click="onLogout">
                <el-icon><SwitchButton /></el-icon>
              </button>
            </el-tooltip>
          </div>
        </div>
      </header>

      <main class="main-content">
        <div class="page-shell">
          <router-view v-slot="{ Component }">
            <transition name="page" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  ChatLineSquare,
  Clock,
  Collection,
  CollectionTag,
  DataBoard,
  DataLine,
  Files,
  FolderOpened,
  Key,
  Reading,
  School,
  Search,
  SwitchButton,
  TrendCharts,
  UploadFilled,
  User,
  UserFilled,
  Menu,
} from '@element-plus/icons-vue'
import BrandMark from '../components/BrandMark.vue'
import { authStore } from '../stores/auth'
import { ROLE_TONES } from '../utils/labels'
import { initials } from '../utils/format'

const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)

const currentUser = computed(() => authStore.state.user)
const roleTone = computed(() => ROLE_TONES[authStore.role.value] || 'muted')
const workspaceName = computed(() => {
  if (authStore.role.value === 'ADMIN') return 'Administration'
  if (authStore.role.value === 'INSTRUCTOR') return 'Teaching workspace'
  return 'Student workspace'
})

const studentMenu = [
  { label: 'Dashboard', to: '/student/dashboard', icon: DataBoard },
  { label: 'Browse courses', to: '/student/courses', icon: Reading, match: ['/student/courses'] },
  { label: 'Ask & search', to: '/student/ask', icon: ChatDotRound, match: ['/student/ask', '/student/queries'] },
  { label: 'My history', to: '/student/history', icon: Clock },
]

const instructorMenu = [
  { label: 'Dashboard', to: '/instructor/dashboard', icon: DataBoard },
  { label: 'My courses', to: '/instructor/courses', icon: Collection },
  { label: 'Upload material', to: '/instructor/upload', icon: UploadFilled },
  { label: 'My materials', to: '/instructor/materials', icon: Files },
  { label: 'Search my library', to: '/instructor/search', icon: Search },
  { label: 'Course FAQs', to: '/instructor/faqs', icon: ChatLineSquare },
  { label: 'Query insights', to: '/instructor/insights', icon: TrendCharts },
]

const adminMenu = [
  { label: 'Overview', to: '/admin/dashboard', icon: DataBoard },
  { label: 'Users', to: '/admin/users', icon: User },
  { label: 'Roles', to: '/admin/roles', icon: Key },
  { label: 'Categories', to: '/admin/categories', icon: CollectionTag },
  { label: 'Courses', to: '/admin/courses', icon: School },
  { label: 'Documents', to: '/admin/documents', icon: FolderOpened },
  { label: 'FAQs', to: '/admin/faqs', icon: ChatLineSquare },
  { label: 'Query activity', to: '/admin/queries', icon: DataLine },
]

const menuItems = computed(() => {
  if (authStore.role.value === 'ADMIN') return adminMenu
  if (authStore.role.value === 'INSTRUCTOR') return instructorMenu
  return studentMenu
})

function isActive(item) {
  const matches = item.match || [item.to]
  return matches.some((path) => route.path === path || route.path.startsWith(`${path}/`))
}

watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
  },
)

async function onLogout() {
  try {
    await authStore.logout()
  } catch {
    // The session is cleared locally even if the server logout request fails.
  }
  ElMessage.success('You have been signed out.')
  router.replace({ name: 'login' })
}
</script>

<style scoped>
.app-shell {
  display: grid;
  grid-template-columns: 268px minmax(0, 1fr);
  min-height: 100vh;
  /* Extend the dark sidebar column down long pages in full-page captures. */
  background: linear-gradient(90deg, #0b1a2e 0, #0b1a2e 268px, transparent 268px);
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 28px 20px 20px;
  display: flex;
  flex-direction: column;
  color: #edf0f5;
  background:
    radial-gradient(circle at 100% 0%, rgba(20, 125, 122, 0.38), transparent 28rem),
    radial-gradient(circle at 0% 100%, rgba(200, 141, 50, 0.16), transparent 24rem),
    linear-gradient(180deg, #11233c 0%, #0a182b 100%);
  overflow: hidden;
  z-index: 30;
}

.sidebar::after {
  content: '';
  position: absolute;
  top: -60px;
  right: -90px;
  width: 230px;
  height: 230px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 50%;
  pointer-events: none;
}

.sidebar-brand {
  padding: 0 6px 22px;
  position: relative;
  z-index: 1;
}

.workspace-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  align-self: flex-start;
  margin: 0 6px 26px;
  padding: 7px 12px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  background: rgba(255, 255, 255, 0.05);
  color: rgba(245, 241, 231, 0.7);
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.11em;
  text-transform: uppercase;
}

.workspace-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--amber);
  box-shadow: 0 0 0 4px rgba(200, 141, 50, 0.12);
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  position: relative;
  z-index: 1;
  overflow-y: auto;
  padding-right: 2px;
  scrollbar-width: thin;
}

.nav-label {
  margin: 0 10px 7px;
  font-size: 0.63rem;
  font-weight: 800;
  letter-spacing: 0.17em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.32);
}

.nav-label--spaced {
  margin-top: 22px;
}

.nav-link {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 43px;
  padding: 0 13px;
  border-radius: 12px;
  color: rgba(243, 240, 232, 0.68);
  font-size: 0.9rem;
  font-weight: 550;
  transition: background 0.16s ease, color 0.16s ease, transform 0.16s ease;
}

.nav-link:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fffaf0;
}

.nav-link--active {
  color: #fffdf5;
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.06));
  box-shadow: inset 3px 0 0 var(--amber);
}

.nav-link--active .nav-icon {
  color: #f4cf8b;
}

.nav-icon {
  font-size: 18px;
  color: rgba(255, 255, 255, 0.46);
}

.sidebar-footer {
  margin-top: auto;
  padding-top: 18px;
  position: relative;
  z-index: 1;
}

.sidebar-user {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.sidebar-avatar,
.topbar-avatar {
  display: grid;
  place-items: center;
  border-radius: 12px;
  font-weight: 800;
  font-size: 0.75rem;
  letter-spacing: 0.03em;
  background: linear-gradient(135deg, var(--amber), #e7ba64);
  color: #2a1c08;
  flex: 0 0 auto;
}

.sidebar-avatar {
  width: 38px;
  height: 38px;
}

.sidebar-user-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.sidebar-user-copy strong {
  font-size: 0.84rem;
  color: #fffaf0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sidebar-user-copy span {
  margin-top: 3px;
  color: rgba(255, 255, 255, 0.42);
  font-size: 0.72rem;
}

.sidebar-logout {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  margin-top: 10px;
  padding: 10px;
  border-radius: 11px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: transparent;
  color: rgba(255, 255, 255, 0.62);
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
}

.sidebar-logout:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.sidebar-note {
  margin: 14px 0 0;
  text-align: center;
  font-size: 0.65rem;
  color: rgba(255, 255, 255, 0.27);
  letter-spacing: 0.03em;
}

.app-main {
  min-width: 0;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  padding: 0 34px;
  background: rgba(246, 242, 233, 0.82);
  border-bottom: 1px solid rgba(216, 206, 187, 0.55);
  backdrop-filter: blur(14px);
}

.topbar-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  min-height: 78px;
  max-width: 1240px;
  margin: 0 auto;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.topbar-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.topbar-eyebrow {
  font-size: 0.65rem;
  line-height: 1;
  letter-spacing: 0.15em;
  text-transform: uppercase;
  font-weight: 800;
  color: var(--teal);
}

.topbar-title strong {
  font-family: var(--font-display);
  font-size: 1.16rem;
  color: var(--ink-950);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.topbar-role {
  border: 1px solid rgba(216, 206, 187, 0.6);
}

.topbar-user {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--ink-800);
  font-size: 0.84rem;
  font-weight: 650;
}

.topbar-user:hover {
  color: var(--indigo);
}

.topbar-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}

.topbar-user-name {
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.icon-button,
.menu-button {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 1px solid var(--line);
  border-radius: 11px;
  background: rgba(255, 253, 248, 0.74);
  color: var(--ink-700);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease, transform 0.15s ease;
}

.icon-button:hover,
.menu-button:hover {
  color: var(--indigo);
  background: var(--surface);
  transform: translateY(-1px);
}

.menu-button {
  display: none;
}

.mobile-brand {
  display: none;
}

.main-content {
  padding: 36px 34px 64px;
}

.sidebar-scrim {
  display: none;
}

@media (max-width: 1120px) {
  .topbar-role {
    display: none;
  }

  .topbar-user-name {
    display: none;
  }
}

@media (max-width: 1024px) {
  .app-shell {
    grid-template-columns: minmax(0, 1fr);
    background: none;
  }

  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    width: 280px;
    transform: translateX(-102%);
    transition: transform 0.22s ease;
    box-shadow: var(--shadow-lg);
  }

  .sidebar--open {
    transform: translateX(0);
  }

  .sidebar-scrim {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 25;
    background: rgba(7, 18, 32, 0.47);
    backdrop-filter: blur(2px);
  }

  .menu-button {
    display: grid;
  }

  .mobile-brand {
    display: inline-flex;
  }

  .topbar {
    padding: 0 22px;
  }

  .main-content {
    padding: 28px 22px 52px;
  }
}

@media (max-width: 640px) {
  .topbar {
    padding: 0 14px;
  }

  .topbar-inner {
    min-height: 68px;
    gap: 8px;
  }

  .topbar-eyebrow {
    display: none;
  }

  .topbar-title strong {
    font-size: 1rem;
  }

  .topbar-user {
    display: none;
  }

  .main-content {
    padding: 22px 14px 40px;
  }

  .icon-button {
    width: 35px;
    height: 35px;
  }
}
</style>
