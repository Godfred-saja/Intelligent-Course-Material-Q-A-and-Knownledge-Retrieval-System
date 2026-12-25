<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Account settings</span>
        <h1>Your profile</h1>
        <p>Keep your contact details current and manage the password for your CourseLens account.</p>
      </div>
    </div>

    <div class="profile-grid">
      <section class="identity-card surface-card rise-in">
        <div class="identity-avatar">{{ initials(user?.fullName) }}</div>
        <span class="chip" :class="`chip--${roleTone}`">{{ authStore.roleLabel.value }}</span>
        <h2>{{ user?.fullName }}</h2>
        <p class="identity-username">@{{ user?.username }}</p>

        <div class="identity-rows">
          <div class="identity-row">
            <span class="identity-icon"><el-icon><Message /></el-icon></span>
            <div>
              <small>Email</small>
              <strong>{{ user?.email }}</strong>
            </div>
          </div>
          <div class="identity-row">
            <span class="identity-icon"><el-icon><UserFilled /></el-icon></span>
            <div>
              <small>Role</small>
              <strong>{{ authStore.roleLabel.value }}</strong>
            </div>
          </div>
          <div class="identity-row">
            <span class="identity-icon"><el-icon><CircleCheck /></el-icon></span>
            <div>
              <small>Account status</small>
              <strong>{{ user?.active ? 'Active' : 'Inactive' }}</strong>
            </div>
          </div>
        </div>

        <p class="identity-note">
          Role and account status are maintained by an administrator. You can update your name,
          email and password here.
        </p>
      </section>

      <section class="forms-column">
        <div class="surface-card form-card rise-in rise-in-delay-1">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Personal details</span>
              <h3>Profile information</h3>
            </div>
          </div>

          <el-form
            ref="profileFormRef"
            :model="profileForm"
            :rules="profileRules"
            label-position="top"
            @submit.prevent="saveProfile"
          >
            <el-form-item label="Full name" prop="fullName">
              <el-input v-model="profileForm.fullName" size="large" maxlength="120" />
            </el-form-item>
            <el-form-item label="Email address" prop="email">
              <el-input v-model="profileForm.email" size="large" maxlength="160" />
            </el-form-item>
            <div class="form-actions">
              <el-button type="primary" size="large" native-type="submit" :loading="savingProfile">
                Save changes
              </el-button>
            </div>
          </el-form>
        </div>

        <div class="surface-card form-card rise-in rise-in-delay-2">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Security</span>
              <h3>Change password</h3>
            </div>
          </div>

          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-position="top"
            @submit.prevent="savePassword"
          >
            <el-form-item label="Current password" prop="currentPassword">
              <el-input
                v-model="passwordForm.currentPassword"
                type="password"
                size="large"
                show-password
                autocomplete="current-password"
                :prefix-icon="Lock"
              />
            </el-form-item>
            <div class="password-pair">
              <el-form-item label="New password" prop="newPassword">
                <el-input
                  v-model="passwordForm.newPassword"
                  type="password"
                  size="large"
                  show-password
                  autocomplete="new-password"
                  :prefix-icon="Key"
                />
              </el-form-item>
              <el-form-item label="Confirm new password" prop="confirmPassword">
                <el-input
                  v-model="passwordForm.confirmPassword"
                  type="password"
                  size="large"
                  show-password
                  autocomplete="new-password"
                  :prefix-icon="Key"
                />
              </el-form-item>
            </div>
            <p class="form-hint">Use at least 8 characters. New passwords must differ from the current one.</p>
            <div class="form-actions">
              <el-button type="primary" size="large" native-type="submit" :loading="savingPassword">
                Update password
              </el-button>
            </div>
          </el-form>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheck, Key, Lock, Message, UserFilled } from '@element-plus/icons-vue'
import { authApi } from '../api/auth'
import { authStore } from '../stores/auth'
import { getErrorMessage } from '../utils/errors'
import { initials } from '../utils/format'
import { ROLE_TONES } from '../utils/labels'

const user = computed(() => authStore.state.user)
const roleTone = computed(() => ROLE_TONES[authStore.role.value] || 'muted')

const profileFormRef = ref(null)
const passwordFormRef = ref(null)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = reactive({
  fullName: user.value?.fullName || '',
  email: user.value?.email || '',
})

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const profileRules = {
  fullName: [{ required: true, message: 'Enter your full name.', trigger: 'blur' }],
  email: [
    { required: true, message: 'Enter your email address.', trigger: 'blur' },
    { type: 'email', message: 'Enter a valid email address.', trigger: ['blur', 'change'] },
  ],
}

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('Confirm your new password.'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('The two new passwords do not match.'))
  } else {
    callback()
  }
}

const passwordRules = {
  currentPassword: [{ required: true, message: 'Enter your current password.', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'Enter a new password.', trigger: 'blur' },
    { min: 8, max: 100, message: 'Use 8–100 characters.', trigger: 'blur' },
  ],
  confirmPassword: [{ validator: validateConfirm, trigger: 'blur' }],
}

async function saveProfile() {
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingProfile.value = true
  try {
    const updated = await authApi.updateProfile({
      fullName: profileForm.fullName,
      email: profileForm.email,
    })
    authStore.setUser(updated)
    profileForm.fullName = updated.fullName
    profileForm.email = updated.email
    ElMessage.success('Profile details saved.')
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not save your profile.'))
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingPassword.value = true
  try {
    await authApi.changePassword({
      currentPassword: passwordForm.currentPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordForm.currentPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordFormRef.value.clearValidate()
    ElMessage.success('Password updated. Use it the next time you sign in.')
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not update your password.'))
  } finally {
    savingPassword.value = false
  }
}
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.identity-card {
  padding: 30px 26px;
  text-align: center;
  background:
    radial-gradient(circle at 50% 0%, rgba(20, 125, 122, 0.1), transparent 15rem),
    var(--surface);
}

.identity-avatar {
  width: 84px;
  height: 84px;
  margin: 0 auto 16px;
  display: grid;
  place-items: center;
  border-radius: 26px;
  background: linear-gradient(140deg, var(--ink-800), var(--teal));
  color: #fff8e9;
  font-family: var(--font-display);
  font-size: 1.75rem;
  box-shadow: 0 14px 30px rgba(18, 37, 63, 0.22);
}

.identity-card h2 {
  margin: 14px 0 3px;
  font-size: 1.6rem;
  color: var(--ink-950);
  overflow-wrap: anywhere;
}

.identity-username {
  margin: 0 0 24px;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.75rem;
}

.identity-rows {
  display: flex;
  flex-direction: column;
  gap: 12px;
  text-align: left;
  padding: 18px 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.identity-row {
  display: flex;
  gap: 11px;
  align-items: flex-start;
}

.identity-icon {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 14px;
}

.identity-row div {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.identity-row small {
  color: var(--ink-500);
  font-size: 0.67rem;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  font-weight: 700;
}

.identity-row strong {
  color: var(--ink-800);
  font-size: 0.8rem;
  line-height: 1.35;
  overflow-wrap: anywhere;
}

.identity-note {
  margin: 18px 0 0;
  color: var(--ink-500);
  font-size: 0.72rem;
  line-height: 1.6;
  text-align: left;
}

.forms-column {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-card {
  padding: 26px 28px;
}

.form-card .section-title-row {
  margin-bottom: 12px;
}

.form-card h3 {
  margin-top: 8px;
  font-size: 1.3rem;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 4px;
}

.password-pair {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.form-hint {
  margin: 2px 0 18px;
  color: var(--ink-500);
  font-size: 0.74rem;
}

@media (max-width: 980px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }

  .identity-card {
    display: grid;
    grid-template-columns: 84px 1fr;
    text-align: left;
    column-gap: 18px;
    align-items: center;
  }

  .identity-avatar {
    grid-row: span 3;
    margin: 0;
  }

  .identity-card .chip {
    justify-self: start;
  }

  .identity-card h2 {
    margin: 0;
  }

  .identity-username {
    margin: 0 0 8px;
  }

  .identity-rows,
  .identity-note {
    grid-column: 1 / -1;
  }
}

@media (max-width: 620px) {
  .identity-card {
    display: block;
    text-align: center;
  }

  .identity-avatar {
    margin: 0 auto 14px;
  }

  .identity-card .chip {
    justify-self: auto;
  }

  .identity-rows,
  .identity-note {
    text-align: left;
  }

  .form-card {
    padding: 22px 18px;
  }

  .password-pair {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .form-actions .el-button {
    width: 100%;
  }
}
</style>
