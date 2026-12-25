<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Document pipeline</span>
        <h1>Upload course material</h1>
        <p>
          Add a PDF, DOCX, TXT or MD file to one of your courses. CourseLens extracts the text,
          keeps page context, and turns it into searchable passages for students.
        </p>
      </div>
    </div>

    <div class="upload-grid">
      <section class="upload-card surface-card rise-in">
        <el-alert
          v-if="courses.length === 0 && !loadingCourses"
          class="mb-2"
          type="warning"
          :closable="false"
          show-icon
          title="No courses are assigned to your account yet."
          description="An administrator must assign a course before you can upload materials to it."
        />

        <form @submit.prevent="upload">
          <div class="form-grid">
            <div>
              <label class="field-label" for="upload-course">Course</label>
              <el-select
                id="upload-course"
                v-model="courseId"
                size="large"
                placeholder="Choose a course"
                :loading="loadingCourses"
                class="w-full"
              >
                <el-option
                  v-for="course in courses"
                  :key="course.id"
                  :label="`${course.code} · ${course.title}`"
                  :value="course.id"
                />
              </el-select>
            </div>
            <div>
              <label class="field-label" for="upload-title">Display title <span>(optional)</span></label>
              <el-input
                id="upload-title"
                v-model="title"
                size="large"
                maxlength="200"
                placeholder="e.g. Week 4 — Normalization notes"
              />
            </div>
          </div>

          <label class="field-label">File</label>
          <div
            class="dropzone"
            :class="{ 'dropzone--active': dragging, 'dropzone--selected': selectedFile }"
            role="button"
            tabindex="0"
            @click="pickFile"
            @keydown.enter.prevent="pickFile"
            @keydown.space.prevent="pickFile"
            @dragenter.prevent="dragging = true"
            @dragover.prevent="dragging = true"
            @dragleave.prevent="dragging = false"
            @drop.prevent="handleDrop"
          >
            <input
              ref="fileInput"
              type="file"
              class="file-input"
              accept=".pdf,.docx,.txt,.md,application/pdf,text/plain,text/markdown"
              @change="handleFileInput"
            />
            <template v-if="!selectedFile">
              <span class="drop-icon"><el-icon><UploadFilled /></el-icon></span>
              <strong>Drop a document here, or click to browse</strong>
              <span>PDF · DOCX · TXT · MD &nbsp;|&nbsp; up to 20 MB</span>
            </template>
            <template v-else>
              <span class="file-pill" :class="`file-pill--${fileExtension}`">{{ fileExtension.toUpperCase() }}</span>
              <div class="selected-copy">
                <strong>{{ selectedFile.name }}</strong>
                <span>{{ formatBytes(selectedFile.size) }} · ready to upload</span>
              </div>
              <el-button text type="danger" size="small" @click.stop="clearFile">
                <el-icon><Close /></el-icon>
              </el-button>
            </template>
          </div>

          <el-alert
            v-if="clientError"
            class="upload-error"
            type="error"
            :closable="false"
            show-icon
            :title="clientError"
          />

          <div class="upload-actions">
            <el-button
              type="primary"
              size="large"
              native-type="submit"
              :loading="uploading"
              :disabled="courses.length === 0"
            >
              <el-icon v-if="!uploading"><Upload /></el-icon>
              <span>{{ uploading ? 'Processing document…' : 'Upload and process' }}</span>
            </el-button>
            <span class="upload-note">The file is stored privately. Students see only processed material.</span>
          </div>
        </form>

        <section v-if="result" class="result-panel" :class="`result-panel--${resultTone}`">
          <div class="result-head">
            <span class="result-icon">
              <el-icon><component :is="resultTone === 'success' ? CircleCheck : WarningFilled" /></el-icon>
            </span>
            <div>
              <span class="source-label">Upload result</span>
              <h3>{{ result.title }}</h3>
            </div>
            <StatusChip :label="documentStatusMeta(result.processingStatus).label" :tone="documentStatusMeta(result.processingStatus).tone" />
          </div>
          <p v-if="result.processingStatus === 'PROCESSED'" class="result-message">
            Processing completed. {{ result.chunkCount }} searchable {{ result.chunkCount === 1 ? 'passage was' : 'passages were' }} created
            <template v-if="result.pageCount"> from {{ result.pageCount }} pages</template>.
            Students can now retrieve it in search.
          </p>
          <p v-else-if="result.processingStatus === 'FAILED'" class="result-message">
            {{ result.errorMessage || 'The document was stored, but text could not be extracted. It is not searchable.' }}
          </p>
          <p v-else class="result-message">
            The document was stored with status {{ documentStatusMeta(result.processingStatus).label }}.
          </p>
          <div class="result-actions">
            <el-button size="small" @click="router.push({ name: 'instructor-materials', query: { focus: String(result.id) } })">
              View in materials
              <el-icon><ArrowRight /></el-icon>
            </el-button>
            <el-button size="small" text @click="startAnother">Upload another</el-button>
          </div>
        </section>
      </section>

      <aside class="upload-side">
        <section class="surface-card guide-card rise-in rise-in-delay-1">
          <span class="eyebrow">Behind the scenes</span>
          <h2>From file to findable passage</h2>
          <div class="process-step">
            <span class="process-number">01</span>
            <div>
              <strong>Validate</strong>
              <p>The extension, declared content type and file signature are checked before anything is stored.</p>
            </div>
          </div>
          <div class="process-step">
            <span class="process-number">02</span>
            <div>
              <strong>Extract</strong>
              <p>PDFBox reads PDF pages and Apache POI reads DOCX paragraphs. TXT and MD are read as UTF-8.</p>
            </div>
          </div>
          <div class="process-step">
            <span class="process-number">03</span>
            <div>
              <strong>Chunk</strong>
              <p>Sentences are grouped into passages of at most 1,000 characters. PDF passages keep their page number.</p>
            </div>
          </div>
          <div class="process-step process-step--last">
            <span class="process-number">04</span>
            <div>
              <strong>Index</strong>
              <p>MySQL FULLTEXT search and relevance re-ranking make the passages retrievable with citations.</p>
            </div>
          </div>
        </section>

        <section class="supported-card surface-card rise-in rise-in-delay-2">
          <span class="eyebrow">Supported formats</span>
          <h2>Before you upload</h2>
          <ul>
            <li><strong>PDF</strong> — text-based PDFs; scanned images are not OCR'd.</li>
            <li><strong>DOCX</strong> — real Word packages, not renamed .doc files.</li>
            <li><strong>TXT / MD</strong> — UTF-8 text, without binary content.</li>
          </ul>
          <p>Files must be 20 MB or smaller. A failed extraction is marked <strong>Failed</strong>, never Processed.</p>
        </section>

        <section v-if="recent.length > 0" class="recent-mini surface-card rise-in rise-in-delay-3">
          <div class="section-title-row">
            <span class="eyebrow">Just uploaded</span>
            <el-button text type="primary" size="small" @click="router.push('/instructor/materials')">All materials</el-button>
          </div>
          <button
            v-for="document in recent"
            :key="document.id"
            type="button"
            class="recent-mini-row"
            @click="router.push({ name: 'instructor-materials', query: { focus: String(document.id) } })"
          >
            <span class="mini-file">{{ fileTypeLabel(document.fileExtension) }}</span>
            <span class="mini-copy">
              <strong>{{ truncate(document.title, 48) }}</strong>
              <small>{{ document.courseCode }} · {{ document.chunkCount }} passages</small>
            </span>
            <StatusChip
              :label="documentStatusMeta(document.processingStatus).label"
              :tone="documentStatusMeta(document.processingStatus).tone"
            />
          </button>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  CircleCheck,
  Close,
  Upload,
  UploadFilled,
  WarningFilled,
} from '@element-plus/icons-vue'
import StatusChip from '../../components/StatusChip.vue'
import { instructorApi } from '../../api/instructor'
import { getErrorMessage } from '../../utils/errors'
import { formatBytes, truncate } from '../../utils/format'
import { documentStatusMeta, fileTypeLabel } from '../../utils/labels'

const router = useRouter()
const MAX_BYTES = 20 * 1024 * 1024
const ALLOWED = ['pdf', 'docx', 'txt', 'md']

const fileInput = ref(null)
const courses = ref([])
const loadingCourses = ref(false)
const courseId = ref(null)
const title = ref('')
const selectedFile = ref(null)
const dragging = ref(false)
const uploading = ref(false)
const clientError = ref('')
const result = ref(null)
const recent = ref([])

const fileExtension = computed(() => {
  if (!selectedFile.value) return ''
  const name = selectedFile.value.name || ''
  return name.includes('.') ? name.split('.').pop().toLowerCase() : ''
})

const resultTone = computed(() => {
  if (!result.value) return 'neutral'
  return result.value.processingStatus === 'PROCESSED' ? 'success' : 'warning'
})

onMounted(async () => {
  loadingCourses.value = true
  try {
    courses.value = await instructorApi.getCourses()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not load your courses.'))
  } finally {
    loadingCourses.value = false
  }
  await loadRecent()
})

async function loadRecent() {
  try {
    const documents = await instructorApi.listDocuments()
    recent.value = documents.slice(0, 3)
  } catch {
    // The upload form remains usable if this secondary list cannot be loaded.
  }
}

function pickFile() {
  fileInput.value?.click()
}

function handleFileInput(event) {
  const file = event.target.files?.[0]
  if (file) validateAndSet(file)
  event.target.value = ''
}

function handleDrop(event) {
  dragging.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) validateAndSet(file)
}

function validateAndSet(file) {
  clientError.value = ''
  result.value = null
  const extension = (file.name.split('.').pop() || '').toLowerCase()
  if (!ALLOWED.includes(extension)) {
    clientError.value = 'Choose a PDF, DOCX, TXT or MD document.'
    selectedFile.value = null
    return
  }
  if (file.size === 0) {
    clientError.value = 'The selected file is empty.'
    selectedFile.value = null
    return
  }
  if (file.size > MAX_BYTES) {
    clientError.value = 'The selected file is larger than the 20 MB upload limit.'
    selectedFile.value = null
    return
  }
  selectedFile.value = file
}

function clearFile() {
  selectedFile.value = null
  clientError.value = ''
  if (fileInput.value) fileInput.value.value = ''
}

async function upload() {
  if (uploading.value) return
  clientError.value = ''
  if (!courseId.value) {
    ElMessage.warning('Choose the course this material belongs to.')
    return
  }
  if (!selectedFile.value) {
    ElMessage.warning('Choose a document to upload.')
    return
  }

  const formData = new FormData()
  formData.append('file', selectedFile.value)
  formData.append('courseId', String(courseId.value))
  if (title.value.trim()) formData.append('title', title.value.trim())

  uploading.value = true
  result.value = null
  try {
    const uploaded = await instructorApi.uploadDocument(formData)
    result.value = uploaded
    if (uploaded.processingStatus === 'FAILED') {
      ElMessage.warning('The document was uploaded, but extraction did not succeed.')
    } else {
      ElMessage.success('Document uploaded and processed.')
    }
    selectedFile.value = null
    title.value = ''
    await loadRecent()
  } catch (error) {
    clientError.value = getErrorMessage(error, 'The upload could not be completed.')
    ElMessage.error(clientError.value)
  } finally {
    uploading.value = false
  }
}

function startAnother() {
  result.value = null
  clientError.value = ''
}
</script>

<style scoped>
.upload-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(300px, 0.85fr);
  gap: 24px;
  align-items: start;
}

.upload-card {
  padding: 28px 30px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 16px;
  margin-bottom: 18px;
}

.field-label {
  display: block;
  margin-bottom: 8px;
  color: var(--ink-700);
  font-size: 0.75rem;
  font-weight: 750;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.field-label span {
  color: var(--ink-500);
  font-weight: 500;
  letter-spacing: 0;
  text-transform: none;
}

.dropzone {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  min-height: 190px;
  padding: 26px;
  border: 1.5px dashed var(--line-strong);
  border-radius: 18px;
  background: var(--surface-2);
  color: var(--ink-600);
  text-align: center;
  cursor: pointer;
  transition: border-color 0.18s ease, background 0.18s ease, transform 0.18s ease;
}

.dropzone:hover,
.dropzone:focus-visible,
.dropzone--active {
  border-color: var(--teal);
  background: var(--teal-soft);
}

.dropzone--active {
  transform: scale(1.006);
}

.dropzone--selected {
  flex-direction: row;
  justify-content: flex-start;
  min-height: 108px;
  text-align: left;
  border-style: solid;
  border-color: rgba(20, 125, 122, 0.32);
}

.file-input {
  display: none;
}

.drop-icon {
  display: grid;
  place-items: center;
  width: 49px;
  height: 49px;
  margin-bottom: 4px;
  border-radius: 15px;
  background: var(--surface);
  border: 1px solid var(--line);
  color: var(--teal);
  font-size: 23px;
}

.dropzone strong {
  color: var(--ink-800);
  font-size: 0.9rem;
}

.dropzone > span:last-child {
  color: var(--ink-500);
  font-size: 0.72rem;
}

.selected-copy {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  text-align: left;
}

.selected-copy strong {
  overflow-wrap: anywhere;
}

.selected-copy span {
  color: var(--ink-500);
  font-size: 0.72rem;
}

.upload-error {
  margin-top: 16px;
}

.upload-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: 22px;
}

.upload-note {
  color: var(--ink-500);
  font-size: 0.71rem;
  line-height: 1.5;
}

.result-panel {
  margin-top: 26px;
  padding: 20px;
  border-radius: 17px;
  border: 1px solid var(--line);
  background: var(--surface-2);
}

.result-panel--success {
  border-color: rgba(20, 125, 122, 0.25);
  background: var(--teal-soft);
}

.result-panel--warning {
  border-color: rgba(200, 141, 50, 0.3);
  background: var(--amber-soft);
}

.result-head {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-wrap: wrap;
}

.result-head > div {
  flex: 1;
  min-width: 140px;
}

.result-icon {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 253, 248, 0.65);
  color: var(--teal);
  font-size: 19px;
}

.result-panel--warning .result-icon {
  color: var(--amber-deep);
}

.result-head h3 {
  margin: 3px 0 0;
  color: var(--ink-900);
  font-size: 1.08rem;
  line-height: 1.35;
  overflow-wrap: anywhere;
}

.result-message {
  margin: 14px 0 0;
  color: var(--ink-700);
  font-size: 0.82rem;
  line-height: 1.6;
}

.result-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.upload-side {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.guide-card,
.supported-card,
.recent-mini {
  padding: 24px;
}

.guide-card h2,
.supported-card h2 {
  margin: 9px 0 18px;
  font-size: 1.5rem;
}

.process-step {
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.process-step--last {
  padding-bottom: 0;
  margin-bottom: 0;
  border-bottom: 0;
}

.process-number {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 29px;
  height: 29px;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.62rem;
  font-weight: 700;
}

.process-step strong {
  display: block;
  color: var(--ink-900);
  font-size: 0.81rem;
}

.process-step p {
  margin: 4px 0 0;
  color: var(--ink-600);
  font-size: 0.75rem;
  line-height: 1.6;
}

.supported-card ul {
  margin: 0 0 14px;
  padding-left: 18px;
  color: var(--ink-600);
  font-size: 0.78rem;
  line-height: 1.75;
}

.supported-card li strong {
  color: var(--ink-800);
}

.supported-card > p {
  margin: 0;
  padding-top: 13px;
  border-top: 1px solid var(--line);
  color: var(--ink-500);
  font-size: 0.73rem;
  line-height: 1.6;
}

.recent-mini .section-title-row {
  margin-bottom: 10px;
}

.recent-mini-row {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 10px 0;
  border: 0;
  border-top: 1px solid var(--line);
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.recent-mini-row:hover .mini-copy strong {
  color: var(--indigo);
}

.mini-file {
  display: grid;
  place-items: center;
  width: 40px;
  height: 32px;
  border-radius: 8px;
  background: var(--ink-900);
  color: #f6e8c9;
  font-family: var(--font-mono);
  font-size: 0.58rem;
  font-weight: 700;
}

.mini-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.mini-copy strong {
  color: var(--ink-800);
  font-size: 0.74rem;
  line-height: 1.35;
  transition: color 0.15s ease;
}

.mini-copy small {
  color: var(--ink-500);
  font-size: 0.65rem;
}

@media (max-width: 1000px) {
  .upload-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .upload-card {
    padding: 22px 18px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .dropzone {
    padding: 20px 16px;
  }

  .upload-actions .el-button {
    width: 100%;
  }

  .dropzone--selected {
    flex-wrap: wrap;
  }
}
</style>
