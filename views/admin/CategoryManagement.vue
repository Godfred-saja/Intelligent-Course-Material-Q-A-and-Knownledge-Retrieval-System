<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Academic catalogue</span>
        <h1>Course categories</h1>
        <p>Group courses into clear subject areas. A category can only be deleted when no course still belongs to it.</p>
      </div>
      <el-button type="primary" size="large" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>Add category</span>
      </el-button>
    </div>

    <section class="surface-card filter-panel">
      <el-input
        v-model="search"
        placeholder="Search categories"
        :prefix-icon="Search"
        clearable
        class="filter-search"
      />
      <span class="filter-count">{{ filteredCategories.length }} {{ filteredCategories.length === 1 ? 'category' : 'categories' }}</span>
    </section>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadCategories">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="table-shell">
      <el-table v-if="filteredCategories.length > 0" :data="filteredCategories" style="width: 100%">
        <el-table-column label="Category" min-width="240">
          <template #default="{ row }">
            <div class="category-cell">
              <span class="category-icon"><el-icon><CollectionTag /></el-icon></span>
              <strong>{{ row.name }}</strong>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Description" min-width="330">
          <template #default="{ row }">
            <span class="description-cell">{{ row.description || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Courses" width="120" align="center">
          <template #default="{ row }">
            <span class="count-pill">{{ row.courseCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="165" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text type="primary" size="small" @click="openEdit(row)">
                <el-icon><EditPen /></el-icon>
                Edit
              </el-button>
              <el-button text type="danger" size="small" @click="removeCategory(row)">
                <el-icon><Delete /></el-icon>
                Delete
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-else-if="!loading" class="empty-panel table-empty">
        <div class="empty-icon"><el-icon><CollectionTag /></el-icon></div>
        <h3>{{ search ? 'No categories match that search' : 'No categories yet' }}</h3>
        <p>Create a category so courses can be organised for students and instructors.</p>
        <el-button v-if="search" @click="search = ''">Clear search</el-button>
        <el-button v-else type="primary" @click="openCreate">Add category</el-button>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit category' : 'Add category'" width="520px" @closed="resetForm">
      <el-alert v-if="formError" class="mb-2" type="error" :closable="false" show-icon :title="formError" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="Category name" prop="name">
          <el-input v-model="form.name" maxlength="80" show-word-limit placeholder="e.g. Computer Science" />
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="save">Save category</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CollectionTag, Delete, EditPen, Plus, Search } from '@element-plus/icons-vue'
import { adminApi } from '../../api/admin'
import { catalogApi } from '../../api/catalog'
import { getErrorMessage } from '../../utils/errors'

const loading = ref(false)
const error = ref('')
const categories = ref([])
const search = ref('')
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const formRef = ref(null)

const form = reactive({
  name: '',
  description: '',
})

const rules = {
  name: [
    { required: true, message: 'Enter a category name.', trigger: 'blur' },
    { max: 80, message: 'Use at most 80 characters.', trigger: 'blur' },
  ],
  description: [{ max: 255, message: 'Use at most 255 characters.', trigger: 'blur' }],
}

const filteredCategories = computed(() => {
  const term = search.value.trim().toLowerCase()
  if (!term) return categories.value
  return categories.value.filter((category) =>
    `${category.name} ${category.description || ''}`.toLowerCase().includes(term),
  )
})

onMounted(loadCategories)

async function loadCategories() {
  loading.value = true
  error.value = ''
  try {
    categories.value = await catalogApi.getCategories()
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load categories.')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  formError.value = ''
  dialogVisible.value = true
}

function openEdit(category) {
  editingId.value = category.id
  form.name = category.name
  form.description = category.description || ''
  formError.value = ''
  dialogVisible.value = true
}

function resetForm() {
  editingId.value = null
  formError.value = ''
  form.name = ''
  form.description = ''
  formRef.value?.clearValidate()
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  formError.value = ''
  try {
    const payload = { name: form.name, description: form.description || null }
    if (editingId.value) {
      await adminApi.updateCategory(editingId.value, payload)
      ElMessage.success('Category updated.')
    } else {
      await adminApi.createCategory(payload)
      ElMessage.success('Category created.')
    }
    dialogVisible.value = false
    await loadCategories()
  } catch (requestError) {
    formError.value = getErrorMessage(requestError, 'Could not save the category.')
  } finally {
    saving.value = false
  }
}

async function removeCategory(category) {
  if (category.courseCount > 0) {
    ElMessage.warning('Reassign or remove the courses in this category before deleting it.')
    return
  }
  try {
    await ElMessageBox.confirm(
      'This permanently deletes the empty category. This cannot be undone.',
      `Delete “${category.name}”?`,
      { confirmButtonText: 'Delete category', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }

  try {
    await adminApi.deleteCategory(category.id)
    ElMessage.success('Category deleted.')
    await loadCategories()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete the category.'))
  }
}
</script>

<style scoped>
.filter-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  margin-bottom: 18px;
  border-radius: var(--radius);
}

.filter-search {
  width: 320px;
  max-width: 100%;
}

.filter-count {
  color: var(--ink-500);
  font-size: 0.73rem;
}

.category-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.category-icon {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--teal-soft);
  color: var(--teal);
  font-size: 16px;
}

.category-cell strong {
  color: var(--ink-900);
  font-size: 0.88rem;
}

.description-cell {
  color: var(--ink-600);
  font-size: 0.79rem;
  line-height: 1.5;
}

.count-pill {
  display: inline-grid;
  place-items: center;
  min-width: 31px;
  height: 28px;
  padding: 0 8px;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
}

.row-actions {
  display: flex;
  gap: 2px;
}

.row-actions .el-button {
  margin-left: 0;
}

.table-empty {
  border: 0;
  border-radius: 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 600px) {
  .filter-panel {
    flex-direction: column;
    align-items: stretch;
  }

  .filter-search {
    width: 100%;
  }
}
</style>
