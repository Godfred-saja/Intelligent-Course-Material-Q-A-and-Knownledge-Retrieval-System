<template>
  <div class="page-shell course-detail">
    <RouterLink to="/student/courses" class="back-link">
      <el-icon><ArrowLeft /></el-icon>
      Back to courses
    </RouterLink>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadCourse">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="course-detail-content">
      <section v-if="course" class="course-hero rise-in">
        <div class="hero-top">
          <span class="category-pill">{{ course.categoryName }}</span>
          <span class="course-code">{{ course.code }}</span>
        </div>
        <h1>{{ course.title }}</h1>
        <p>{{ course.description || 'No description has been added for this course yet.' }}</p>
        <div class="hero-meta">
          <span><el-icon><UserFilled /></el-icon>{{ course.instructorName }}</span>
          <span><el-icon><Files /></el-icon>{{ course.activeDocumentCount }} materials</span>
          <span><el-icon><ChatLineSquare /></el-icon>{{ course.activeFaqCount }} FAQs</span>
        </div>
        <div class="hero-actions">
          <el-button type="primary" size="large" @click="askThisCourse">
            <el-icon><ChatDotRound /></el-icon>
            <span>Ask about this course</span>
          </el-button>
          <span class="hero-hint">Searches only this course's materials.</span>
        </div>
      </section>

      <div v-if="course" class="detail-grid">
        <section class="surface-card materials-card rise-in rise-in-delay-1">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Course library</span>
              <h2>Materials</h2>
            </div>
            <span class="hint">{{ materials.length }} {{ materials.length === 1 ? 'document' : 'documents' }}</span>
          </div>

          <div v-if="materials.length === 0" class="empty-panel compact-empty">
            <div class="empty-icon"><el-icon><Files /></el-icon></div>
            <h3>No materials yet</h3>
            <p>Your instructor has not uploaded a searchable document for this course. Check back later or browse another course.</p>
          </div>

          <div v-else class="material-list">
            <article v-for="material in materials" :key="material.id" class="material-row">
              <span class="file-pill" :class="`file-pill--${material.fileExtension}`">
                {{ fileTypeLabel(material.fileExtension) }}
              </span>
              <div class="material-copy">
                <h3>{{ material.title }}</h3>
                <p class="material-file">{{ material.originalFileName }}</p>
                <div class="material-meta">
                  <span v-if="material.pageCount">{{ material.pageCount }} pages</span>
                  <span>{{ material.chunkCount }} searchable passages</span>
                  <span>Uploaded {{ formatDate(material.uploadedAt) }}</span>
                </div>
              </div>
              <el-button
                class="material-download"
                :loading="downloadingId === material.id"
                plain
                @click="download(material)"
              >
                <el-icon><Download /></el-icon>
                <span>Download</span>
              </el-button>
            </article>
          </div>
        </section>

        <aside class="surface-card faq-card rise-in rise-in-delay-2">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Curated answers</span>
              <h2>FAQs</h2>
            </div>
            <span class="hint">{{ faqs.length }}</span>
          </div>

          <div v-if="faqs.length === 0" class="faq-empty">
            <el-icon><ChatLineSquare /></el-icon>
            <p>No FAQs have been written for this course yet.</p>
          </div>

          <el-collapse v-else v-model="openFaqs" accordion class="faq-collapse">
            <el-collapse-item v-for="faq in faqs" :key="faq.id" :name="faq.id">
              <template #title>
                <span class="faq-question">{{ faq.question }}</span>
              </template>
              <div class="faq-answer">
                <p>{{ faq.answer }}</p>
                <span v-if="faq.keywords" class="faq-keywords">Keywords: {{ faq.keywords }}</span>
              </div>
            </el-collapse-item>
          </el-collapse>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  ChatDotRound,
  ChatLineSquare,
  Download,
  Files,
  UserFilled,
} from '@element-plus/icons-vue'
import { catalogApi } from '../../api/catalog'
import { documentsApi } from '../../api/documents'
import { getErrorMessage } from '../../utils/errors'
import { formatDate } from '../../utils/format'
import { fileTypeLabel } from '../../utils/labels'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const error = ref('')
const course = ref(null)
const materials = ref([])
const faqs = ref([])
const openFaqs = ref(null)
const downloadingId = ref(null)

watch(
  () => route.params.id,
  () => loadCourse(),
  { immediate: true },
)

async function loadCourse() {
  loading.value = true
  error.value = ''
  try {
    const id = route.params.id
    const [courseData, materialData, faqData] = await Promise.all([
      catalogApi.getCourse(id),
      catalogApi.getMaterials({ courseId: id }),
      catalogApi.getActiveFaqs({ courseId: id }),
    ])
    course.value = courseData
    materials.value = materialData
    faqs.value = faqData
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load this course.')
    course.value = null
  } finally {
    loading.value = false
  }
}

async function download(material) {
  if (downloadingId.value) return
  downloadingId.value = material.id
  try {
    await documentsApi.download(material.id, material.originalFileName)
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not download this material.'))
  } finally {
    downloadingId.value = null
  }
}

function askThisCourse() {
  router.push({ name: 'student-ask', query: { courseId: String(course.value.id) } })
}
</script>

<style scoped>
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 18px;
  color: var(--ink-600);
  font-size: 0.82rem;
  font-weight: 650;
}

.back-link:hover {
  color: var(--indigo);
}

.course-hero {
  padding: 32px 34px;
  border-radius: 26px;
  background:
    radial-gradient(circle at 90% 5%, rgba(20, 125, 122, 0.26), transparent 20rem),
    linear-gradient(130deg, #10233d, #1a3554);
  color: #f9f4e8;
  box-shadow: var(--shadow-md);
  margin-bottom: 24px;
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.category-pill {
  padding: 5px 9px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.12);
  color: #e7c076;
  font-size: 0.64rem;
  font-weight: 800;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.course-code {
  color: rgba(255, 255, 255, 0.55);
  font-family: var(--font-mono);
  font-size: 0.75rem;
  font-weight: 700;
}

.course-hero h1 {
  margin: 0 0 12px;
  max-width: 760px;
  font-size: clamp(2.3rem, 4.1vw, 3.4rem);
  color: #fffaf0;
  font-weight: 500;
}

.course-hero > p {
  max-width: 710px;
  margin-bottom: 22px;
  color: rgba(250, 245, 234, 0.68);
  line-height: 1.7;
}

.hero-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  color: rgba(250, 245, 234, 0.65);
  font-size: 0.78rem;
}

.hero-meta span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.hero-meta .el-icon {
  color: #e2b462;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: 26px;
}

.hero-actions .el-button {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #d9a24a, #f0c778);
  color: #261b09;
  box-shadow: none;
}

.hero-actions .el-button:hover {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #e5b158, #f5d28c);
  color: #261b09;
}

.hero-hint {
  color: rgba(250, 245, 234, 0.42);
  font-size: 0.72rem;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, 0.85fr);
  gap: 24px;
  align-items: start;
}

.materials-card,
.faq-card {
  padding: 26px 28px;
}

.materials-card .section-title-row,
.faq-card .section-title-row {
  margin-bottom: 16px;
}

.materials-card h2,
.faq-card h2 {
  margin-top: 7px;
  font-size: 1.55rem;
}

.material-list {
  display: flex;
  flex-direction: column;
}

.material-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 0;
  border-top: 1px solid var(--line);
}

.material-row:first-child {
  border-top: 0;
  padding-top: 4px;
}

.file-pill {
  flex: 0 0 auto;
}

.material-copy {
  flex: 1;
  min-width: 0;
}

.material-copy h3 {
  margin: 2px 0 5px;
  font-size: 1.02rem;
  line-height: 1.35;
  color: var(--ink-900);
  font-family: var(--font-body);
  font-weight: 700;
  letter-spacing: 0;
}

.material-file {
  margin: 0 0 7px;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.67rem;
  overflow-wrap: anywhere;
}

.material-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--ink-500);
  font-size: 0.69rem;
}

.material-download {
  flex: 0 0 auto;
}

.compact-empty {
  padding: 38px 20px;
}

.faq-card {
  position: sticky;
  top: 98px;
}

.faq-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 10px;
  padding: 26px 14px;
  color: var(--ink-500);
  font-size: 0.82rem;
}

.faq-empty .el-icon {
  font-size: 26px;
  color: var(--teal);
}

.faq-empty p {
  margin: 0;
}

.faq-collapse {
  border-top: 0;
  border-bottom: 0;
  --el-collapse-header-bg-color: transparent;
  --el-collapse-content-bg-color: transparent;
  --el-collapse-border-color: var(--line);
}

.faq-collapse :deep(.el-collapse-item__header) {
  height: auto;
  min-height: 48px;
  line-height: 1.45;
  padding: 8px 0;
  font-family: var(--font-body);
  font-size: 0.86rem;
  font-weight: 650;
  color: var(--ink-800);
  align-items: flex-start;
}

.faq-collapse :deep(.el-collapse-item__arrow) {
  margin-top: 4px;
  color: var(--teal);
}

.faq-question {
  padding-right: 8px;
}

.faq-answer {
  padding: 0 0 15px;
}

.faq-answer p {
  margin: 0 0 10px;
  color: var(--ink-700);
  font-family: var(--font-display);
  font-size: 0.98rem;
  line-height: 1.68;
}

.faq-keywords {
  display: block;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.66rem;
  line-height: 1.5;
  overflow-wrap: anywhere;
}

@media (max-width: 1080px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .faq-card {
    position: static;
  }
}

@media (max-width: 700px) {
  .course-hero {
    padding: 26px 20px;
    border-radius: 22px;
  }

  .materials-card,
  .faq-card {
    padding: 20px 16px;
  }

  .material-row {
    flex-wrap: wrap;
  }

  .material-download {
    width: 100%;
  }

  .hero-actions .el-button {
    width: 100%;
  }
}
</style>
