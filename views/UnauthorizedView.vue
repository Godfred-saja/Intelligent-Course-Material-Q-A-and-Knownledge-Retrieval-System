<template>
  <div class="unauthorized-page">
    <div class="unauthorized-card">
      <BrandMark />
      <div class="lock-mark">
        <el-icon><Lock /></el-icon>
      </div>
      <span class="eyebrow">Access restricted</span>
      <h1>This area is not part of your workspace.</h1>
      <p>
        Your {{ authStore.roleLabel.value || 'current' }} account does not have permission to open
        this page. CourseLens checks roles on the server as well as in the navigation.
      </p>
      <div class="unauthorized-actions">
        <el-button type="primary" size="large" @click="goHome">
          <el-icon><House /></el-icon>
          <span>Return to my dashboard</span>
        </el-button>
        <router-link to="/login" class="signin-link">Sign in with another account</router-link>
      </div>
      <div class="role-notes">
        <span><strong>Students</strong> search course materials and keep a private history.</span>
        <span><strong>Instructors</strong> manage their own documents and course FAQs.</span>
        <span><strong>Administrators</strong> oversee accounts, catalogue and usage.</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { House, Lock } from '@element-plus/icons-vue'
import BrandMark from '../components/BrandMark.vue'
import { authStore } from '../stores/auth'

const router = useRouter()

function goHome() {
  if (authStore.isAuthenticated.value) {
    router.replace(authStore.homePath.value)
  } else {
    router.replace({ name: 'login' })
  }
}
</script>

<style scoped>
.unauthorized-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 28px;
}

.unauthorized-card {
  width: min(660px, 100%);
  padding: 44px;
  border-radius: 28px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: var(--shadow-lg);
  text-align: center;
}

.unauthorized-card :deep(.brand) {
  margin-bottom: 30px;
}

.lock-mark {
  width: 66px;
  height: 66px;
  margin: 0 auto 20px;
  display: grid;
  place-items: center;
  border-radius: 21px;
  background: var(--amber-soft);
  color: var(--amber-deep);
  font-size: 29px;
}

.eyebrow {
  justify-content: center;
}

h1 {
  margin: 15px auto 16px;
  max-width: 500px;
  font-size: clamp(2rem, 4.6vw, 2.75rem);
  color: var(--ink-950);
}

p {
  max-width: 510px;
  margin: 0 auto;
  color: var(--ink-600);
  line-height: 1.75;
}

.unauthorized-actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  margin: 30px 0 34px;
}

.signin-link {
  font-size: 0.82rem;
  font-weight: 650;
}

.role-notes {
  display: grid;
  gap: 8px;
  padding-top: 22px;
  border-top: 1px solid var(--line);
  color: var(--ink-500);
  font-size: 0.76rem;
  line-height: 1.55;
  text-align: left;
}

.role-notes strong {
  color: var(--ink-700);
}

@media (max-width: 600px) {
  .unauthorized-card {
    padding: 30px 22px;
  }

  .role-notes {
    font-size: 0.72rem;
  }
}
</style>
