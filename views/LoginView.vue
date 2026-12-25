<template>
  <div class="login-screen">
    <section class="login-story">
      <div class="story-orb story-orb--one"></div>
      <div class="story-orb story-orb--two"></div>

      <div class="story-content">
        <BrandMark light />
        <div class="story-main">
          <span class="story-eyebrow">Course knowledge, clearly cited</span>
          <h1>Find the page.<br />Not just an answer.</h1>
          <p class="story-lead">
            CourseLens turns your course documents into a searchable library. Ask a question, see
            the matching passages, and follow every answer back to its source.
          </p>

          <div class="story-points">
            <div class="story-point">
              <span class="point-icon"><el-icon><Search /></el-icon></span>
              <div>
                <strong>Retrieval that shows its work</strong>
                <span>Every passage keeps its document, course and PDF page citation.</span>
              </div>
            </div>
            <div class="story-point">
              <span class="point-icon"><el-icon><ChatLineSquare /></el-icon></span>
              <div>
                <strong>Curated answers first</strong>
                <span>Instructor-maintained FAQs are prioritised when they match a question.</span>
              </div>
            </div>
            <div class="story-point">
              <span class="point-icon"><el-icon><Reading /></el-icon></span>
              <div>
                <strong>Private student history</strong>
                <span>Reopen earlier questions and results without exposing another student's trail.</span>
              </div>
            </div>
          </div>
        </div>

        <div class="story-citation" aria-hidden="true">
          <div class="citation-top">
            <span>CS201 · Chapter 2</span>
            <span>PAGE 3</span>
          </div>
          <p>
            “<mark>Depth-first search</mark> explores a tree or graph by following one path as far as
            possible before backtracking.”
          </p>
          <div class="citation-foot">
            <span class="citation-dot"></span>
            Course material excerpt
          </div>
        </div>
      </div>

      <div class="story-footer">Java Final Project · Topic 5 · Spring Boot · Vue 3 · MySQL</div>
    </section>

    <section class="login-panel">
      <div class="login-panel-inner">
        <div class="mobile-brand-wrap">
          <BrandMark compact />
        </div>

        <div class="login-card">
          <span class="eyebrow">Welcome back</span>
          <h2>Sign in to CourseLens</h2>
          <p class="login-subtitle">Use your university account to continue to your workspace.</p>

          <el-alert
            v-if="sessionExpired"
            class="login-alert"
            title="Your session has expired. Please sign in again."
            type="warning"
            :closable="false"
            show-icon
          />
          <el-alert
            v-if="errorMessage"
            class="login-alert"
            :title="errorMessage"
            type="error"
            :closable="false"
            show-icon
          />

          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            class="login-form"
            @submit.prevent="submit"
          >
            <el-form-item label="Username" prop="username">
              <el-input
                v-model="form.username"
                size="large"
                placeholder="e.g. student"
                autocomplete="username"
                :prefix-icon="User"
              />
            </el-form-item>
            <el-form-item label="Password" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                size="large"
                placeholder="Enter your password"
                autocomplete="current-password"
                show-password
                :prefix-icon="Lock"
                @keyup.enter="submit"
              />
            </el-form-item>

            <el-button
              type="primary"
              size="large"
              native-type="submit"
              class="login-submit"
              :loading="loading"
            >
              <span>Enter workspace</span>
              <el-icon v-if="!loading" class="submit-icon"><ArrowRight /></el-icon>
            </el-button>
          </el-form>

          <div class="demo-block">
            <div class="demo-head">
              <div>
                <span class="source-label">Demo access</span>
                <p>One click fills a sample account for local evaluation.</p>
              </div>
            </div>
            <div class="demo-accounts">
              <button
                v-for="account in demoAccounts"
                :key="account.username"
                type="button"
                class="demo-account"
                :class="{ 'demo-account--active': form.username === account.username }"
                @click="fillDemo(account)"
              >
                <span class="demo-icon"><el-icon><component :is="account.icon" /></el-icon></span>
                <span class="demo-copy">
                  <strong>{{ account.role }}</strong>
                  <small>{{ account.username }}</small>
                </span>
                <el-icon class="demo-arrow"><ArrowRight /></el-icon>
              </button>
            </div>
            <p class="demo-note">
              Inactive accounts cannot sign in. Sample credentials are for local demonstration only.
            </p>
          </div>
        </div>

        <p class="login-legal">
          A course knowledge desk that stays grounded in the documents uploaded by your instructors.
        </p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  ChatLineSquare,
  CircleCheck,
  Lock,
  Reading,
  Search,
  User,
} from '@element-plus/icons-vue'
import BrandMark from '../components/BrandMark.vue'
import { authStore } from '../stores/auth'
import { getErrorMessage } from '../utils/errors'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const errorMessage = ref('')
const sessionExpired = computed(() => route.query.expired === '1')

const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: 'Enter your username.', trigger: 'blur' }],
  password: [{ required: true, message: 'Enter your password.', trigger: 'blur' }],
}

const demoAccounts = [
  { role: 'Student', username: 'student', password: 'Student@123', icon: User },
  { role: 'Instructor', username: 'instructor', password: 'Instructor@123', icon: Reading },
  { role: 'Administrator', username: 'admin', password: 'Admin@123', icon: CircleCheck },
]

function fillDemo(account) {
  form.username = account.username
  form.password = account.password
  errorMessage.value = ''
}

async function submit() {
  if (loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  errorMessage.value = ''
  try {
    const user = await authStore.login({ username: form.username, password: form.password })
    ElMessage.success(`Welcome, ${user.fullName}.`)

    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const rolePrefix = `/${user.role.toLowerCase()}/`
    const target = redirect.startsWith(rolePrefix) || redirect === '/profile' ? redirect : authStore.homePath.value
    await router.replace(target)
  } catch (error) {
    errorMessage.value = getErrorMessage(error, 'Unable to sign in. Please check your credentials and try again.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-screen {
  display: grid;
  grid-template-columns: minmax(0, 1.06fr) minmax(430px, 0.94fr);
  min-height: 100vh;
}

.login-story {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 40px 48px 30px;
  overflow: hidden;
  color: #f9f4e8;
  background:
    radial-gradient(circle at 80% 20%, rgba(23, 146, 141, 0.38), transparent 22rem),
    radial-gradient(circle at 10% 90%, rgba(214, 155, 61, 0.2), transparent 25rem),
    linear-gradient(145deg, #10233d 0%, #0a172a 58%, #102b38 100%);
}

.story-orb {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.09);
  pointer-events: none;
}

.story-orb--one {
  width: 480px;
  height: 480px;
  top: -210px;
  right: -160px;
}

.story-orb--two {
  width: 320px;
  height: 320px;
  bottom: -160px;
  left: -110px;
  border-color: rgba(200, 141, 50, 0.18);
}

.story-content {
  position: relative;
  z-index: 1;
  max-width: 630px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.story-main {
  margin-top: clamp(50px, 9vh, 104px);
}

.story-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 0.69rem;
  font-weight: 800;
  letter-spacing: 0.17em;
  text-transform: uppercase;
  color: #e1b25e;
}

.story-eyebrow::before {
  content: '';
  width: 26px;
  height: 1px;
  background: currentColor;
}

.story-main h1 {
  margin: 20px 0 22px;
  color: #fffaf0;
  font-size: clamp(2.8rem, 4.6vw, 4.65rem);
  line-height: 0.98;
  letter-spacing: -0.035em;
  font-weight: 500;
}

.story-lead {
  max-width: 520px;
  color: rgba(250, 245, 234, 0.72);
  font-size: 1.03rem;
  line-height: 1.75;
}

.story-points {
  display: flex;
  flex-direction: column;
  gap: 18px;
  margin-top: 38px;
  max-width: 500px;
}

.story-point {
  display: flex;
  gap: 13px;
  align-items: flex-start;
}

.point-icon {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  flex: 0 0 auto;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.11);
  color: #f2c875;
  font-size: 17px;
}

.story-point strong {
  display: block;
  color: #fffaf0;
  font-size: 0.88rem;
  font-weight: 650;
}

.story-point span:not(.point-icon) {
  display: block;
  margin-top: 4px;
  color: rgba(250, 245, 234, 0.52);
  font-size: 0.78rem;
  line-height: 1.5;
}

.story-citation {
  align-self: flex-start;
  width: 300px;
  margin-top: 28px;
  padding: 18px;
  border-radius: 16px;
  background: rgba(255, 252, 243, 0.965);
  color: var(--ink-900);
  box-shadow: 0 22px 50px rgba(0, 0, 0, 0.3);
  transform: rotate(-1.2deg);
  z-index: 2;
}

.citation-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 0.6rem;
  font-weight: 800;
  letter-spacing: 0.09em;
  text-transform: uppercase;
  color: var(--teal);
}

.story-citation p {
  margin: 12px 0;
  font-family: var(--font-display);
  font-size: 0.95rem;
  line-height: 1.55;
  color: var(--ink-900);
}

.citation-foot {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--ink-500);
  font-size: 0.66rem;
}

.citation-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--amber);
}

.story-footer {
  position: relative;
  z-index: 1;
  padding-top: 28px;
  font-size: 0.68rem;
  letter-spacing: 0.04em;
  color: rgba(250, 245, 234, 0.32);
}

.login-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 44px 42px;
  min-width: 0;
}

.login-panel-inner {
  width: 100%;
  max-width: 470px;
}

.mobile-brand-wrap {
  display: none;
}

.login-card {
  padding: 8px 0;
}

.login-card h2 {
  margin: 16px 0 10px;
  color: var(--ink-950);
  font-size: 2.25rem;
  font-weight: 600;
}

.login-subtitle {
  margin-bottom: 28px;
  color: var(--ink-600);
  line-height: 1.65;
}

.login-alert {
  margin-bottom: 16px;
}

.login-form {
  margin-top: 5px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 17px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 7px;
  font-size: 0.75rem;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ink-600);
}

.login-form :deep(.el-input__wrapper) {
  min-height: 49px;
  border-radius: 13px;
  background: rgba(255, 253, 248, 0.88);
}

.login-submit {
  width: 100%;
  height: 50px;
  margin-top: 8px;
  border-radius: 13px;
  font-size: 0.92rem;
  letter-spacing: 0.01em;
}

.submit-icon {
  margin-left: 8px;
}

.demo-block {
  margin-top: 34px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}

.demo-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 13px;
}

.demo-head p {
  margin: 5px 0 0;
  color: var(--ink-500);
  font-size: 0.76rem;
}

.demo-accounts {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 9px;
}

.demo-account {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 13px;
  background: rgba(255, 253, 248, 0.62);
  color: var(--ink-800);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s ease, background 0.15s ease, transform 0.15s ease;
}

.demo-account:hover {
  border-color: var(--indigo);
  background: var(--surface);
  transform: translateY(-1px);
}

.demo-account--active {
  border-color: var(--indigo);
  background: var(--indigo-soft);
}

.demo-icon {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 9px;
  background: var(--surface);
  color: var(--teal);
  border: 1px solid var(--line);
  font-size: 14px;
}

.demo-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.demo-copy strong {
  font-size: 0.73rem;
  line-height: 1.2;
}

.demo-copy small {
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.7rem;
}

.demo-arrow {
  display: none;
}

.demo-note {
  margin: 13px 0 0;
  color: var(--ink-500);
  font-size: 0.7rem;
  line-height: 1.5;
}

.login-legal {
  margin: 32px 0 0;
  color: var(--ink-500);
  font-size: 0.7rem;
  line-height: 1.6;
}

@media (max-width: 1120px) {
  .story-citation {
    display: none;
  }
}

@media (max-height: 920px) and (min-width: 981px) {
  .story-citation {
    display: none;
  }

  .story-main {
    margin-top: 46px;
  }

  .story-points {
    gap: 14px;
    margin-top: 28px;
  }
}

@media (max-width: 980px) {
  .login-screen {
    grid-template-columns: 1fr;
  }

  .login-story {
    padding: 32px 28px 50px;
  }

  .story-main {
    margin-top: 44px;
  }

  .story-main h1 {
    font-size: clamp(2.5rem, 8vw, 3.8rem);
  }

  .story-points {
    display: none;
  }

  .login-panel {
    padding: 34px 24px 48px;
  }

  .mobile-brand-wrap {
    display: block;
    margin-bottom: 34px;
  }
}

@media (max-width: 560px) {
  .login-story {
    padding: 28px 22px 38px;
  }

  .story-main h1 {
    font-size: 2.55rem;
  }

  .story-lead {
    font-size: 0.94rem;
  }

  .demo-accounts {
    grid-template-columns: 1fr;
  }

  .demo-account {
    flex-direction: row;
    align-items: center;
  }

  .demo-copy {
    flex: 1;
  }

  .demo-arrow {
    display: block;
    color: var(--ink-400);
  }

  .login-panel {
    padding: 26px 18px 40px;
  }

  .login-card h2 {
    font-size: 1.95rem;
  }
}
</style>
