<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Usage monitoring</span>
        <h1>Query activity</h1>
        <p>Monitor what students are asking and how often retrieval finds useful material. Administrators have system-wide visibility; students still see only their own histories.</p>
      </div>
      <el-button size="large" @click="router.push('/admin/dashboard')">
        <el-icon><DataLine /></el-icon>
        <span>Usage overview</span>
      </el-button>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadAll">Try again</el-button>
      </template>
    </el-alert>

    <section class="stats-grid query-stats">
      <StatCard label="All queries" :value="summary.totalQueries" caption="Across every student and course" :icon="ChatDotRound" tone="indigo" :delay="1" />
      <StatCard label="Queries today" :value="summary.queriesToday" caption="Since midnight, server local time" :icon="Calendar" tone="teal" :delay="2" />
      <StatCard label="No-result queries" :value="summary.noResultQueries" caption="No sufficiently relevant material found" :icon="WarningFilled" tone="amber" :delay="3" />
    </section>

    <section class="surface-card filter-panel">
      <el-input
        v-model="filters.search"
        placeholder="Search questions, students or courses"
        :prefix-icon="Search"
        clearable
        class="filter-query"
        @keyup.enter="applyFilters"
        @clear="applyFilters"
      />
      <el-select v-model="filters.courseId" placeholder="All courses" clearable class="filter-select" @change="applyFilters">
        <el-option v-for="course in courses" :key="course.id" :label="`${course.code} · ${course.title}`" :value="course.id" />
      </el-select>
      <el-select v-model="filters.outcome" placeholder="Any outcome" clearable class="filter-select" @change="applyFilters">
        <el-option label="FAQ + passages" value="FAQ_AND_MATERIALS" />
        <el-option label="Passages" value="MATERIALS" />
        <el-option label="FAQ only" value="FAQ_ONLY" />
        <el-option label="No results" value="NO_RESULTS" />
      </el-select>
      <el-button type="primary" plain @click="applyFilters">Search</el-button>
      <el-button text @click="resetFilters">Reset</el-button>
    </section>

    <div v-loading="loading" class="table-shell">
      <el-table v-if="queries.content.length > 0" :data="queries.content" style="width: 100%">
        <el-table-column label="Student" min-width="180">
          <template #default="{ row }">
            <div class="student-cell">
              <span class="student-avatar">{{ initials(row.studentName) }}</span>
              <div>
                <strong>{{ row.studentName || 'Unknown student' }}</strong>
                <span>@{{ row.studentUsername }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Question" min-width="330">
          <template #default="{ row }">
            <div class="question-cell">
              <strong>{{ row.question }}</strong>
              <span v-if="row.faqMatched" class="faq-note">FAQ matched: {{ row.faqQuestion }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Course" width="115">
          <template #default="{ row }">
            <span v-if="row.courseCode" class="course-code">{{ row.courseCode }}</span>
            <span v-else class="ink-soft">All courses</span>
          </template>
        </el-table-column>
        <el-table-column label="Outcome" width="145">
          <template #default="{ row }">
            <StatusChip :label="outcomeMeta(row.outcome).label" :tone="outcomeMeta(row.outcome).tone" />
          </template>
        </el-table-column>
        <el-table-column label="Results" width="95" align="center">
          <template #default="{ row }">
            <span class="count-pill">{{ row.resultCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Asked" width="175">
          <template #default="{ row }">
            <span class="date-cell">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-else-if="!loading" class="empty-panel table-empty">
        <div class="empty-icon"><el-icon><ChatDotRound /></el-icon></div>
        <h3>{{ hasFilters ? 'No queries match those filters' : 'No queries have been recorded yet' }}</h3>
        <p v-if="hasFilters">Try a different search, course or outcome.</p>
        <p v-else>Once students ask questions, every query is recorded with its outcome and citation count.</p>
        <el-button v-if="hasFilters" @click="resetFilters">Clear filters</el-button>
      </div>
    </div>

    <div v-if="queries.totalElements > 0" class="pagination-row">
      <span class="pagination-count">{{ queries.totalElements }} {{ queries.totalElements === 1 ? 'query' : 'queries' }} recorded</span>
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="queries.totalElements"
        layout="prev, pager, next"
        background
        @current-change="loadQueries"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Calendar,
  ChatDotRound,
  DataLine,
  Search,
  WarningFilled,
} from '@element-plus/icons-vue'
import StatCard from '../../components/StatCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import { adminApi } from '../../api/admin'
import { catalogApi } from '../../api/catalog'
import { getErrorMessage } from '../../utils/errors'
import { formatDateTime, initials } from '../../utils/format'
import { outcomeMeta } from '../../utils/labels'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const courses = ref([])
const page = ref(1)
const pageSize = 10

const queries = reactive({
  content: [],
  totalElements: 0,
  totalPages: 0,
})

const summary = reactive({
  totalQueries: 0,
  queriesToday: 0,
  noResultQueries: 0,
})

const filters = reactive({
  search: '',
  courseId: null,
  outcome: '',
})

const hasFilters = computed(() => Boolean(filters.search || filters.courseId || filters.outcome))

onMounted(loadAll)

async function loadAll() {
  loading.value = true
  error.value = ''
  try {
    const [dashboard, courseData] = await Promise.all([
      adminApi.getDashboard(),
      catalogApi.getCourses(),
    ])
    summary.totalQueries = dashboard.totalQueries
    summary.queriesToday = dashboard.queriesToday
    summary.noResultQueries = dashboard.noResultQueries
    courses.value = courseData
    await loadQueries()
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load query activity.')
  } finally {
    loading.value = false
  }
}

async function loadQueries() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value - 1, size: pageSize }
    if (filters.search.trim()) params.search = filters.search.trim()
    if (filters.courseId) params.courseId = filters.courseId
    if (filters.outcome) params.outcome = filters.outcome
    const data = await adminApi.getQueries(params)
    Object.assign(queries, data)
    if (page.value > 1 && data.content.length === 0 && data.totalElements > 0) {
      page.value -= 1
      await loadQueries()
    }
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load query activity.')
    ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  page.value = 1
  loadQueries()
}

function resetFilters() {
  filters.search = ''
  filters.courseId = null
  filters.outcome = ''
  page.value = 1
  loadQueries()
}
</script>

<style scoped>
.query-stats {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin-bottom: 22px;
}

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
  min-width: 240px;
}

.filter-select {
  width: 180px;
}

.student-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.student-avatar {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 35px;
  height: 35px;
  border-radius: 10px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 0.66rem;
  font-weight: 800;
}

.student-cell > div {
  min-width: 0;
}

.student-cell strong {
  display: block;
  color: var(--ink-800);
  font-size: 0.79rem;
  line-height: 1.35;
}

.student-cell span:not(.student-avatar) {
  display: block;
  margin-top: 2px;
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.63rem;
}

.question-cell strong {
  display: block;
  color: var(--ink-800);
  font-size: 0.82rem;
  line-height: 1.45;
  font-weight: 650;
  overflow-wrap: anywhere;
}

.faq-note {
  display: block;
  margin-top: 5px;
  color: var(--amber-deep);
  font-size: 0.68rem;
  line-height: 1.4;
}

.course-code {
  padding: 4px 7px;
  border-radius: 6px;
  background: var(--teal-soft);
  color: var(--teal-deep);
  font-family: var(--font-mono);
  font-size: 0.66rem;
  font-weight: 700;
}

.count-pill {
  display: inline-grid;
  place-items: center;
  min-width: 30px;
  height: 27px;
  padding: 0 7px;
  border-radius: 8px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.68rem;
  font-weight: 700;
}

.date-cell {
  color: var(--ink-600);
  font-size: 0.74rem;
}

.table-empty {
  border: 0;
  border-radius: 0;
}

.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.pagination-count {
  color: var(--ink-500);
  font-size: 0.73rem;
}

@media (max-width: 960px) {
  .query-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-query,
  .filter-select {
    width: 100%;
  }
}

@media (max-width: 620px) {
  .query-stats {
    grid-template-columns: 1fr;
  }
}
</style>
