<template>
  <div class="faq-manager">
    <div class="faq-toolbar">
      <div class="faq-filters">
        <el-select
          v-model="filters.courseId"
          placeholder="All courses"
          clearable
          class="course-filter"
          @change="loadFaqs"
        >
          <el-option v-for="course in courses" :key="course.id" :label="`${course.code} · ${course.title}`" :value="course.id" />
        </el-select>
        <el-radio-group v-model="filters.status" size="small" @change="applyStatusFilter">
          <el-radio-button value="all">All</el-radio-button>
          <el-radio-button value="active">Active</el-radio-button>
          <el-radio-button value="inactive">Inactive</el-radio-button>
        </el-radio-group>
      </div>
      <el-button type="primary" :disabled="courses.length === 0" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>New FAQ</span>
      </el-button>
    </div>

    <el-alert
      v-if="courses.length === 0 && !loadingCourses"
      class="mb-2"
      type="warning"
      :closable="false"
      show-icon
      title="No courses are available for your account yet."
      description="FAQs must belong to a course. Ask an administrator to assign a course first."
    />

    <div v-loading="loading" class="table-shell">
      <el-table :data="visibleFaqs" style="width: 100%" empty-text=" ">
        <el-table-column label="Question & answer" min-width="330">
          <template #default="{ row }">
            <div class="faq-question">
              <strong>{{ row.question }}</strong>
              <p>{{ truncate(row.answer, 130) }}</p>
              <div class="faq-meta-mobile">{{ row.courseCode }} · Updated {{ formatDate(row.updatedAt) }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Course" min-width="170">
          <template #default="{ row }">
            <div class="faq-course">
              <span class="course-code">{{ row.courseCode }}</span>
              <span>{{ row.courseTitle }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Keywords" min-width="170">
          <template #default="{ row }">
            <span v-if="row.keywords" class="keywords">{{ truncate(row.keywords, 48) }}</span>
            <span v-else class="ink-soft">—</span>
          </template>
        </el-table-column>
        <el-table-column label="Status" width="115">
          <template #default="{ row }">
            <StatusChip :label="row.active ? 'Active' : 'Inactive'" :tone="row.active ? 'teal' : 'muted'" />
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="190" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text size="small" @click="openEdit(row)">
                <el-icon><EditPen /></el-icon>
                Edit
              </el-button>
              <el-button
                v-if="row.active"
                text
                size="small"
                type="warning"
                @click="deactivate(row)"
              >
                Deactivate
              </el-button>
              <el-button v-else text size="small" type="success" @click="reactivate(row)">
                Activate
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div v-if="!loading && visibleFaqs.length === 0" class="empty-panel faq-empty">
      <div class="empty-icon"><el-icon><ChatLineSquare /></el-icon></div>
      <h3>No FAQs in this view</h3>
      <p>
        Curated questions and answers are shown ahead of extracted passages when a student asks
        something that closely matches them.
      </p>
      <el-button v-if="courses.length > 0" type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>Create the first FAQ</span>
      </el-button>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? 'Edit FAQ' : 'New FAQ'"
      width="680px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="Course" prop="courseId">
          <el-select v-model="form.courseId" placeholder="Choose the course this FAQ belongs to" class="w-full">
            <el-option v-for="course in courses" :key="course.id" :label="`${course.code} · ${course.title}`" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Question" prop="question">
          <el-input v-model="form.question" maxlength="500" show-word-limit placeholder="What is database normalization?" />
        </el-form-item>
        <el-form-item label="Standard answer" prop="answer">
          <el-input
            v-model="form.answer"
            type="textarea"
            :rows="6"
            maxlength="10000"
            show-word-limit
            placeholder="Write the concise, authoritative answer students should see first."
          />
        </el-form-item>
        <el-form-item label="Matching keywords" prop="keywords">
          <el-input
            v-model="form.keywords"
            maxlength="500"
            placeholder="normalization normal form 1nf 2nf 3nf"
          />
          <p class="field-help">
            Optional but recommended. A one-word question is matched to an FAQ only through these
            keywords, so include the forms students are likely to type.
          </p>
        </el-form-item>
        <el-form-item label="Availability">
          <el-switch v-model="form.active" active-text="Active for student searches" inactive-text="Inactive" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="saving" @click="save">
            {{ editingId ? 'Save FAQ' : 'Create FAQ' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatLineSquare, EditPen, Plus } from '@element-plus/icons-vue'
import { catalogApi } from '../api/catalog'
import { faqApi } from '../api/faq'
import { instructorApi } from '../api/instructor'
import { getErrorMessage } from '../utils/errors'
import { formatDate, truncate } from '../utils/format'
import StatusChip from './StatusChip.vue'

const props = defineProps({
  mode: {
    type: String,
    required: true,
    validator: (value) => ['instructor', 'admin'].includes(value),
  },
})

const courses = ref([])
const faqs = ref([])
const loading = ref(false)
const loadingCourses = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const filters = reactive({
  courseId: null,
  status: 'all',
})

const form = reactive({
  courseId: null,
  question: '',
  answer: '',
  keywords: '',
  active: true,
})

const rules = {
  courseId: [{ required: true, message: 'Choose a course.', trigger: 'change' }],
  question: [
    { required: true, message: 'Enter the FAQ question.', trigger: 'blur' },
    { min: 5, max: 500, message: 'Use 5–500 characters.', trigger: 'blur' },
  ],
  answer: [
    { required: true, message: 'Enter the standard answer.', trigger: 'blur' },
    { min: 5, max: 10000, message: 'Use 5–10,000 characters.', trigger: 'blur' },
  ],
}

const visibleFaqs = computed(() => {
  if (filters.status === 'all') return faqs.value
  return faqs.value.filter((faq) => (filters.status === 'active' ? faq.active : !faq.active))
})

onMounted(() => {
  loadCourses()
  loadFaqs()
})

async function loadCourses() {
  loadingCourses.value = true
  try {
    const data = props.mode === 'admin' ? await catalogApi.getCourses() : await instructorApi.getCourses()
    courses.value = data
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not load courses.'))
  } finally {
    loadingCourses.value = false
  }
}

async function loadFaqs() {
  loading.value = true
  try {
    const params = filters.courseId ? { courseId: filters.courseId } : {}
    faqs.value = props.mode === 'admin'
      ? await faqApi.getAdminFaqs(params)
      : await faqApi.getInstructorFaqs(params)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not load FAQs.'))
  } finally {
    loading.value = false
  }
}

function applyStatusFilter() {
  // Client-side filtering keeps the three-state view instant after a server reload.
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    courseId: filters.courseId || (courses.value.length === 1 ? courses.value[0].id : null),
    question: '',
    answer: '',
    keywords: '',
    active: true,
  })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    courseId: row.courseId,
    question: row.question,
    answer: row.answer,
    keywords: row.keywords || '',
    active: row.active,
  })
  dialogVisible.value = true
}

function resetForm() {
  editingId.value = null
  formRef.value?.resetFields()
  Object.assign(form, {
    courseId: null,
    question: '',
    answer: '',
    keywords: '',
    active: true,
  })
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      courseId: form.courseId,
      question: form.question,
      answer: form.answer,
      keywords: form.keywords || null,
      active: form.active,
    }
    if (editingId.value) {
      await faqApi.update(editingId.value, payload)
      ElMessage.success('FAQ updated.')
    } else {
      await faqApi.create(payload)
      ElMessage.success('FAQ created.')
    }
    dialogVisible.value = false
    await loadFaqs()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not save the FAQ.'))
  } finally {
    saving.value = false
  }
}

async function deactivate(row) {
  try {
    await ElMessageBox.confirm(
      'This FAQ will stop appearing in student searches. You can reactivate it later.',
      'Deactivate FAQ?',
      { confirmButtonText: 'Deactivate', cancelButtonText: 'Keep active', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await faqApi.setActive(row.id, false)
    ElMessage.success('FAQ deactivated.')
    await loadFaqs()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not deactivate the FAQ.'))
  }
}

async function reactivate(row) {
  try {
    await faqApi.setActive(row.id, true)
    ElMessage.success('FAQ is active again.')
    await loadFaqs()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not reactivate the FAQ.'))
  }
}
</script>

<style scoped>
.faq-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.faq-filters {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.course-filter {
  width: 280px;
}

.faq-question strong {
  display: block;
  color: var(--ink-900);
  line-height: 1.45;
  font-size: 0.9rem;
}

.faq-question p {
  margin: 5px 0 0;
  color: var(--ink-600);
  font-size: 0.8rem;
  line-height: 1.5;
}

.faq-meta-mobile {
  margin-top: 7px;
  color: var(--ink-500);
  font-size: 0.7rem;
}

.faq-course {
  display: flex;
  flex-direction: column;
  gap: 4px;
  color: var(--ink-700);
  font-size: 0.78rem;
  line-height: 1.4;
}

.course-code {
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
  color: var(--teal);
}

.keywords {
  color: var(--ink-600);
  font-family: var(--font-mono);
  font-size: 0.72rem;
  line-height: 1.5;
}

.row-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 3px;
}

.row-actions .el-button {
  margin-left: 0;
}

.faq-empty {
  margin-top: 18px;
}

.field-help {
  margin: 7px 0 0;
  color: var(--ink-500);
  font-size: 0.73rem;
  line-height: 1.55;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 700px) {
  .course-filter {
    width: 100%;
  }

  .faq-filters {
    width: 100%;
  }

  .faq-toolbar > .el-button {
    width: 100%;
  }
}
</style>
