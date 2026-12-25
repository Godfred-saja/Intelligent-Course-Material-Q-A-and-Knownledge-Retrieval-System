<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Academic catalogue</span>
        <h1>Course management</h1>
        <p>Create courses, assign an instructor and category, and keep the catalogue current. Courses with materials or FAQs cannot be deleted until those records are removed.</p>
      </div>
      <el-button type="primary" size="large" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>Add course</span>
      </el-button>
    </div>

    <section class="surface-card filter-panel">
      <el-input
        v-model="search"
        placeholder="Search code, title or instructor"
        :prefix-icon="Search"
        clearable
        class="filter-search"
      />
      <el-select v-model="categoryFilter" placeholder="All categories" clearable class="filter-select">
        <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
      </el-select>
      <span class="filter-count">{{ filteredCourses.length }} {{ filteredCourses.length === 1 ? 'course' : 'courses' }}</span>
    </section>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadData">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="table-shell">
      <el-table v-if="filteredCourses.length > 0" :data="filteredCourses" style="width: 100%">
        <el-table-column label="Course" min-width="280">
          <template #default="{ row }">
            <div class="course-cell">
              <span class="course-code">{{ row.code }}</span>
              <div>
                <strong>{{ row.title }}</strong>
                <span>{{ row.categoryName }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Instructor" min-width="190">
          <template #default="{ row }">
            <span class="instructor-cell"><el-icon><User /></el-icon>{{ row.instructorName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Materials" width="115" align="center">
          <template #default="{ row }">
            <span class="count-pill">{{ row.activeDocumentCount }} / {{ row.documentCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="FAQs" width="90" align="center">
          <template #default="{ row }">
            <span class="count-pill count-pill--teal">{{ row.activeFaqCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="165" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text type="primary" size="small" @click="openEdit(row)">
                <el-icon><EditPen /></el-icon>
                Edit
              </el-button>
              <el-tooltip
                :disabled="row.documentCount === 0 && row.faqCount === 0"
                content="Remove this course's documents and FAQs first."
                placement="top"
              >
                <span>
                  <el-button
                    text
                    type="danger"
                    size="small"
                    :disabled="row.documentCount > 0 || row.faqCount > 0"
                    @click="removeCourse(row)"
                  >
                    <el-icon><Delete /></el-icon>
                    Delete
                  </el-button>
                </span>
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-else-if="!loading" class="empty-panel table-empty">
        <div class="empty-icon"><el-icon><School /></el-icon></div>
        <h3>{{ search || categoryFilter ? 'No courses match those filters' : 'No courses yet' }}</h3>
        <p>Add a course and assign it to an instructor so materials can be uploaded and searched.</p>
        <el-button v-if="search || categoryFilter" @click="clearFilters">Clear filters</el-button>
        <el-button v-else type="primary" @click="openCreate">Add the first course</el-button>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit course' : 'Add course'" width="680px" @closed="resetForm">
      <el-alert v-if="formError" class="mb-2" type="error" :closable="false" show-icon :title="formError" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-two">
          <el-form-item label="Course code" prop="code">
            <el-input v-model="form.code" maxlength="20" placeholder="e.g. CS201" />
          </el-form-item>
          <el-form-item label="Category" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="Choose a category" class="w-full">
              <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="Course title" prop="title">
          <el-input v-model="form.title" maxlength="160" show-word-limit />
        </el-form-item>
        <el-form-item label="Instructor" prop="instructorId">
          <el-select v-model="form.instructorId" placeholder="Choose an instructor" class="w-full">
            <el-option
              v-for="instructor in instructors"
              :key="instructor.id"
              :label="`${instructor.fullName}${instructor.active ? '' : ' (inactive)'}`"
              :value="instructor.id"
              :disabled="!instructor.active"
            />
          </el-select>
          <p class="field-help">Instructors can only manage documents and FAQs in courses assigned to them.</p>
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="5000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="saveCourse">
            {{ editingId ? 'Save changes' : 'Create course' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, EditPen, Plus, School, Search, User } from '@element-plus/icons-vue'
import { adminApi } from '../../api/admin'
import { catalogApi } from '../../api/catalog'
import { getErrorMessage } from '../../utils/errors'

const loading = ref(false)
const error = ref('')
const courses = ref([])
const categories = ref([])
const instructors = ref([])
const search = ref('')
const categoryFilter = ref(null)
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const formRef = ref(null)

const form = reactive({
  code: '',
  title: '',
  description: '',
  categoryId: null,
  instructorId: null,
})

const rules = {
  code: [
    { required: true, message: 'Enter a course code.', trigger: 'blur' },
    { max: 20, message: 'Use at most 20 characters.', trigger: 'blur' },
  ],
  title: [
    { required: true, message: 'Enter a course title.', trigger: 'blur' },
    { max: 160, message: 'Use at most 160 characters.', trigger: 'blur' },
  ],
  categoryId: [{ required: true, message: 'Choose a category.', trigger: 'change' }],
  instructorId: [{ required: true, message: 'Choose an instructor.', trigger: 'change' }],
}

const filteredCourses = computed(() => {
  const term = search.value.trim().toLowerCase()
  return courses.value.filter((course) => {
    const matchesCategory = !categoryFilter.value || course.categoryId === categoryFilter.value
    const haystack = `${course.code} ${course.title} ${course.instructorName} ${course.categoryName}`.toLowerCase()
    return matchesCategory && (!term || haystack.includes(term))
  })
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  error.value = ''
  try {
    const [courseData, categoryData, instructorData] = await Promise.all([
      catalogApi.getCourses(),
      catalogApi.getCategories(),
      adminApi.getUsers({ role: 'INSTRUCTOR' }),
    ])
    courses.value = courseData
    categories.value = categoryData
    instructors.value = instructorData
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load the course catalogue.')
  } finally {
    loading.value = false
  }
}

function clearFilters() {
  search.value = ''
  categoryFilter.value = null
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    code: '',
    title: '',
    description: '',
    categoryId: null,
    instructorId: null,
  })
  formError.value = ''
  dialogVisible.value = true
}

function openEdit(course) {
  editingId.value = course.id
  Object.assign(form, {
    code: course.code,
    title: course.title,
    description: course.description || '',
    categoryId: course.categoryId,
    instructorId: course.instructorId,
  })
  formError.value = ''
  dialogVisible.value = true
}

function resetForm() {
  editingId.value = null
  formError.value = ''
  formRef.value?.clearValidate()
}

async function saveCourse() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      code: form.code,
      title: form.title,
      description: form.description || null,
      categoryId: form.categoryId,
      instructorId: form.instructorId,
    }
    if (editingId.value) {
      await adminApi.updateCourse(editingId.value, payload)
      ElMessage.success('Course updated.')
    } else {
      await adminApi.createCourse(payload)
      ElMessage.success('Course created.')
    }
    dialogVisible.value = false
    await loadData()
  } catch (requestError) {
    formError.value = getErrorMessage(requestError, 'Could not save the course.')
  } finally {
    saving.value = false
  }
}

async function removeCourse(course) {
  try {
    await ElMessageBox.confirm(
      'This permanently deletes the empty course. This cannot be undone.',
      `Delete ${course.code}?`,
      { confirmButtonText: 'Delete course', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }

  try {
    await adminApi.deleteCourse(course.id)
    ElMessage.success('Course deleted.')
    await loadData()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete the course.'))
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

.filter-select {
  width: 190px;
}

.filter-count {
  margin-left: auto;
  color: var(--ink-500);
  font-size: 0.73rem;
}

.course-cell {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.course-code {
  flex: 0 0 auto;
  padding: 5px 8px;
  border-radius: 7px;
  background: var(--indigo-soft);
  color: var(--indigo-deep);
  font-family: var(--font-mono);
  font-size: 0.66rem;
  font-weight: 700;
}

.course-cell > div {
  min-width: 0;
}

.course-cell strong {
  display: block;
  color: var(--ink-900);
  font-size: 0.86rem;
  line-height: 1.4;
}

.course-cell span:not(.course-code) {
  display: block;
  margin-top: 3px;
  color: var(--ink-500);
  font-size: 0.69rem;
}

.instructor-cell {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--ink-700);
  font-size: 0.77rem;
}

.instructor-cell .el-icon {
  color: var(--teal);
  font-size: 13px;
}

.count-pill {
  display: inline-grid;
  place-items: center;
  min-width: 44px;
  height: 28px;
  padding: 0 8px;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.66rem;
  font-weight: 700;
}

.count-pill--teal {
  background: var(--teal-soft);
  color: var(--teal-deep);
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

.row-actions .el-button {
  margin-left: 0;
}

.row-actions > span {
  display: inline-flex;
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

@media (max-width: 760px) {
  .filter-search,
  .filter-select {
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
