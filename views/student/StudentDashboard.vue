<template>
  <div class="page-shell student-dashboard">
    <section class="hero-panel rise-in">
      <div class="hero-glow hero-glow--one"></div>
      <div class="hero-glow hero-glow--two"></div>
      <div class="hero-content">
        <span class="hero-eyebrow">Student workspace</span>
        <h1>{{ greeting() }}, {{ firstName }}.</h1>
        <p class="hero-lead">
          Ask a question in your own words. CourseLens finds the closest passages in your course
          materials and shows exactly where each one came from.
        </p>

        <form class="hero-search" @submit.prevent="startSearch">
          <el-input
            v-model="quickQuestion"
            size="large"
            placeholder="What are the main principles discussed in Chapter 2?"
            :prefix-icon="Search"
            aria-label="Ask a question"
          />
          <el-select v-model="quickCourseId" placeholder="All courses" clearable class="hero-course">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="`${course.code} · ${course.title}`"
              :value="course.id"
            />
          </el-select>
          <el-button type="primary" size="large" native-type="submit">
            Search
            <el-icon class="button-icon"><ArrowRight /></el-icon>
          </el-button>
        </form>

        <div class="hero-foot">
          <span><el-icon><CircleCheck /></el-icon> Cited from uploaded materials</span>
          <span><el-icon><CircleCheck /></el-icon> Never invented answers</span>
          <span><el-icon><CircleCheck /></el-icon> Your history stays private</span>
        </div>
      </div>
    </section>

    <el-alert
      v-if="error"
      class="dashboard-alert"
      type="error"
      :closable="false"
      show-icon
      :title="error"
    >
      <template #default>
        <el-button size="small" @click="loadDashboard">Try again</el-button>
      </template>
    </el-alert>

    <section v-loading="loading" class="stats-grid dashboard-stats">
      <StatCard label="Your queries" :value="dashboard.totalQueries" caption="Private to your account" :icon="ChatDotRound" tone="indigo" :delay="1" />
      <StatCard label="Courses available" :value="dashboard.availableCourses" caption="Across departments" :icon="Reading" tone="teal" :delay="2" />
      <StatCard label="Searchable materials" :value="dashboard.activeMaterials" caption="Processed documents" :icon="Files" tone="amber" :delay="3" />
      <StatCard label="Active FAQs" :value="dashboard.activeFaqs" caption="Curated by instructors" :icon="ChatLineSquare" tone="indigo" :delay="3" />
    </section>

    <div class="dashboard-grid">
      <section class="surface-card recent-card rise-in rise-in-delay-2">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">Your learning trail</span>
            <h2>Recent questions</h2>
          </div>
          <el-button text type="primary" @click="router.push('/student/history')">
            View all history
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div v-if="dashboard.recentQueries.length === 0" class="empty-panel recent-empty">
          <div class="empty-icon"><el-icon><ChatDotRound /></el-icon></div>
          <h3>No questions yet</h3>
          <p>Start with something from your lecture notes. This is where your next search will appear.</p>
          <el-button type="primary" @click="router.push('/student/ask')">
            Ask your first question
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div v-else class="recent-list">
          <RouterLink
            v-for="query in dashboard.recentQueries"
            :key="query.id"
            :to="`/student/queries/${query.id}`"
            class="recent-row"
          >
            <div class="recent-main">
              <div class="recent-meta">
                <StatusChip :label="outcomeMeta(query.outcome).label" :tone="outcomeMeta(query.outcome).tone" />
                <span v-if="query.courseCode" class="recent-course">{{ query.courseCode }}</span>
                <span class="recent-date">{{ formatDate(query.createdAt) }}</span>
              </div>
              <strong>{{ query.question }}</strong>
              <span class="recent-count">
                {{ query.resultCount }} {{ query.resultCount === 1 ? 'passage' : 'passages' }}
                <template v-if="query.faqMatched"> · FAQ answer available</template>
              </span>
            </div>
            <span class="recent-arrow"><el-icon><ArrowRight /></el-icon></span>
          </RouterLink>
        </div>
      </section>

      <aside class="dashboard-side">
        <section class="surface-card side-card rise-in rise-in-delay-3">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Start here</span>
              <h2>Your courses</h2>
            </div>
          </div>

          <div v-if="courses.length === 0" class="mini-empty">No courses have been published yet.</div>
          <div v-else class="course-mini-list">
            <RouterLink
              v-for="course in courses.slice(0, 4)"
              :key="course.id"
              :to="`/student/courses/${course.id}`"
              class="course-mini"
            >
              <span class="course-mini-code">{{ course.code }}</span>
              <span class="course-mini-copy">
                <strong>{{ course.title }}</strong>
                <small>{{ course.activeDocumentCount }} materials · {{ course.activeFaqCount }} FAQs</small>
              </span>
              <el-icon><ArrowRight /></el-icon>
            </RouterLink>
          </div>

          <el-button class="side-button" @click="router.push('/student/courses')">
            Browse all courses
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </section>

        <section class="quote-card rise-in rise-in-delay-3">
          <span class="quote-mark">“</span>
          <p>
            Good questions are part of learning. A search result is a starting point — follow the
            citation and read the surrounding passage.
          </p>
          <span class="quote-caption">A note from your course team</span>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  ChatDotRound,
  ChatLineSquare,
  CircleCheck,
  Files,
  Reading,
  Search,
} from '@element-plus/icons-vue'
import StatCard from '../../components/StatCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import { catalogApi } from '../../api/catalog'
import { studentApi } from '../../api/student'
import { authStore } from '../../stores/auth'
import { getErrorMessage } from '../../utils/errors'
import { formatDate, greeting } from '../../utils/format'
import { outcomeMeta } from '../../utils/labels'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const quickQuestion = ref('')
const quickCourseId = ref(null)
const courses = ref([])

const dashboard = reactive({
  totalQueries: 0,
  noResultQueries: 0,
  availableCourses: 0,
  activeMaterials: 0,
  activeFaqs: 0,
  recentQueries: [],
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
    const [dashboardData, courseData] = await Promise.all([
      studentApi.getDashboard(),
      catalogApi.getCourses(),
    ])
    Object.assign(dashboard, dashboardData)
    courses.value = courseData
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load your dashboard.')
  } finally {
    loading.value = false
  }
}

function startSearch() {
  const question = quickQuestion.value.trim()
  if (!question) {
    ElMessage.info('Type a question or a few keywords to search your course materials.')
    return
  }
  const query = { q: question, auto: '1' }
  if (quickCourseId.value) query.courseId = String(quickCourseId.value)
  router.push({ name: 'student-ask', query })
}
</script>

<style scoped>
.hero-panel {
  position: relative;
  overflow: hidden;
  margin-bottom: 24px;
  padding: 42px 44px 36px;
  border-radius: 28px;
  background:
    radial-gradient(circle at 86% 15%, rgba(233, 189, 108, 0.19), transparent 20rem),
    linear-gradient(128deg, #10243f 0%, #132f50 55%, #0f504e 100%);
  box-shadow: 0 24px 60px rgba(18, 37, 63, 0.2);
  color: #fbf6e9;
}

.hero-glow {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.09);
  pointer-events: none;
}

.hero-glow--one {
  width: 400px;
  height: 400px;
  right: -120px;
  top: -190px;
}

.hero-glow--two {
  width: 250px;
  height: 250px;
  right: 100px;
  bottom: -180px;
  border-color: rgba(231, 185, 102, 0.16);
}

.hero-content {
  position: relative;
  z-index: 1;
}

.hero-eyebrow {
  display: inline-block;
  color: #e6bb6c;
  font-size: 0.67rem;
  font-weight: 800;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.hero-content h1 {
  margin: 14px 0 14px;
  max-width: 720px;
  font-size: clamp(2.25rem, 4.2vw, 3.4rem);
  line-height: 1.04;
  font-weight: 500;
  color: #fffaf0;
}

.hero-lead {
  max-width: 630px;
  margin-bottom: 26px;
  color: rgba(250, 245, 234, 0.7);
  font-size: 0.99rem;
  line-height: 1.7;
}

.hero-search {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 210px auto;
  gap: 10px;
  max-width: 860px;
  padding: 9px;
  border-radius: 17px;
  background: rgba(255, 253, 247, 0.11);
  border: 1px solid rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(6px);
}

.hero-search :deep(.el-input__wrapper),
.hero-search :deep(.el-select__wrapper) {
  min-height: 46px;
  border-radius: 11px;
  box-shadow: none;
  background: rgba(255, 253, 247, 0.96);
}

.hero-search :deep(.el-input__prefix) {
  color: var(--teal);
}

.hero-search .el-button {
  min-height: 46px;
  border-radius: 11px;
  border-color: #e4b45e;
  background: linear-gradient(135deg, #d9a24a, #f0c778);
  color: #261b09;
  font-weight: 750;
  box-shadow: none;
}

.hero-search .el-button:hover {
  background: linear-gradient(135deg, #e5b158, #f5d28c);
  border-color: #e4b45e;
  color: #261b09;
  transform: translateY(-1px);
}

.hero-course {
  width: 100%;
}

.button-icon {
  margin-left: 6px;
}

.hero-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 20px;
  color: rgba(250, 245, 234, 0.53);
  font-size: 0.75rem;
}

.hero-foot span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.hero-foot .el-icon {
  color: #e0ae57;
  font-size: 14px;
}

.dashboard-alert {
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

.recent-empty {
  border: 1px dashed var(--line-strong);
}

.recent-list {
  display: flex;
  flex-direction: column;
}

.recent-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 17px 4px;
  border-top: 1px solid var(--line);
  color: inherit;
  transition: background 0.15s ease, padding 0.15s ease;
}

.recent-row:first-child {
  border-top: 0;
}

.recent-row:hover {
  background: #fbf8f0;
  padding-left: 10px;
  padding-right: 10px;
  border-radius: 12px;
}

.recent-main {
  min-width: 0;
}

.recent-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 6px;
}

.recent-course {
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.68rem;
  font-weight: 700;
}

.recent-date {
  color: var(--ink-500);
  font-size: 0.7rem;
}

.recent-row strong {
  display: block;
  color: var(--ink-900);
  font-size: 0.94rem;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.recent-count {
  display: block;
  margin-top: 5px;
  color: var(--ink-500);
  font-size: 0.73rem;
}

.recent-arrow {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
  border-radius: 9px;
  color: var(--ink-500);
  background: var(--surface-2);
}

.dashboard-side {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.side-card {
  padding: 24px;
}

.side-card .section-title-row {
  margin-bottom: 14px;
}

.side-card h2 {
  margin-top: 7px;
  font-size: 1.5rem;
}

.course-mini-list {
  display: flex;
  flex-direction: column;
}

.course-mini {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 0;
  border-top: 1px solid var(--line);
  color: inherit;
}

.course-mini:first-child {
  border-top: 0;
  padding-top: 0;
}

.course-mini:hover .course-mini-copy strong {
  color: var(--indigo);
}

.course-mini-code {
  display: grid;
  place-items: center;
  width: 46px;
  height: 34px;
  flex: 0 0 auto;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.64rem;
  font-weight: 700;
}

.course-mini-copy {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.course-mini-copy strong {
  color: var(--ink-800);
  font-size: 0.81rem;
  line-height: 1.35;
  transition: color 0.15s ease;
}

.course-mini-copy small {
  margin-top: 3px;
  color: var(--ink-500);
  font-size: 0.68rem;
}

.course-mini > .el-icon {
  color: var(--ink-400);
  font-size: 14px;
}

.mini-empty {
  color: var(--ink-500);
  font-size: 0.82rem;
  padding: 8px 0;
}

.side-button {
  width: 100%;
  margin-top: 16px;
}

.quote-card {
  padding: 24px;
  border-radius: var(--radius-lg);
  border: 1px solid rgba(200, 141, 50, 0.25);
  background: linear-gradient(145deg, #fbf3e4, #f7ecd8);
  color: var(--ink-800);
}

.quote-mark {
  display: block;
  height: 28px;
  font-family: var(--font-display);
  font-size: 3rem;
  line-height: 0.8;
  color: var(--amber);
}

.quote-card p {
  margin: 10px 0 14px;
  font-family: var(--font-display);
  font-size: 1.02rem;
  line-height: 1.65;
}

.quote-caption {
  color: var(--ink-500);
  font-size: 0.67rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

@media (max-width: 1120px) {
  .hero-search {
    grid-template-columns: minmax(0, 1fr) 190px auto;
  }
}

@media (max-width: 980px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .hero-panel {
    padding: 32px 28px 28px;
  }

  .hero-search {
    grid-template-columns: 1fr 1fr;
  }

  .hero-search > :deep(.el-input) {
    grid-column: 1 / -1;
  }
}

@media (max-width: 620px) {
  .hero-panel {
    border-radius: 22px;
    padding: 26px 18px 22px;
  }

  .hero-search {
    grid-template-columns: 1fr;
    padding: 8px;
  }

  .hero-search > :deep(.el-input),
  .hero-course {
    grid-column: auto;
  }

  .hero-foot {
    gap: 10px;
    flex-direction: column;
  }

  .recent-card {
    padding: 20px 16px;
  }

  .recent-card .section-title-row {
    align-items: flex-start;
  }

  .recent-row {
    align-items: flex-start;
  }
}
</style>
