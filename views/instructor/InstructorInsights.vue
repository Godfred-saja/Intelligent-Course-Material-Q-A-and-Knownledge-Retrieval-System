<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Common questions</span>
        <h1>Query insights</h1>
        <p>
          See which questions students are asking in your courses and where the library did not
          have a close enough match. Only aggregate questions are shown — no names or individual
          histories.
        </p>
      </div>
      <div class="btn-row">
        <el-button @click="router.push('/instructor/faqs')">
          <el-icon><ChatLineSquare /></el-icon>
          <span>Manage FAQs</span>
        </el-button>
        <el-button type="primary" @click="router.push('/instructor/upload')">
          <el-icon><UploadFilled /></el-icon>
          <span>Upload material</span>
        </el-button>
      </div>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadInsights">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="insights-wrap">
      <section class="stats-grid insights-stats">
        <StatCard label="Queries in my courses" :value="insights.totalQueries" caption="All recorded student searches" :icon="ChatDotRound" tone="indigo" :delay="1" />
        <StatCard label="Unique questions" :value="insights.uniqueQuestions" caption="Distinct question text recorded" :icon="TrendCharts" tone="teal" :delay="2" />
        <StatCard label="No-result queries" :value="insights.noResultQueries" caption="Questions with no sufficiently relevant match" :icon="WarningFilled" tone="amber" :delay="3" />
      </section>

      <el-alert
        v-if="insights.noResultQueries > 0"
        class="no-results-hint"
        type="warning"
        :closable="false"
        show-icon
        title="Some questions returned no sufficiently relevant material."
        description="A clearly written FAQ or a new upload on that topic may help — and students will still see an honest no-result message until it does."
      >
        <template #default>
          <div class="btn-row">
            <el-button size="small" @click="router.push('/instructor/faqs')">Write a course FAQ</el-button>
            <el-button size="small" type="primary" plain @click="router.push('/instructor/upload')">Upload a document</el-button>
          </div>
        </template>
      </el-alert>

      <section class="surface-card questions-card">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">Last 30 days</span>
            <h2>Common questions</h2>
          </div>
          <span class="hint">Aggregated for your assigned courses only</span>
        </div>

        <div v-if="insights.topQuestions.length === 0" class="empty-panel">
          <div class="empty-icon"><el-icon><ChatDotRound /></el-icon></div>
          <h3>No student questions yet</h3>
          <p>When students ask questions in one of your courses, normalised question patterns will be grouped here.</p>
        </div>

        <div v-else class="table-shell inner-table">
          <el-table :data="insights.topQuestions" style="width: 100%">
            <el-table-column label="#" width="55" align="center">
              <template #default="{ $index }">
                <span class="rank-number">{{ String($index + 1).padStart(2, '0') }}</span>
              </template>
            </el-table-column>
            <el-table-column label="Question" min-width="330">
              <template #default="{ row }">
                <strong class="question-text">{{ row.question }}</strong>
              </template>
            </el-table-column>
            <el-table-column label="Course" width="110">
              <template #default="{ row }">
                <span class="course-code">{{ row.courseCode || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="Asked" width="95" align="center">
              <template #default="{ row }">
                <span class="count-pill">{{ row.count }}</span>
              </template>
            </el-table-column>
            <el-table-column label="No result" width="110" align="center">
              <template #default="{ row }">
                <span v-if="row.noResultCount > 0" class="chip chip--amber">{{ row.noResultCount }}</span>
                <span v-else class="ink-soft">—</span>
              </template>
            </el-table-column>
            <el-table-column label="Last asked" width="170">
              <template #default="{ row }">
                <span class="date-cell">{{ formatDateTime(row.lastAskedAt) }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <p class="privacy-note">
        Privacy note: student query histories are private to each student. This page shows grouped
        questions for courses you teach and never lists a student's identity or full history.
      </p>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ChatDotRound,
  ChatLineSquare,
  TrendCharts,
  UploadFilled,
  WarningFilled,
} from '@element-plus/icons-vue'
import StatCard from '../../components/StatCard.vue'
import { instructorApi } from '../../api/instructor'
import { getErrorMessage } from '../../utils/errors'
import { formatDateTime } from '../../utils/format'

const router = useRouter()
const loading = ref(false)
const error = ref('')

const insights = reactive({
  totalQueries: 0,
  noResultQueries: 0,
  uniqueQuestions: 0,
  topQuestions: [],
})

onMounted(loadInsights)

async function loadInsights() {
  loading.value = true
  error.value = ''
  try {
    Object.assign(insights, await instructorApi.getInsights())
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load query insights.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.insights-stats {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin-bottom: 22px;
}

.no-results-hint {
  margin-bottom: 22px;
}

.questions-card {
  padding: 26px 28px;
}

.questions-card .section-title-row {
  margin-bottom: 16px;
}

.questions-card h2 {
  margin-top: 7px;
  font-size: 1.65rem;
}

.inner-table {
  border-radius: var(--radius);
  box-shadow: none;
}

.rank-number {
  color: var(--ink-500);
  font-family: var(--font-mono);
  font-size: 0.68rem;
  font-weight: 700;
}

.question-text {
  color: var(--ink-800);
  font-size: 0.86rem;
  line-height: 1.5;
  font-weight: 650;
  overflow-wrap: anywhere;
}

.course-code {
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
}

.count-pill {
  display: inline-grid;
  place-items: center;
  min-width: 30px;
  height: 28px;
  padding: 0 8px;
  border-radius: 9px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 700;
}

.date-cell {
  color: var(--ink-600);
  font-size: 0.75rem;
}

.privacy-note {
  margin: 18px 2px 0;
  color: var(--ink-500);
  font-size: 0.71rem;
  line-height: 1.65;
}

@media (max-width: 980px) {
  .insights-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .questions-card {
    padding: 20px 16px;
  }

  .insights-stats {
    grid-template-columns: 1fr;
  }
}
</style>
