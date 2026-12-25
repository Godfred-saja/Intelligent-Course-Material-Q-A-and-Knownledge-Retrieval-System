<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">People & access</span>
        <h1>Role management</h1>
        <p>
          Roles define what an account can do. The system authority names are fixed, while their
          display labels and descriptions can be adjusted to match your institution's language.
        </p>
      </div>
    </div>

    <el-alert
      class="role-note"
      type="info"
      :closable="false"
      show-icon
      title="Permissions are enforced on the server."
      description="Changing a label does not change permissions. Use User management to assign an account to a different role; every protected API still checks the stored authority."
    />

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadRoles">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="role-grid">
      <article v-for="role in roles" :key="role.id" class="role-card surface-card rise-in">
        <div class="role-head">
          <span class="role-icon"><el-icon><component :is="roleIcon(role.name)" /></el-icon></span>
          <span class="authority-code">{{ role.name }}</span>
        </div>
        <h2>{{ role.displayName }}</h2>
        <p class="role-description">{{ role.description }}</p>

        <ul class="role-permissions">
          <li v-for="permission in permissionsFor(role.name)" :key="permission">
            <el-icon><CircleCheck /></el-icon>
            <span>{{ permission }}</span>
          </li>
        </ul>

        <div class="role-foot">
          <span class="user-count">
            <strong>{{ role.userCount }}</strong>
            {{ role.userCount === 1 ? 'account' : 'accounts' }}
          </span>
          <el-button @click="openEdit(role)">
            <el-icon><EditPen /></el-icon>
            Edit label
          </el-button>
        </div>
      </article>
    </div>

    <el-dialog v-model="dialogVisible" title="Edit role label" width="540px" @closed="resetForm">
      <el-alert v-if="formError" class="mb-2" type="error" :closable="false" show-icon :title="formError" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="System authority">
          <el-input :model-value="editingRole?.name" disabled />
          <p class="field-help">This value is used by the backend permission checks and cannot be renamed.</p>
        </el-form-item>
        <el-form-item label="Display name" prop="displayName">
          <el-input v-model="form.displayName" maxlength="80" show-word-limit />
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="saveRole">Save label</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  CircleCheck,
  EditPen,
  Key,
  Reading,
  UserFilled,
} from '@element-plus/icons-vue'
import { adminApi } from '../../api/admin'
import { getErrorMessage } from '../../utils/errors'

const loading = ref(false)
const error = ref('')
const roles = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const formError = ref('')
const editingRole = ref(null)
const formRef = ref(null)

const form = reactive({
  displayName: '',
  description: '',
})

const rules = {
  displayName: [
    { required: true, message: 'Enter a display name.', trigger: 'blur' },
    { max: 80, message: 'Use at most 80 characters.', trigger: 'blur' },
  ],
  description: [
    { required: true, message: 'Enter a description.', trigger: 'blur' },
    { max: 255, message: 'Use at most 255 characters.', trigger: 'blur' },
  ],
}

const permissionMap = {
  ADMIN: [
    'Create and manage all user accounts',
    'Assign roles and edit role labels',
    'Manage course categories and courses',
    'Oversee every document, FAQ and query',
  ],
  INSTRUCTOR: [
    'Upload and manage materials in own courses',
    'Curate FAQs for assigned courses',
    'Search the content of own courses',
    'Review anonymous query insights for own courses',
  ],
  STUDENT: [
    'Browse courses and active materials',
    'Ask questions and view cited passages',
    'Keep a private query history',
    'Download active processed documents',
  ],
}

onMounted(loadRoles)

async function loadRoles() {
  loading.value = true
  error.value = ''
  try {
    roles.value = await adminApi.getRoles()
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load roles.')
  } finally {
    loading.value = false
  }
}

function permissionsFor(name) {
  return permissionMap[name] || []
}

function roleIcon(name) {
  if (name === 'ADMIN') return Key
  if (name === 'INSTRUCTOR') return Reading
  if (name === 'STUDENT') return UserFilled
  return ChatDotRound
}

function openEdit(role) {
  editingRole.value = role
  form.displayName = role.displayName
  form.description = role.description
  formError.value = ''
  dialogVisible.value = true
}

function resetForm() {
  editingRole.value = null
  formError.value = ''
  form.displayName = ''
  form.description = ''
  formRef.value?.clearValidate()
}

async function saveRole() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  formError.value = ''
  try {
    const updated = await adminApi.updateRole(editingRole.value.id, {
      displayName: form.displayName,
      description: form.description,
    })
    const index = roles.value.findIndex((role) => role.id === updated.id)
    if (index >= 0) roles.value[index] = updated
    ElMessage.success('Role label updated.')
    dialogVisible.value = false
  } catch (requestError) {
    formError.value = getErrorMessage(requestError, 'Could not update the role.')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.role-note {
  margin-bottom: 22px;
}

.role-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
  align-items: stretch;
}

.role-card {
  display: flex;
  flex-direction: column;
  padding: 26px;
}

.role-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 17px;
}

.role-icon {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 21px;
}

.authority-code {
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.62rem;
  font-weight: 700;
  letter-spacing: 0.07em;
}

.role-card h2 {
  margin: 0 0 9px;
  font-size: 1.55rem;
}

.role-description {
  min-height: 68px;
  margin-bottom: 18px;
  color: var(--ink-600);
  font-size: 0.83rem;
  line-height: 1.62;
}

.role-permissions {
  display: flex;
  flex-direction: column;
  gap: 9px;
  flex: 1;
  margin: 0 0 22px;
  padding: 16px 0 0;
  border-top: 1px solid var(--line);
  list-style: none;
}

.role-permissions li {
  display: flex;
  gap: 7px;
  align-items: flex-start;
  color: var(--ink-600);
  font-size: 0.76rem;
  line-height: 1.45;
}

.role-permissions .el-icon {
  flex: 0 0 auto;
  margin-top: 1px;
  color: var(--teal);
  font-size: 13px;
}

.role-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 15px;
  border-top: 1px solid var(--line);
}

.user-count {
  display: flex;
  flex-direction: column;
  color: var(--ink-500);
  font-size: 0.67rem;
  line-height: 1.3;
}

.user-count strong {
  color: var(--ink-900);
  font-family: var(--font-display);
  font-size: 1.3rem;
  font-weight: 600;
}

.field-help {
  margin: 7px 0 0;
  color: var(--ink-500);
  font-size: 0.72rem;
  line-height: 1.5;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1020px) {
  .role-grid {
    grid-template-columns: 1fr;
  }

  .role-description {
    min-height: 0;
  }
}
</style>
