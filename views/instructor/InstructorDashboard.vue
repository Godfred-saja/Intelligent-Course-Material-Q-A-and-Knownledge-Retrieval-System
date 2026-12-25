<template>
  <div class="page-shell instructor-dashboard">
    <section class="hero-panel rise-in">
      <div class="hero-ring hero-ring--one"></div>
      <div class="hero-ring hero-ring--two"></div>
      <div class="hero-content">
        <div>
          <span class="hero-eyebrow">Instructor workspace</span>
          <h1>{{ greeting() }}, {{ firstName }}.</h1>
          <p class="hero-lead">
            Your materials are the evidence behind every answer. Upload a document, curate the FAQs
            students ask about most, and see which questions are shaping the course conversation.
          </p>
          <div class="hero-actions">
            <el-button size="large" class="hero-button hero-button--primary" @click="router.push('/instructor/upload')">
              <el-icon><UploadFilled /></el-icon>
              <span>Upload material</span>
            </el-button>
            <el-button size="large" class="hero-button hero-button--ghost" @click="router.push('/instructor/search')">
              <el-icon><Search /></el-icon>
              <span>Search my library</span>
            </el-button>
          </div>
        </div>
        <div class="hero-facts">
          <div class="hero-fact">
            <strong>{{ dashboard.courses }}</strong>
            <span>assigned courses</span>
          </div>
          <div class="hero-fact">
            <strong>{{ dashboard.totalQueries }}</strong>
            <span>student queries</span>
          </div>
          <div class="hero-fact">
            <strong>{{ dashboard.activeFaqs }}</strong>
            <span>active FAQs</span>
          </div>
        </div>
      </div>
    </section>

    <el-alert
      v-if="error"
      class="mb-2"
      type="error"
      :closable="false"
      show-icon
      :title="error"
    >
      <template #default>
        <el-button size="small" @click="loadDashboard">Try again</el-button>
      </template>
    </el-alert>

    <el-alert
      v-if="dashboard.failedDocuments > 0"
      class="failed-alert"
      type="warning"
      :closable="false"
      show-icon
      :title="`${dashboard.failedDocuments} uploaded ${dashboard.failedDocuments === 1 ? 'document has' : 'documents have'} failed processing.`"
      description="Failed materials are not searchable by students. Open the document list to see the extraction message or remove the file."
    >
      <template #default>
        <el-button size="small" type="warning" plain @click="router.push({ name: 'instructor-materials', query: { status: 'FAILED' } })">
          Review failed materials
        </el-button>
      </template>
    </el-alert>

    <section v-loading="loading" class="stats-grid dashboard-stats">
      <StatCard label="My courses" :value="dashboard.courses" caption="You can upload to these courses" :icon="Collection" tone="indigo" :delay="1" />
      <StatCard
        label="Materials"
        :value="dashboard.totalDocuments"
        :caption="`${dashboard.processedDocuments} processed · ${dashboard.failedDocuments} failed`"
        :icon="Files"
        tone="teal"
        :delay="2"
      />
      <StatCard label="Searchable passages" :value="dashboard.totalChunks" caption="Knowledge chunks in your courses" :icon="Document" tone="amber" :delay="3" />
      <StatCard label="Active FAQs" :value="dashboard.activeFaqs" caption="Curated answers in your courses" :icon="ChatLineSquare" tone="indigo" :delay="3" />
    </section>

    <div class="dashboard-grid">
      <section class="surface-card recent-card rise-in rise-in-delay-2">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">Document pipeline</span>
            <h2>Recent uploads</h2>
          </div>
          <el-button text type="primary" @click="router.push('/instructor/materials')">
            Manage materials
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div v-if="dashboard.recentDocuments.length === 0" class="empty-panel recent-empty">
          <div class="empty-icon"><el-icon><UploadFilled /></el-icon></div>
          <h3>No course materials yet</h3>
          <p>Upload a PDF, DOCX, TXT or MD document. It will be extracted into searchable passages and become available to students.</p>
          <el-button type="primary" @click="router.push('/instructor/upload')">
            Upload your first document
          </el-button>
        </div>

        <div v-else class="recent-list">
          <RouterLink
            v-for="document in dashboard.recentDocuments"
            :key="document.id"
            :to="`/instructor/materials?focus=${document.id}`"
            class="recent-row"
          >
            <span class="file-pill" :class="`file-pill--${document.fileExtension}`">
              {{ fileTypeLabel(document.fileExtension) }}
            </span>
            <div class="recent-main">
              <div class="recent-meta">
                <StatusChip
                  :label="documentStatusMeta(document.processingStatus).label"
                  :tone="documentStatusMeta(document.processingStatus).tone"
                />
                <span class="recent-course">{{ document.courseCode }}</span>
              </div>
              <strong>{{ document.title }}</strong>
              <span class="recent-count">
                {{ document.chunkCount }} {{ document.chunkCount === 1 ? 'passage' : 'passages' }}
                <template v-if="document.pageCount"> · {{ document.pageCount }} pages</template>
                · Uploaded {{ formatDate(document.uploadedAt) }}
              </span>
            </div>
            <el-icon class="recent-arrow"><ArrowRight /></el-icon>
          </RouterLink>
        </div>
      </section>

      <aside class="dashboard-side">
        <section class="surface-card insight-card rise-in rise-in-delay-3">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Anonymous aggregates</span>
              <h2>Common questions</h2>
            </div>
            <el-button text type="primary" @click="router.push('/instructor/insights')">
              Details
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>

          <div v-if="dashboard.topQuestions.length === 0" class="mini-empty">
            No queries have been recorded for your courses in the last 30 days.
          </div>
          <div v-else class="question-list">
            <div v-for="(question, index) in dashboard.topQuestions.slice(0, 4)" :key="question.question" class="question-row">
              <span class="question-index">{{ index + 1 }}</span>
              <div>
                <strong>{{ truncate(question.question, 64) }}</strong>
                <span>
                  {{ question.courseCode || 'Course' }} · Asked {{ question.count }}
                  {{ question.count === 1 ? 'time' : 'times' }}
                  <template v-if="question.noResultCount"> · {{ question.noResultCount }} no-result</template>
                </span>
              </div>
            </div>
          </div>
        </section>

        <section class="quick-card rise-in rise-in-delay-3">
          <span class="eyebrow">Teaching toolkit</span>
          <h2>Keep the library useful.</h2>
          <div class="quick-link" @click="router.push('/instructor/faqs')">
            <el-icon><ChatLineSquare /></el-icon>
            <div>
              <strong>Curate a course FAQ</strong>
              <span>Write the answer students should see before raw passages.</span>
            </div>
            <el-icon><ArrowRight /></el-icon>
          </div>
          <div class="quick-link" @click="router.push('/instructor/insights')">
            <el-icon><TrendCharts /></el-icon>
            <div>
              <strong>Review query trends</strong>
              <span>Spot topics that may need clearer notes or a new upload.</span>
            </div>
            <el-icon><ArrowRight /></el-icon>
          </div>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  ChatLineSquare,
  Collection,
  Document,
  Files,
  Search,
  TrendCharts,
  UploadFilled,
} from '@element-plus/icons-vue'
import StatCard from '../../components/StatCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import { instructorApi } from '../../api/instructor'
import { authStore } from '../../stores/auth'
import { getErrorMessage } from '../../utils/errors'
import { formatDate, greeting, truncate } from '../../utils/format'
import { documentStatusMeta, fileTypeLabel } from '../../utils/labels'

const router = useRouter()
const loading = ref(false)
const error = ref('')

const dashboard = reactive({
  courses: 0,
  totalDocuments: 0,
  processedDocuments: 0,
  failedDocuments: 0,
  activeFaqs: 0,
  totalChunks: 0,
  totalQueries: 0,
  recentDocuments: [],
  topQuestions: [],
})

const firstName = computed(() => {
  const name = authStore.state.user?.fullName || 'there'
  const parts = name.split(/\s+/).filter((part) => !part.endsWith('.'))
  return parts[0] || name
})

onMounted(loadDashboard)

async function loadDashboard() {
  loading.value = true
  error.value = ''
  try {
    const data = await instructorApi.getDashboard()
    Object.assign(dashboard, data)
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load your instructor dashboard.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.hero-panel {
  position: relative;
  overflow: hidden;
  margin-bottom: 24px;
  padding: 40px 42px 34px;
  border-radius: 28px;
  background:
    radial-gradient(circle at 85% 10%, rgba(228, 180, 94, 0.17), transparent 18rem),
    linear-gradient(125deg, #10233e 0%, #193b54 58%, #0d5250 100%);
  color: #fbf6e9;
  box-shadow: 0 24px 60px rgba(18, 37, 63, 0.2);
}

.hero-ring {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.09);
  pointer-events: none;
}

.hero-ring--one {
  width: 380px;
  height: 380px;
  right: -110px;
  top: -200px;
}

.hero-ring--two {
  width: 230px;
  height: 230px;
  right: 160px;
  bottom: -170px;
  border-color: rgba(228, 180, 94, 0.16);
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
}

.hero-eyebrow {
  color: #e5b867;
  font-size: 0.67rem;
  font-weight: 800;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.hero-content h1 {
  margin: 14px 0 14px;
  font-size: clamp(2.35rem, 4.2vw, 3.3rem);
  color: #fffaf0;
  font-weight: 500;
  line-height: 1.04;
}

.hero-lead {
  max-width: 650px;
  margin-bottom: 24px;
  color: rgba(250, 245, 234, 0.68);
  font-size: 0.96rem;
  line-height: 1.72;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-button {
  border-radius: 12px;
}

.hero-button--primary {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #d9a24a, #f0c778);
  color: #261b09;
  font-weight: 750;
}

.hero-button--primary:hover {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #e5b158, #f5d28c);
  color: #261b09;
}

.hero-button--ghost {
  border-color: rgba(255, 255, 255, 0.22);
  background: rgba(255, 255, 255, 0.06);
  color: #f7f1e3;
}

.hero-button--ghost:hover {
  border-color: rgba(255, 255, 255, 0.35);
  background: rgba(255, 255, 255, 0.11);
  color: #fff;
}

.hero-facts {
  display: flex;
  gap: 26px;
  flex: 0 0 auto;
  padding-bottom: 4px;
}

.hero-fact {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 16px;
  border-left: 1px solid rgba(255, 255, 255, 0.15);
}

.hero-fact strong {
  font-family: var(--font-display);
  font-size: 1.85rem;
  line-height: 1;
  font-weight: 500;
  color: #f7d390;
}

.hero-fact span {
  color: rgba(250, 245, 234, 0.48);
  font-size: 0.65rem;
  letter-spacing: 0.05em;
  white-space: nowrap;
}

.failed-alert {
  margin-bottom: 20px;
}

.dashboard-stats {
  margin-bottom: 24px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, 0.85fr);
  gap: 24px;
  align-items: start;
}

.recent-card {
  padding: 26px 28px;
}

.recent-card .section-title-row {
  margin-bottom: 18px;
}

.recent-card h2 {
  margin-top: 7px;
  font-size: 1.65rem;
}

.recent-list {
  display: flex;
  flex-direction: column;
}

.recent-row {
  display: flex;
  align-items: flex-start;
  gap: 13px;
  padding: 16px 4px;
  border-top: 1px solid var(--line);
  color: inherit;
}

.recent-row:hover {
  background: #fbf8f0;
  padding-left: 10px;
  padding-right: 10px;
  border-radius: 12px;
}

.recent-row:first-child {
  border-top: 0;
}

.recent-row .file-pill {
  width: 44px;
  height: 44px;
  min-width: 44px;
  font-size: 0.58rem;
}

.recent-main {
  flex: 1;
  min-width: 0;
}

.recent-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 5px;
}

.recent-course {
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.67rem;
  font-weight: 700;
}

.recent-main strong {
  display: block;
  color: var(--ink-900);
  font-size: 0.9rem;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.recent-count {
  display: block;
  margin-top: 4px;
  color: var(--ink-500);
  font-size: 0.7rem;
}

.recent-arrow {
  margin-top: 8px;
  color: var(--ink-400);
}

.dashboard-side {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.insight-card {
  padding: 24px;
}

.insight-card .section-title-row {
  margin-bottom: 12px;
}

.insight-card h2 {
  margin-top: 7px;
  font-size: 1.5rem;
}

.question-list {
  display: flex;
  flex-direction: column;
}

.question-row {
  display: flex;
  gap: 10px;
  padding: 11px 0;
  border-top: 1px solid var(--line);
}

.question-row:first-child {
  border-top: 0;
}

.question-index {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: var(--teal-soft);
  color: var(--teal-deep);
  font-family: var(--font-mono);
  font-size: 0.62rem;
  font-weight: 700;
}

.question-row strong {
  display: block;
  color: var(--ink-800);
  font-size: 0.79rem;
  line-height: 1.4;
}

.question-row span:not(.question-index) {
  display: block;
  margin-top: 4px;
  color: var(--ink-500);
  font-size: 0.66rem;
  line-height: 1.4;
}

.quick-card {
  padding: 24px;
  border-radius: var(--radius-lg);
  background:
    radial-gradient(circle at 100% 0%, rgba(200, 141, 50, 0.14), transparent 15rem),
    var(--ink-900);
  color: #f6f1e4;
}

.quick-card h2 {
  margin: 9px 0 16px;
  font-size: 1.45rem;
  color: #fffaf0;
  font-weight: 500;
}

.quick-link {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 13px;
  margin-top: 8px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.07);
  cursor: pointer;
  transition: background 0.15s ease, transform 0.15s ease;
}

.quick-link:hover {
  background: rgba(255, 255, 255, 0.11);
  transform: translateX(2px);
}

.quick-link > .el-icon:first-child {
  color: #e8bd70;
  font-size: 17px;
}

.quick-link > .el-icon:last-child {
  margin-left: auto;
  color: rgba(255, 255, 255, 0.35);
  font-size: 13px;
}

.quick-link div {
  min-width: 0;
}

.quick-link strong {
  display: block;
  color: #fff9ed;
  font-size: 0.78rem;
}

.quick-link span {
  display: block;
  margin-top: 3px;
  color: rgba(255, 250, 237, 0.48);
  font-size: 0.68rem;
  line-height: 1.45;
}

.mini-empty {
  color: var(--ink-500);
  font-size: 0.8rem;
  line-height: 1.6;
  padding: 8px 0;
}

@media (max-width: 1120px) {
  .hero-content {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-facts {
    padding-top: 6px;
  }
}

@media (max-width: 980px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .hero-panel {
    padding: 30px 26px 26px;
  }
}

@media (max-width: 620px) {
  .hero-panel {
    padding: 26px 18px 22px;
    border-radius: 22px;
  }

  .hero-facts {
    gap: 14px;
    flex-wrap: wrap;
  }

  .hero-fact {
    padding-left: 10px;
  }

  .hero-fact strong {
    font-size: 1.5rem;
  }

  .hero-actions .el-button {
    width: 100%;
  }

  .recent-card {
    padding: 20px 16px;
  }
}
</style>
