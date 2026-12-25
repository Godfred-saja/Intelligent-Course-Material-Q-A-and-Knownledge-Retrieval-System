<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">People & access</span>
        <h1>User management</h1>
        <p>Create accounts, assign roles and deactivate access. Passwords are stored only as BCrypt hashes and never shown again.</p>
      </div>
      <el-button type="primary" size="large" @click="openCreate">
        <el-icon><UserFilled /></el-icon>
        <span>Add user</span>
      </el-button>
    </div>

    <section class="surface-card filter-panel">
      <el-input
        v-model="filters.search"
        placeholder="Search username, name or email"
        :prefix-icon="Search"
        clearable
        class="filter-search"
        @keyup.enter="loadUsers"
        @clear="loadUsers"
      />
      <el-select v-model="filters.role" placeholder="All roles" clearable class="filter-role" @change="loadUsers">
        <el-option v-for="role in roles" :key="role.name" :label="role.displayName" :value="role.name" />
      </el-select>
      <el-button type="primary" plain @click="loadUsers">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
      <span class="filter-count">{{ users.length }} {{ users.length === 1 ? 'account' : 'accounts' }}</span>
    </section>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadUsers">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="table-shell">
      <el-table v-if="users.length > 0" :data="users" style="width: 100%">
        <el-table-column label="Account" min-width="260">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="user-avatar">{{ initials(row.fullName) }}</span>
              <div>
                <strong>
                  {{ row.fullName }}
                  <span v-if="row.id === currentUserId" class="self-badge">You</span>
                </strong>
                <span class="username">@{{ row.username }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Email" min-width="230">
          <template #default="{ row }">
            <span class="email-cell">{{ row.email }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Role" width="150">
          <template #default="{ row }">
            <StatusChip :label="row.roleDisplayName" :tone="roleTone(row.role)" />
          </template>
        </el-table-column>
        <el-table-column label="Active" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.active"
              :disabled="row.id === currentUserId || switchingId === row.id"
              aria-label="Account active"
              @change="toggleActive(row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="185" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text type="primary" size="small" @click="openEdit(row)">
                <el-icon><EditPen /></el-icon>
                Edit
              </el-button>
              <el-button v-if="!row.active" text type="danger" size="small" @click="removeUser(row)">
                <el-icon><Delete /></el-icon>
                Delete
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-else-if="!loading" class="empty-panel table-empty">
        <div class="empty-icon"><el-icon><User /></el-icon></div>
        <h3>No accounts match those filters</h3>
        <p>Try a different search or role filter.</p>
        <el-button @click="resetFilters">Clear filters</el-button>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? 'Edit user account' : 'Create user account'"
      width="640px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-alert v-if="formError" class="mb-2" type="error" :closable="false" show-icon :title="formError" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-two">
          <el-form-item label="Username" prop="username">
            <el-input v-model="form.username" :disabled="Boolean(editingId)" maxlength="60" placeholder="e.g. kofi.asare" />
          </el-form-item>
          <el-form-item label="Role" prop="roleName">
            <el-select v-model="form.roleName" :disabled="editingSelf" placeholder="Choose a role" class="w-full">
              <el-option v-for="role in roles" :key="role.name" :label="role.displayName" :value="role.name" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="Full name" prop="fullName">
          <el-input v-model="form.fullName" maxlength="120" />
        </el-form-item>
        <el-form-item label="Email address" prop="email">
          <el-input v-model="form.email" maxlength="160" />
        </el-form-item>
        <el-form-item :label="editingId ? 'New password (optional)' : 'Password'" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            maxlength="100"
            :placeholder="editingId ? 'Leave blank to keep the current password' : 'At least 8 characters'"
            autocomplete="new-password"
            :prefix-icon="Lock"
          />
        </el-form-item>
        <el-form-item label="Account status">
          <div class="active-row">
            <el-switch v-model="form.active" :disabled="editingSelf" active-text="Active" inactive-text="Inactive" />
            <span class="field-help">
              {{ editingSelf ? 'You cannot deactivate your own account or remove your own administrator role.' : 'Inactive accounts cannot sign in.' }}
            </span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="saveUser">
            {{ editingId ? 'Save changes' : 'Create account' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, EditPen, Lock, Search, User, UserFilled } from '@element-plus/icons-vue'
import StatusChip from '../../components/StatusChip.vue'
import { adminApi } from '../../api/admin'
import { authStore } from '../../stores/auth'
import { getErrorMessage } from '../../utils/errors'
import { initials } from '../../utils/format'
import { ROLE_TONES } from '../../utils/labels'

const currentUserId = computed(() => authStore.state.user?.id)
const loading = ref(false)
const error = ref('')
const users = ref([])
const roles = ref([])
const switchingId = ref(null)
const dialogVisible = ref(false)
const editingId = ref(null)
const editingSelf = ref(false)
const saving = ref(false)
const formError = ref('')
const formRef = ref(null)

const filters = reactive({
  search: '',
  role: '',
})

const form = reactive({
  username: '',
  fullName: '',
  email: '',
  roleName: '',
  active: true,
  password: '',
})

const rules = {
  username: [
    { required: true, message: 'Enter a username.', trigger: 'blur' },
    { min: 3, max: 60, message: 'Use 3–60 characters.', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9._-]+$/, message: 'Use letters, numbers, dots, dashes or underscores.', trigger: 'blur' },
  ],
  fullName: [
    { required: true, message: 'Enter the full name.', trigger: 'blur' },
    { max: 120, message: 'Use at most 120 characters.', trigger: 'blur' },
  ],
  email: [
    { required: true, message: 'Enter an email address.', trigger: 'blur' },
    { type: 'email', message: 'Enter a valid email address.', trigger: ['blur', 'change'] },
  ],
  roleName: [{ required: true, message: 'Choose a role.', trigger: 'change' }],
  password: [{ validator: validatePassword, trigger: 'blur' }],
}

onMounted(async () => {
  await loadRoles()
  await loadUsers()
})

async function loadRoles() {
  try {
    roles.value = await adminApi.getRoles()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not load roles.'))
  }
}

async function loadUsers() {
  loading.value = true
  error.value = ''
  try {
    const params = {}
    if (filters.search.trim()) params.search = filters.search.trim()
    if (filters.role) params.role = filters.role
    users.value = await adminApi.getUsers(params)
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load user accounts.')
  } finally {
    loading.value = false
  }
}

function roleTone(role) {
  return ROLE_TONES[role] || 'muted'
}

function resetFilters() {
  filters.search = ''
  filters.role = ''
  loadUsers()
}

function validatePassword(rule, value, callback) {
  if (!editingId.value) {
    if (!value) {
      callback(new Error('Enter a password for the new account.'))
    } else if (value.length < 8 || value.length > 100) {
      callback(new Error('Password must be 8–100 characters.'))
    } else {
      callback()
    }
    return
  }
  if (value && (value.length < 8 || value.length > 100)) {
    callback(new Error('New password must be 8–100 characters.'))
  } else {
    callback()
  }
}

function openCreate() {
  editingId.value = null
  editingSelf.value = false
  Object.assign(form, {
    username: '',
    fullName: '',
    email: '',
    roleName: '',
    active: true,
    password: '',
  })
  formError.value = ''
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  editingSelf.value = row.id === currentUserId.value
  Object.assign(form, {
    username: row.username,
    fullName: row.fullName,
    email: row.email,
    roleName: row.role,
    active: row.active,
    password: '',
  })
  formError.value = ''
  dialogVisible.value = true
}

function resetForm() {
  editingId.value = null
  editingSelf.value = false
  formError.value = ''
  formRef.value?.clearValidate()
}

async function saveUser() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      fullName: form.fullName,
      email: form.email,
      roleName: form.roleName,
      active: form.active,
    }
    if (form.password) payload.password = form.password

    let saved
    if (editingId.value) {
      saved = await adminApi.updateUser(editingId.value, payload)
      ElMessage.success('User account updated.')
      if (saved.id === currentUserId.value) {
        authStore.setUser(saved)
      }
    } else {
      saved = await adminApi.createUser({ ...payload, username: form.username, password: form.password })
      ElMessage.success('User account created.')
    }
    dialogVisible.value = false
    await loadUsers()
  } catch (requestError) {
    formError.value = getErrorMessage(requestError, 'Could not save the user account.')
  } finally {
    saving.value = false
  }
}

async function removeUser(row) {
  try {
    await ElMessageBox.confirm(
      'This permanently removes the inactive account. Accounts referenced by courses, documents, FAQs or query history cannot be deleted.',
      `Delete ${row.fullName}?`,
      { confirmButtonText: 'Delete account', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await adminApi.deleteUser(row.id)
    ElMessage.success('User account deleted.')
    await loadUsers()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete the user account.'))
  }
}

async function toggleActive(row) {
  const desired = row.active
  if (!desired) {
    try {
      await ElMessageBox.confirm(
        `Deactivate ${row.fullName}? They will no longer be able to sign in until reactivated.`,
        'Deactivate account?',
        { confirmButtonText: 'Deactivate', cancelButtonText: 'Keep active', type: 'warning' },
      )
    } catch {
      row.active = true
      return
    }
  }

  switchingId.value = row.id
  try {
    const updated = await adminApi.setUserActive(row.id, desired)
    Object.assign(row, updated)
    ElMessage.success(desired ? 'Account reactivated.' : 'Account deactivated.')
  } catch (requestError) {
    row.active = !desired
    ElMessage.error(getErrorMessage(requestError, 'Could not change the account status.'))
  } finally {
    switchingId.value = null
  }
}
</script>

<style scoped>
.filter-panel {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding: 14px 16px;
  margin-bottom: 18px;
  border-radius: var(--radius);
}

.filter-search {
  flex: 1;
  min-width: 250px;
}

.filter-role {
  width: 180px;
}

.filter-count {
  margin-left: auto;
  color: var(--ink-500);
  font-size: 0.72rem;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.user-avatar {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 0.72rem;
  font-weight: 800;
}

.user-cell > div {
  min-width: 0;
}

.user-cell strong {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  color: var(--ink-900);
  font-size: 0.86rem;
  line-height: 1.4;
}

.self-badge {
  padding: 2px 6px;
  border-radius: 5px;
  background: var(--amber-soft);
  color: var(--amber-deep);
  font-family: var(--font-mono);
  font-size: 0.58rem;
  font-weight: 700;
}

.username {
  display: block;
  margin-top: 3px;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.66rem;
}

.email-cell {
  color: var(--ink-600);
  font-size: 0.78rem;
  overflow-wrap: anywhere;
}

.table-empty {
  border: 0;
  border-radius: 0;
}

.form-two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.active-row {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.field-help {
  color: var(--ink-500);
  font-size: 0.7rem;
  line-height: 1.5;
}

.row-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px;
}

.row-actions .el-button {
  margin-left: 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 760px) {
  .filter-search,
  .filter-role {
    width: 100%;
  }

  .filter-count {
    margin-left: 0;
  }

  .form-two {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
