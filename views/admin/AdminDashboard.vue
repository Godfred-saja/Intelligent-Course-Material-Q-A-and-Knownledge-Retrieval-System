<template>
  <div class="page-shell admin-dashboard">
    <section class="admin-hero rise-in">
      <div class="hero-grid-mark" aria-hidden="true"></div>
      <div class="hero-copy">
        <span class="hero-eyebrow">Administrator workspace</span>
        <h1>A clear view of the campus knowledge library.</h1>
        <p>
          Oversee accounts, course structure, uploaded materials and the questions students are
          asking. Every number below comes from the operational database, not a static mock-up.
        </p>
        <div class="hero-actions">
          <el-button size="large" class="gold-button" @click="router.push('/admin/users')">
            <el-icon><User /></el-icon>
            <span>Manage users</span>
          </el-button>
          <el-button size="large" class="ghost-button" @click="router.push('/admin/documents')">
            <el-icon><FolderOpened /></el-icon>
            <span>Review repository</span>
          </el-button>
        </div>
      </div>
      <div class="hero-side">
        <div class="side-metric">
          <span>Active FAQs</span>
          <strong>{{ dashboard.activeFaqs }}</strong>
        </div>
        <div class="side-metric">
          <span>Courses</span>
          <strong>{{ dashboard.courses }}</strong>
        </div>
      </div>
    </section>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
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
      :title="`${dashboard.failedDocuments} document${dashboard.failedDocuments === 1 ? ' has' : 's have'} failed processing.`"
      description="Failed documents are not visible to students. Review the extractor message or remove the file."
    >
      <template #default>
        <el-button size="small" type="warning" plain @click="router.push({ name: 'admin-documents', query: { status: 'FAILED' } })">
          Review failed documents
        </el-button>
      </template>
    </el-alert>

    <section v-loading="loading" class="stats-grid dashboard-stats">
      <StatCard
        label="User accounts"
        :value="dashboard.totalUsers"
        :caption="`${dashboard.activeUsers} active · ${dashboard.students} students · ${dashboard.instructors} instructors`"
        :icon="UserFilled"
        tone="indigo"
        :delay="1"
      />
      <StatCard
        label="Active documents"
        :value="dashboard.activeDocuments"
        :caption="`${dashboard.totalDocuments} stored · ${dashboard.failedDocuments} failed`"
        :icon="Files"
        tone="teal"
        :delay="2"
      />
      <StatCard label="Searchable passages" :value="dashboard.totalChunks" caption="Knowledge chunks in MySQL" :icon="Document" tone="amber" :delay="3" />
      <StatCard
        label="Queries recorded"
        :value="dashboard.totalQueries"
        :caption="`${dashboard.queriesToday} today · ${dashboard.noResultQueries} no-result`"
        :icon="ChatDotRound"
        tone="indigo"
        :delay="3"
      />
    </section>

    <div class="admin-grid">
      <section class="surface-card chart-card rise-in rise-in-delay-2">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">Usage trend</span>
            <h2>Last 7 days</h2>
          </div>
          <span class="hint">Student searches per day</span>
        </div>

        <div class="chart">
          <div v-for="day in dashboard.queriesByDay" :key="day.date" class="chart-column">
            <span class="chart-value">{{ day.count }}</span>
            <div class="bar-track">
              <div class="bar-fill" :style="{ height: barHeight(day.count) }"></div>
            </div>
            <span class="chart-label">{{ formatShortDate(day.date) }}</span>
          </div>
        </div>

        <div class="chart-foot">
          <span><strong>{{ dashboard.noResultQueries }}</strong> queries ended with no sufficiently relevant material</span>
          <el-button text type="primary" size="small" @click="router.push('/admin/queries')">
            Open query activity
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
      </section>

      <aside class="role-card surface-card rise-in rise-in-delay-2">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">People</span>
            <h2>Role distribution</h2>
          </div>
        </div>
        <div class="role-list">
          <div class="role-line">
            <div class="role-line-head">
              <span>Students</span>
              <strong>{{ dashboard.students }}</strong>
            </div>
            <div class="role-track"><div class="role-fill role-fill--students" :style="{ width: roleWidth(dashboard.students) }"></div></div>
          </div>
          <div class="role-line">
            <div class="role-line-head">
              <span>Instructors</span>
              <strong>{{ dashboard.instructors }}</strong>
            </div>
            <div class="role-track"><div class="role-fill role-fill--instructors" :style="{ width: roleWidth(dashboard.instructors) }"></div></div>
          </div>
          <div class="role-line">
            <div class="role-line-head">
              <span>Administrators</span>
              <strong>{{ dashboard.admins }}</strong>
            </div>
            <div class="role-track"><div class="role-fill role-fill--admins" :style="{ width: roleWidth(dashboard.admins) }"></div></div>
          </div>
        </div>
        <el-button class="role-action" @click="router.push('/admin/roles')">
          Review role definitions
          <el-icon><Key /></el-icon>
        </el-button>
      </aside>
    </div>

    <section class="surface-card recent-card rise-in rise-in-delay-3">
      <div class="section-title-row">
        <div>
          <span class="eyebrow">Latest activity</span>
          <h2>Recent student queries</h2>
        </div>
        <el-button text type="primary" @click="router.push('/admin/queries')">
          View all activity
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-if="dashboard.recentQueries.length === 0" class="empty-panel compact-empty">
        <div class="empty-icon"><el-icon><ChatDotRound /></el-icon></div>
        <h3>No queries have been recorded yet</h3>
        <p>Once students start searching their course materials, the newest queries appear here for monitoring.</p>
      </div>

      <div v-else class="recent-query-list">
        <div v-for="query in dashboard.recentQueries" :key="query.id" class="recent-query-row">
          <div class="student-avatar">{{ initials(query.studentName) }}</div>
          <div class="recent-query-copy">
            <div class="recent-query-meta">
              <span class="student-name">{{ query.studentName }}</span>
              <span v-if="query.courseCode" class="course-code">{{ query.courseCode }}</span>
              <span class="query-date">{{ formatDateTime(query.createdAt) }}</span>
            </div>
            <p>{{ query.question }}</p>
          </div>
          <div class="recent-query-result">
            <StatusChip :label="outcomeMeta(query.outcome).label" :tone="outcomeMeta(query.outcome).tone" />
            <span>{{ query.resultCount }} {{ query.resultCount === 1 ? 'passage' : 'passages' }}</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  ChatDotRound,
  Document,
  Files,
  FolderOpened,
  Key,
  User,
  UserFilled,
} from '@element-plus/icons-vue'
import StatCard from '../../components/StatCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import { adminApi } from '../../api/admin'
import { getErrorMessage } from '../../utils/errors'
import { formatDateTime, formatShortDate, initials } from '../../utils/format'
import { outcomeMeta } from '../../utils/labels'

const router = useRouter()
const loading = ref(false)
const error = ref('')

const dashboard = reactive({
  totalUsers: 0,
  activeUsers: 0,
  students: 0,
  instructors: 0,
  admins: 0,
  categories: 0,
  courses: 0,
  totalDocuments: 0,
  activeDocuments: 0,
  failedDocuments: 0,
  totalChunks: 0,
  activeFaqs: 0,
  totalQueries: 0,
  queriesToday: 0,
  noResultQueries: 0,
  queriesByDay: [],
  recentQueries: [],
})

const maxDaily = computed(() => Math.max(1, ...dashboard.queriesByDay.map((day) => day.count)))
const maxRole = computed(() => Math.max(1, dashboard.students, dashboard.instructors, dashboard.admins))

onMounted(loadDashboard)

async function loadDashboard() {
  loading.value = true
  error.value = ''
  try {
    Object.assign(dashboard, await adminApi.getDashboard())
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load the administration overview.')
  } finally {
    loading.value = false
  }
}

function barHeight(count) {
  if (!count) return '3%'
  return `${Math.max(10, Math.round((count / maxDaily.value) * 100))}%`
}

function roleWidth(count) {
  return `${Math.max(5, Math.round((count / maxRole.value) * 100))}%`
}
</script>

<style scoped>
.admin-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-bottom: 24px;
  padding: 38px 42px 34px;
  border-radius: 28px;
  color: #fbf6e9;
  background:
    radial-gradient(circle at 82% 15%, rgba(20, 125, 122, 0.3), transparent 20rem),
    radial-gradient(circle at 5% 100%, rgba(200, 141, 50, 0.18), transparent 18rem),
    linear-gradient(128deg, #10233e 0%, #162f4b 60%, #0e3f53 100%);
  box-shadow: 0 24px 60px rgba(18, 37, 63, 0.2);
}

.hero-grid-mark {
  position: absolute;
  right: -40px;
  top: -40px;
  width: 340px;
  height: 340px;
  opacity: 0.09;
  background-image: radial-gradient(circle, #fff 1.2px, transparent 1.2px);
  background-size: 19px 19px;
  -webkit-mask-image: radial-gradient(circle at center, #000, transparent 70%);
  mask-image: radial-gradient(circle at center, #000, transparent 70%);
}

.hero-copy {
  position: relative;
  z-index: 1;
  max-width: 720px;
}

.hero-eyebrow {
  color: #e4b665;
  font-size: 0.67rem;
  font-weight: 800;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.hero-copy h1 {
  margin: 14px 0 14px;
  max-width: 680px;
  font-size: clamp(2.15rem, 4.1vw, 3.2rem);
  line-height: 1.04;
  font-weight: 500;
  color: #fffaf0;
}

.hero-copy p {
  max-width: 620px;
  margin-bottom: 24px;
  color: rgba(250, 245, 234, 0.66);
  font-size: 0.96rem;
  line-height: 1.72;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.gold-button {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #d9a24a, #f0c778);
  color: #261b09;
  font-weight: 750;
}

.gold-button:hover {
  border-color: #e4b45e;
  background: linear-gradient(135deg, #e5b158, #f5d28c);
  color: #261b09;
}

.ghost-button {
  border-color: rgba(255, 255, 255, 0.22);
  background: rgba(255, 255, 255, 0.06);
  color: #f7f1e3;
}

.ghost-button:hover {
  border-color: rgba(255, 255, 255, 0.35);
  background: rgba(255, 255, 255, 0.11);
  color: #fff;
}

.hero-side {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 28px;
  flex: 0 0 auto;
}

.side-metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 17px;
  border-left: 1px solid rgba(255, 255, 255, 0.16);
}

.side-metric span {
  color: rgba(250, 245, 234, 0.47);
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  white-space: nowrap;
}

.side-metric strong {
  font-family: var(--font-display);
  font-size: 2rem;
  font-weight: 500;
  line-height: 1;
  color: #f5d18a;
}

.failed-alert {
  margin-bottom: 20px;
}

.dashboard-stats {
  margin-bottom: 24px;
}

.admin-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(280px, 0.75fr);
  gap: 24px;
  align-items: stretch;
  margin-bottom: 24px;
}

.chart-card,
.role-card {
  padding: 26px 28px;
}

.chart-card h2,
.role-card h2 {
  margin-top: 7px;
  font-size: 1.55rem;
}

.chart {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 10px;
  align-items: end;
  height: 195px;
  padding: 12px 4px 0;
}

.chart-column {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  height: 100%;
  gap: 5px;
}

.chart-value {
  color: var(--ink-600);
  font-family: var(--font-mono);
  font-size: 0.63rem;
  font-weight: 650;
}

.bar-track {
  display: flex;
  align-items: flex-end;
  width: 100%;
  max-width: 36px;
  height: 125px;
  border-radius: 8px;
  background: #f2eee4;
  overflow: hidden;
}

.bar-fill {
  width: 100%;
  border-radius: 8px 8px 0 0;
  background: linear-gradient(180deg, #2e73a1, #147d7a);
  min-height: 3px;
  transition: height 0.35s ease;
}

.chart-label {
  color: var(--ink-500);
  font-size: 0.64rem;
  white-space: nowrap;
}

.chart-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 17px;
  padding-top: 15px;
  border-top: 1px solid var(--line);
  color: var(--ink-600);
  font-size: 0.73rem;
}

.chart-foot strong {
  color: var(--amber-deep);
}

.role-card {
  display: flex;
  flex-direction: column;
}

.role-list {
  display: flex;
  flex-direction: column;
  gap: 19px;
  margin: 7px 0 22px;
}

.role-line-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 7px;
  color: var(--ink-700);
  font-size: 0.77rem;
}

.role-line-head strong {
  color: var(--ink-900);
  font-family: var(--font-mono);
  font-size: 0.74rem;
}

.role-track {
  height: 8px;
  border-radius: 999px;
  background: #efebe1;
  overflow: hidden;
}

.role-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.4s ease;
}

.role-fill--students { background: var(--indigo); }
.role-fill--instructors { background: var(--teal); }
.role-fill--admins { background: var(--amber); }

.role-action {
  width: 100%;
  margin-top: auto;
}

.recent-card {
  padding: 26px 28px;
}

.recent-card .section-title-row {
  margin-bottom: 15px;
}

.recent-card h2 {
  margin-top: 7px;
  font-size: 1.6rem;
}

.recent-query-list {
  display: flex;
  flex-direction: column;
}

.recent-query-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 2px;
  border-top: 1px solid var(--line);
}

.recent-query-row:first-child {
  border-top: 0;
}

.student-avatar {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 0.7rem;
  font-weight: 800;
}

.recent-query-copy {
  flex: 1;
  min-width: 0;
}

.recent-query-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 0.69rem;
}

.student-name {
  color: var(--ink-800);
  font-weight: 700;
}

.course-code {
  color: var(--teal);
  font-family: var(--font-mono);
  font-weight: 700;
}

.query-date {
  color: var(--ink-500);
}

.recent-query-copy p {
  margin: 6px 0 0;
  color: var(--ink-800);
  font-size: 0.85rem;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.recent-query-result {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  flex: 0 0 auto;
}

.recent-query-result > span:last-child {
  color: var(--ink-500);
  font-size: 0.65rem;
}

.compact-empty {
  padding: 34px 20px;
}

@media (max-width: 1080px) {
  .admin-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .hero-side {
    padding-top: 4px;
  }

  .admin-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .admin-hero {
    padding: 26px 18px 22px;
    border-radius: 22px;
  }

  .hero-side {
    gap: 18px;
  }

  .chart-card,
  .role-card,
  .recent-card {
    padding: 20px 16px;
  }

  .chart {
    height: 165px;
    gap: 4px;
  }

  .bar-track {
    height: 104px;
  }

  .chart-label {
    font-size: 0.57rem;
  }

  .recent-query-row {
    flex-wrap: wrap;
  }

  .recent-query-result {
    flex-direction: row;
    align-items: center;
    margin-left: 48px;
  }
}
</style>
