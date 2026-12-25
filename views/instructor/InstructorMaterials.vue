<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Document pipeline</span>
        <h1>My materials</h1>
        <p>Search, inspect and maintain the documents in your assigned courses. Processing status and errors are always shown as they really are.</p>
      </div>
      <el-button type="primary" size="large" @click="router.push('/instructor/upload')">
        <el-icon><UploadFilled /></el-icon>
        <span>Upload material</span>
      </el-button>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadDocuments">Try again</el-button>
      </template>
    </el-alert>

    <section class="filter-panel surface-card">
      <el-input
        v-model="filters.query"
        placeholder="Search title or file name"
        :prefix-icon="Search"
        clearable
        class="filter-query"
        @keyup.enter="loadDocuments"
        @clear="loadDocuments"
      />
      <el-select v-model="filters.courseId" placeholder="All my courses" clearable class="filter-select" @change="loadDocuments">
        <el-option v-for="course in courses" :key="course.id" :label="`${course.code} · ${course.title}`" :value="course.id" />
      </el-select>
      <el-select v-model="filters.status" placeholder="Any status" clearable class="filter-select" @change="loadDocuments">
        <el-option label="Uploaded" value="UPLOADED" />
        <el-option label="Processing" value="PROCESSING" />
        <el-option label="Processed" value="PROCESSED" />
        <el-option label="Failed" value="FAILED" />
      </el-select>
      <el-button type="primary" plain @click="loadDocuments">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
    </section>

    <div v-loading="loading" class="materials-wrap">
      <div v-if="documents.length > 0" class="table-shell">
        <el-table :data="documents" style="width: 100%">
          <el-table-column label="Document" min-width="310">
            <template #default="{ row }">
              <div class="document-cell">
                <span class="file-pill" :class="`file-pill--${row.fileExtension}`">{{ fileTypeLabel(row.fileExtension) }}</span>
                <div>
                  <strong>{{ row.title }}</strong>
                  <span>{{ row.originalFileName }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="Course" width="175">
            <template #default="{ row }">
              <div class="course-cell">
                <span class="course-code">{{ row.courseCode }}</span>
                <small>{{ row.courseTitle }}</small>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="Status" width="140">
            <template #default="{ row }">
              <el-tooltip v-if="row.errorMessage" :content="row.errorMessage" placement="top" :show-after="250">
                <div class="status-with-error">
                  <StatusChip :label="documentStatusMeta(row.processingStatus).label" :tone="documentStatusMeta(row.processingStatus).tone" />
                  <el-icon><Warning /></el-icon>
                </div>
              </el-tooltip>
              <StatusChip v-else :label="documentStatusMeta(row.processingStatus).label" :tone="documentStatusMeta(row.processingStatus).tone" />
            </template>
          </el-table-column>
          <el-table-column label="Content" width="145">
            <template #default="{ row }">
              <div class="content-cell">
                <strong>{{ row.chunkCount }} passages</strong>
                <span>{{ row.pageCount ? `${row.pageCount} pages` : 'No page count' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="Active" width="90" align="center">
            <template #default="{ row }">
              <el-switch v-model="row.active" aria-label="Document active" @change="toggleActive(row)" />
            </template>
          </el-table-column>
          <el-table-column label="Actions" width="215" fixed="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-button text size="small" type="primary" @click="openDetails(row)">
                  <el-icon><View /></el-icon>
                  View
                </el-button>
                <el-button text size="small" :loading="downloadingId === row.id" @click="download(row)">
                  <el-icon><Download /></el-icon>
                </el-button>
                <el-dropdown trigger="click" @command="(command) => handleCommand(command, row)">
                  <el-button text size="small">
                    More <el-icon class="el-icon--right"><ArrowDown /></el-icon>
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="edit">
                        <el-icon><EditPen /></el-icon>
                        Edit title
                      </el-dropdown-item>
                      <el-dropdown-item command="reprocess">
                        <el-icon><Refresh /></el-icon>
                        Reprocess
                      </el-dropdown-item>
                      <el-dropdown-item command="delete" divided class="danger-item">
                        <el-icon><Delete /></el-icon>
                        Delete
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-if="!loading && documents.length === 0 && !error" class="empty-panel">
        <div class="empty-icon"><el-icon><Document /></el-icon></div>
        <h3>{{ hasActiveFilters ? 'No documents match those filters' : 'No materials uploaded yet' }}</h3>
        <p v-if="hasActiveFilters">Try clearing a filter or searching for a different title.</p>
        <p v-else>Upload a PDF, DOCX, TXT or MD file to make it searchable for students.</p>
        <el-button v-if="!hasActiveFilters" type="primary" @click="router.push('/instructor/upload')">
          Upload a document
        </el-button>
        <el-button v-else @click="resetFilters">Clear filters</el-button>
      </div>
    </div>

    <el-drawer v-model="detailVisible" title="Document details" size="480px" destroy-on-close>
      <template v-if="selectedDocument">
        <div class="drawer-title-block">
          <span class="file-pill" :class="`file-pill--${selectedDocument.fileExtension}`">{{ fileTypeLabel(selectedDocument.fileExtension) }}</span>
          <div>
            <h3>{{ selectedDocument.title }}</h3>
            <p>{{ selectedDocument.originalFileName }}</p>
          </div>
        </div>

        <el-alert
          v-if="selectedDocument.processingStatus === 'FAILED'"
          class="drawer-alert"
          type="error"
          :closable="false"
          show-icon
          title="Extraction failed"
          :description="selectedDocument.errorMessage || 'The document could not be read.'"
        />

        <el-descriptions :column="1" border class="drawer-descriptions">
          <el-descriptions-item label="Course">
            {{ selectedDocument.courseCode }} · {{ selectedDocument.courseTitle }}
          </el-descriptions-item>
          <el-descriptions-item label="Processing status">
            <StatusChip :label="documentStatusMeta(selectedDocument.processingStatus).label" :tone="documentStatusMeta(selectedDocument.processingStatus).tone" />
          </el-descriptions-item>
          <el-descriptions-item label="Available to students">
            {{ selectedDocument.active && selectedDocument.processingStatus === 'PROCESSED' ? 'Yes' : 'No' }}
          </el-descriptions-item>
          <el-descriptions-item label="Searchable passages">{{ selectedDocument.chunkCount }}</el-descriptions-item>
          <el-descriptions-item label="Pages">{{ selectedDocument.pageCount || 'Not available for this format' }}</el-descriptions-item>
          <el-descriptions-item label="File size">{{ formatBytes(selectedDocument.fileSize) }}</el-descriptions-item>
          <el-descriptions-item label="Content type">{{ selectedDocument.contentType }}</el-descriptions-item>
          <el-descriptions-item label="Uploaded by">{{ selectedDocument.uploadedByName }}</el-descriptions-item>
          <el-descriptions-item label="Uploaded at">{{ formatDateTime(selectedDocument.uploadedAt) }}</el-descriptions-item>
          <el-descriptions-item label="Processed at">{{ selectedDocument.processedAt ? formatDateTime(selectedDocument.processedAt) : '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="drawer-actions">
          <el-button type="primary" @click="download(selectedDocument)">
            <el-icon><Download /></el-icon>
            Download original
          </el-button>
          <el-button @click="editFromDrawer">Edit title</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="editVisible" title="Edit document title" width="520px" @closed="editError = ''">
      <el-alert v-if="editError" class="mb-2" type="error" :closable="false" show-icon :title="editError" />
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-position="top">
        <el-form-item label="Title" prop="title">
          <el-input v-model="editForm.title" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="editVisible = false">Cancel</el-button>
          <el-button type="primary" :loading="savingEdit" @click="saveTitle">Save title</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  Delete,
  Document,
  Download,
  EditPen,
  Refresh,
  Search,
  UploadFilled,
  View,
  Warning,
} from '@element-plus/icons-vue'
import StatusChip from '../../components/StatusChip.vue'
import { documentsApi } from '../../api/documents'
import { instructorApi } from '../../api/instructor'
import { getErrorMessage } from '../../utils/errors'
import { formatBytes, formatDateTime } from '../../utils/format'
import { documentStatusMeta, fileTypeLabel } from '../../utils/labels'

const route = useRoute()
const router = useRouter()

const courses = ref([])
const documents = ref([])
const loading = ref(false)
const error = ref('')
const downloadingId = ref(null)
const detailVisible = ref(false)
const selectedDocument = ref(null)
const editVisible = ref(false)
const editingId = ref(null)
const savingEdit = ref(false)
const editError = ref('')
const editFormRef = ref(null)
const initialized = ref(false)

const filters = reactive({
  query: '',
  courseId: null,
  status: '',
})

const editForm = reactive({ title: '' })
const editRules = {
  title: [
    { required: true, message: 'Enter a document title.', trigger: 'blur' },
    { min: 1, max: 200, message: 'Use 1–200 characters.', trigger: 'blur' },
  ],
}

const hasActiveFilters = computed(() => Boolean(filters.query || filters.courseId || filters.status))

onMounted(async () => {
  await loadCourses()
  applyRouteFilters()
  await loadDocuments()
  await openFocusedDocument()
  initialized.value = true
})

watch(
  () => route.query,
  async () => {
    if (!initialized.value) return
    applyRouteFilters()
    await loadDocuments()
    await openFocusedDocument()
  },
)

async function loadCourses() {
  try {
    courses.value = await instructorApi.getCourses()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not load your courses.'))
  }
}

function applyRouteFilters() {
  filters.courseId = Number.isFinite(Number(route.query.courseId)) && route.query.courseId ? Number(route.query.courseId) : null
  filters.status = typeof route.query.status === 'string' ? route.query.status : ''
}

async function loadDocuments() {
  loading.value = true
  error.value = ''
  try {
    const params = {}
    if (filters.courseId) params.courseId = filters.courseId
    if (filters.status) params.status = filters.status
    if (filters.query.trim()) params.query = filters.query.trim()
    documents.value = await instructorApi.listDocuments(params)
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load your materials.')
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.query = ''
  filters.courseId = null
  filters.status = ''
  router.replace({ name: 'instructor-materials' })
}

async function openFocusedDocument() {
  const focusId = Number(route.query.focus)
  if (!Number.isFinite(focusId) || focusId <= 0) return
  const fromList = documents.value.find((document) => document.id === focusId)
  if (fromList) {
    openDetails(fromList)
    return
  }
  try {
    const document = await instructorApi.getDocument(focusId)
    openDetails(document)
  } catch {
    // The focused record may have been deleted; the list remains usable.
  }
}

function openDetails(document) {
  selectedDocument.value = document
  detailVisible.value = true
}

async function download(document) {
  if (downloadingId.value) return
  downloadingId.value = document.id
  try {
    await documentsApi.download(document.id, document.originalFileName)
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not download the document.'))
  } finally {
    downloadingId.value = null
  }
}

async function toggleActive(row) {
  const desired = row.active
  try {
    const updated = await instructorApi.updateDocument(row.id, { active: desired })
    Object.assign(row, updated)
    if (selectedDocument.value?.id === row.id) selectedDocument.value = updated
    ElMessage.success(desired ? 'Document is active for students.' : 'Document is hidden from students.')
  } catch (requestError) {
    row.active = !desired
    ElMessage.error(getErrorMessage(requestError, 'Could not update the document status.'))
  }
}

function handleCommand(command, row) {
  if (command === 'edit') openEdit(row)
  if (command === 'reprocess') reprocess(row)
  if (command === 'delete') removeDocument(row)
}

function openEdit(row) {
  editingId.value = row.id
  editForm.title = row.title
  editError.value = ''
  editVisible.value = true
}

function editFromDrawer() {
  if (selectedDocument.value) {
    detailVisible.value = false
    openEdit(selectedDocument.value)
  }
}

async function saveTitle() {
  const valid = await editFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingEdit.value = true
  editError.value = ''
  try {
    const updated = await instructorApi.updateDocument(editingId.value, { title: editForm.title })
    const row = documents.value.find((document) => document.id === updated.id)
    if (row) Object.assign(row, updated)
    if (selectedDocument.value?.id === updated.id) selectedDocument.value = updated
    ElMessage.success('Document title updated.')
    editVisible.value = false
  } catch (requestError) {
    editError.value = getErrorMessage(requestError, 'Could not save the title.')
  } finally {
    savingEdit.value = false
  }
}

async function reprocess(row) {
  try {
    await ElMessageBox.confirm(
      'CourseLens will extract the stored file again and replace its searchable passages. The original file is kept.',
      'Reprocess this document?',
      { confirmButtonText: 'Reprocess', cancelButtonText: 'Cancel', type: 'info' },
    )
  } catch {
    return
  }

  try {
    const updated = await instructorApi.reprocessDocument(row.id)
    const index = documents.value.findIndex((document) => document.id === updated.id)
    if (index >= 0) documents.value[index] = updated
    if (selectedDocument.value?.id === updated.id) selectedDocument.value = updated
    if (updated.processingStatus === 'FAILED') {
      ElMessage.warning('Reprocessing finished with a failure. Open the details to read the message.')
    } else {
      ElMessage.success('Document reprocessed.')
    }
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not reprocess the document.'))
  }
}

async function removeDocument(row) {
  try {
    await ElMessageBox.confirm(
      'This deletes the document, its searchable passages and the stored file. Queries that cited it keep their snapshots but their source link will disappear. This cannot be undone.',
      'Delete this document?',
      { confirmButtonText: 'Delete document', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }

  try {
    await instructorApi.deleteDocument(row.id)
    documents.value = documents.value.filter((document) => document.id !== row.id)
    if (selectedDocument.value?.id === row.id) {
      selectedDocument.value = null
      detailVisible.value = false
    }
    ElMessage.success('Document deleted.')
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete the document.'))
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

.filter-query {
  flex: 1;
  min-width: 230px;
}

.filter-select {
  width: 190px;
}

.materials-wrap {
  min-height: 160px;
}

.document-cell {
  display: flex;
  align-items: flex-start;
  gap: 11px;
}

.document-cell .file-pill {
  width: 44px;
  height: 44px;
  min-width: 44px;
  font-size: 0.58rem;
}

.document-cell > div {
  min-width: 0;
}

.document-cell strong {
  display: block;
  color: var(--ink-900);
  font-size: 0.86rem;
  line-height: 1.4;
  overflow-wrap: anywhere;
}

.document-cell span:not(.file-pill) {
  display: block;
  margin-top: 4px;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.65rem;
  line-height: 1.4;
  overflow-wrap: anywhere;
}

.course-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.course-code {
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
}

.course-cell small {
  color: var(--ink-600);
  font-size: 0.72rem;
  line-height: 1.4;
}

.status-with-error {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.status-with-error .el-icon {
  color: var(--red);
  font-size: 13px;
}

.content-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.content-cell strong {
  color: var(--ink-800);
  font-size: 0.78rem;
}

.content-cell span {
  color: var(--ink-500);
  font-size: 0.68rem;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 1px;
}

.row-actions .el-button {
  margin-left: 0;
}

.danger-item {
  color: var(--red);
}

.drawer-title-block {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 18px;
}

.drawer-title-block h3 {
  margin: 0 0 4px;
  color: var(--ink-950);
  font-size: 1.3rem;
  line-height: 1.3;
  overflow-wrap: anywhere;
}

.drawer-title-block p {
  margin: 0;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.68rem;
  overflow-wrap: anywhere;
}

.drawer-alert {
  margin-bottom: 16px;
}

.drawer-descriptions {
  margin-bottom: 20px;
}

.drawer-descriptions :deep(.el-descriptions__cell) {
  padding: 10px 12px;
}

.drawer-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 900px) {
  .filter-select {
    width: calc(50% - 5px);
  }
}

@media (max-width: 600px) {
  .filter-query,
  .filter-select {
    width: 100%;
  }

  .dropzone {
    padding: 20px 16px;
  }
}
</style>
