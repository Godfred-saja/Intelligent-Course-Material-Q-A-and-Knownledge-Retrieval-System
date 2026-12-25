<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Your learning trail</span>
        <h1>My query history</h1>
        <p>
          Reopen earlier questions and the passages that were returned for them. This history is
          private to your account.
        </p>
      </div>
      <el-button type="primary" size="large" @click="router.push('/student/ask')">
        <el-icon><ChatDotRound /></el-icon>
        <span>Ask a new question</span>
      </el-button>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadHistory">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="history-wrap">
      <div v-if="history.content.length > 0" class="table-shell">
        <el-table :data="history.content" style="width: 100%">
          <el-table-column label="Question" min-width="350">
            <template #default="{ row }">
              <div class="question-cell">
                <RouterLink :to="`/student/queries/${row.id}`" class="question-link">
                  {{ row.question }}
                </RouterLink>
                <div class="question-sub">
                  <span v-if="row.faqMatched" class="faq-flag">
                    <el-icon><ChatLineSquare /></el-icon>
                    FAQ matched
                  </span>
                  <span v-else class="faq-flag faq-flag--muted">No FAQ match</span>
                  <span>{{ row.resultCount }} {{ row.resultCount === 1 ? 'passage' : 'passages' }}</span>
                  <span>{{ row.durationMs }} ms</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="Outcome" width="145">
            <template #default="{ row }">
              <StatusChip :label="outcomeMeta(row.outcome).label" :tone="outcomeMeta(row.outcome).tone" />
            </template>
          </el-table-column>
          <el-table-column label="Course" width="130">
            <template #default="{ row }">
              <span v-if="row.courseCode" class="course-code">{{ row.courseCode }}</span>
              <span v-else class="ink-soft">All courses</span>
            </template>
          </el-table-column>
          <el-table-column label="Asked" width="180">
            <template #default="{ row }">
              <span class="date-cell">{{ formatDateTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="Actions" width="155" fixed="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-button text size="small" type="primary" @click="openQuery(row)">
                  <el-icon><View /></el-icon>
                  Open
                </el-button>
                <el-button text size="small" type="danger" @click="removeQuery(row)">
                  <el-icon><Delete /></el-icon>
                  Delete
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-if="!loading && history.content.length === 0 && !error" class="empty-panel">
        <div class="empty-icon"><el-icon><Clock /></el-icon></div>
        <h3>No queries yet</h3>
        <p>Your questions and their cited passages will appear here as soon as you search your course materials.</p>
        <el-button type="primary" @click="router.push('/student/ask')">
          Ask your first question
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-if="history.totalElements > 0" class="history-foot">
        <span class="history-total">{{ history.totalElements }} {{ history.totalElements === 1 ? 'query' : 'queries' }} recorded</span>
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="history.totalElements"
          layout="prev, pager, next"
          background
          @current-change="loadHistory"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  ChatDotRound,
  ChatLineSquare,
  Clock,
  Delete,
  View,
} from '@element-plus/icons-vue'
import StatusChip from '../../components/StatusChip.vue'
import { studentApi } from '../../api/student'
import { getErrorMessage } from '../../utils/errors'
import { formatDateTime } from '../../utils/format'
import { outcomeMeta } from '../../utils/labels'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const page = ref(1)
const pageSize = 8
const history = reactive({
  content: [],
  totalElements: 0,
  totalPages: 0,
})

onMounted(loadHistory)

async function loadHistory() {
  loading.value = true
  error.value = ''
  try {
    const data = await studentApi.getHistory({ page: page.value - 1, size: pageSize })
    Object.assign(history, data)
    if (page.value > 1 && data.content.length === 0 && data.totalElements > 0) {
      page.value -= 1
      await loadHistory()
    }
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load your query history.')
  } finally {
    loading.value = false
  }
}

function openQuery(row) {
  router.push({ name: 'student-query', params: { id: row.id } })
}

async function removeQuery(row) {
  try {
    await ElMessageBox.confirm(
      'This removes the query and its stored result snapshots from your history. It cannot be undone.',
      'Delete this query record?',
      { confirmButtonText: 'Delete record', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }

  try {
    await studentApi.deleteQuery(row.id)
    ElMessage.success('Query removed from your history.')
    await loadHistory()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete this query.'))
  }
}
</script>

<style scoped>
.question-cell {
  min-width: 0;
}

.question-link {
  display: block;
  color: var(--ink-900);
  font-weight: 650;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.question-link:hover {
  color: var(--indigo);
}

.question-sub {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 7px;
  color: var(--ink-500);
  font-size: 0.68rem;
}

.faq-flag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--teal);
  font-weight: 650;
}

.faq-flag--muted {
  color: var(--ink-500);
  font-weight: 500;
}

.faq-flag .el-icon {
  font-size: 12px;
}

.course-code {
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.72rem;
  font-weight: 700;
}

.date-cell {
  color: var(--ink-600);
  font-size: 0.76rem;
}

.row-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px;
}

.row-actions .el-button {
  margin-left: 0;
}

.history-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.history-total {
  padding-left: 4px;
  color: var(--ink-500);
  font-size: 0.75rem;
}

.history-foot:deep(.el-pagination) {
  padding-top: 12px;
}
</style>
