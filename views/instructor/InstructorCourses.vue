<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Teaching workspace</span>
        <h1>My courses</h1>
        <p>These are the courses assigned to you. You can refine course details and work with the materials and FAQs inside each one.</p>
      </div>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadCourses">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="course-grid">
      <article v-for="course in courses" :key="course.id" class="course-card surface-card rise-in">
        <div class="course-top">
          <span class="course-code">{{ course.code }}</span>
          <span class="category-label">{{ course.categoryName }}</span>
        </div>
        <h2>{{ course.title }}</h2>
        <p class="course-description">{{ course.description || 'No description has been added yet.' }}</p>

        <div class="course-stats">
          <span><el-icon><Files /></el-icon>{{ course.activeDocumentCount }} active materials</span>
          <span><el-icon><ChatLineSquare /></el-icon>{{ course.activeFaqCount }} active FAQs</span>
        </div>

        <div class="course-actions">
          <el-button type="primary" @click="openMaterials(course)">
            <el-icon><UploadFilled /></el-icon>
            <span>Materials</span>
          </el-button>
          <el-button @click="openEdit(course)">
            <el-icon><EditPen /></el-icon>
            <span>Edit details</span>
          </el-button>
        </div>
      </article>
    </div>

    <div v-if="!loading && !error && courses.length === 0" class="empty-panel">
      <div class="empty-icon"><el-icon><Collection /></el-icon></div>
      <h3>No courses are assigned to you</h3>
      <p>An administrator assigns instructors to courses. Once a course is assigned, it will appear here for you to upload materials and FAQs.</p>
    </div>

    <el-dialog v-model="dialogVisible" title="Edit course details" width="560px" @closed="resetForm">
      <el-alert
        v-if="editError"
        class="mb-2"
        type="error"
        :closable="false"
        show-icon
        :title="editError"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="Course code">
          <el-input :model-value="editingCourse?.code" disabled />
          <p class="field-help">The course code, category and instructor are managed by an administrator.</p>
        </el-form-item>
        <el-form-item label="Course title" prop="title">
          <el-input v-model="form.title" maxlength="160" show-word-limit />
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="5" maxlength="5000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="saveChanges">Save changes</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ChatLineSquare,
  Collection,
  EditPen,
  Files,
  UploadFilled,
} from '@element-plus/icons-vue'
import { instructorApi } from '../../api/instructor'
import { getErrorMessage } from '../../utils/errors'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const courses = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const editError = ref('')
const editingCourse = ref(null)
const formRef = ref(null)

const form = reactive({
  title: '',
  description: '',
})

const rules = {
  title: [
    { required: true, message: 'Enter a course title.', trigger: 'blur' },
    { max: 160, message: 'Use at most 160 characters.', trigger: 'blur' },
  ],
}

onMounted(loadCourses)

async function loadCourses() {
  loading.value = true
  error.value = ''
  try {
    courses.value = await instructorApi.getCourses()
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load your courses.')
  } finally {
    loading.value = false
  }
}

function openMaterials(course) {
  router.push({ name: 'instructor-materials', query: { courseId: String(course.id) } })
}

function openEdit(course) {
  editingCourse.value = course
  form.title = course.title
  form.description = course.description || ''
  editError.value = ''
  dialogVisible.value = true
}

function resetForm() {
  editingCourse.value = null
  editError.value = ''
  form.title = ''
  form.description = ''
  formRef.value?.clearValidate()
}

async function saveChanges() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  editError.value = ''
  try {
    const updated = await instructorApi.updateCourse(editingCourse.value.id, {
      title: form.title,
      description: form.description || null,
    })
    const index = courses.value.findIndex((course) => course.id === updated.id)
    if (index >= 0) courses.value[index] = updated
    ElMessage.success('Course details updated.')
    dialogVisible.value = false
  } catch (requestError) {
    editError.value = getErrorMessage(requestError, 'Could not update the course.')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  min-height: 160px;
}

.course-card {
  display: flex;
  flex-direction: column;
  padding: 26px;
}

.course-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.course-code {
  padding: 5px 9px;
  border-radius: 8px;
  background: var(--indigo-soft);
  color: var(--indigo-deep);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
}

.category-label {
  color: var(--ink-500);
  font-size: 0.67rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.course-card h2 {
  margin: 0 0 10px;
  font-size: 1.65rem;
  color: var(--ink-950);
}

.course-description {
  flex: 1;
  margin-bottom: 20px;
  color: var(--ink-600);
  font-size: 0.86rem;
  line-height: 1.65;
}

.course-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  padding: 14px 0;
  border-top: 1px solid var(--line);
  color: var(--ink-600);
  font-size: 0.73rem;
}

.course-stats span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.course-stats .el-icon {
  color: var(--teal);
  font-size: 13px;
}

.course-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
}

.field-help {
  margin: 7px 0 0;
  color: var(--ink-500);
  font-size: 0.72rem;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 900px) {
  .course-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 540px) {
  .course-card {
    padding: 20px;
  }

  .course-actions .el-button {
    width: 100%;
  }
}
</style>
