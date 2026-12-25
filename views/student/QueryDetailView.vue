<template>
  <div class="page-shell query-detail">
    <div class="detail-nav">
      <RouterLink to="/student/history" class="back-link">
        <el-icon><ArrowLeft /></el-icon>
        Back to history
      </RouterLink>
      <div class="detail-actions" v-if="query">
        <el-button @click="askAnother">
          <el-icon><ChatDotRound /></el-icon>
          <span>Ask another question</span>
        </el-button>
        <el-button type="danger" plain :loading="deleting" @click="deleteRecord">
          <el-icon><Delete /></el-icon>
          <span>Delete record</span>
        </el-button>
      </div>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error">
      <template #default>
        <el-button size="small" @click="loadQuery">Try again</el-button>
      </template>
    </el-alert>

    <div v-loading="loading" class="query-content">
      <template v-if="query">
        <section class="question-card rise-in">
          <div class="question-top">
            <div>
              <span class="eyebrow">Your question</span>
              <h1>{{ query.question }}</h1>
            </div>
            <StatusChip :label="outcomeMeta(query.outcome).label" :tone="outcomeMeta(query.outcome).tone" />
          </div>
          <div class="question-meta">
            <span v-if="query.courseCode"><el-icon><Collection /></el-icon>{{ query.courseCode }} · {{ query.courseTitle }}</span>
            <span><el-icon><Clock /></el-icon>{{ formatDateTime(query.createdAt) }}</span>
            <span><el-icon><Files /></el-icon>{{ query.resultCount }} {{ query.resultCount === 1 ? 'passage' : 'passages' }}</span>
            <span><el-icon><Timer /></el-icon>Retrieved in {{ query.durationMs }} ms</span>
          </div>
        </section>

        <section v-if="query.faqMatch" class="faq-match-card rise-in rise-in-delay-1">
          <div class="faq-match-head">
            <div class="faq-badge">
              <el-icon><ChatLineSquare /></el-icon>
              <span>Curated FAQ</span>
            </div>
            <div class="faq-match-meta">
              <span>{{ query.faqMatch.courseCode }} · {{ query.faqMatch.courseTitle }}</span>
              <span>{{ query.faqMatch.relevancePercent }}% question match</span>
            </div>
          </div>
          <h2>{{ query.faqMatch.question }}</h2>
          <div class="faq-answer">
            <HighlightText :text="query.faqMatch.answer" :terms="query.faqMatch.matchedTerms" />
          </div>
          <div class="faq-match-foot">
            <span class="faq-cite"><el-icon><Collection /></el-icon> Standard answer maintained for {{ query.faqMatch.courseCode }}</span>
            <div v-if="query.faqMatch.matchedTerms?.length" class="matched-terms">
              <span v-for="term in query.faqMatch.matchedTerms" :key="term" class="term-pill">{{ term }}</span>
            </div>
          </div>
        </section>

        <section v-if="query.outcome === 'NO_RESULTS'" class="no-results-card surface-card rise-in rise-in-delay-1">
          <div class="no-results-mark"><el-icon><Search /></el-icon></div>
          <span class="eyebrow">No sufficiently relevant material</span>
          <h2>Nothing in the available materials matched closely enough.</h2>
          <p>
            CourseLens did not find a passage or curated FAQ that supports an answer. It has not
            invented one. This query is still saved so you can revisit it or ask again with a
            different wording.
          </p>
          <div class="no-results-tips">
            <strong>Try this next</strong>
            <ul>
              <li>Use the specific terms from your lecture notes or chapter title.</li>
              <li>Remove the course filter to search across all active materials.</li>
              <li>Ask your instructor to upload a document covering the topic.</li>
            </ul>
          </div>
          <div class="btn-row">
            <el-button type="primary" @click="askAnother">Try a different wording</el-button>
            <el-button @click="router.push('/student/courses')">Browse courses</el-button>
          </div>
        </section>

        <section v-else class="passages-section rise-in rise-in-delay-2">
          <div class="section-title-row">
            <div>
              <span class="eyebrow">Evidence trail</span>
              <h2>Matching passages</h2>
            </div>
            <span class="hint">
              {{ query.passages.length }} {{ query.passages.length === 1 ? 'passage' : 'passages' }} stored with this query
            </span>
          </div>

          <el-alert
            v-if="!query.faqMatch"
            class="passage-note"
            type="info"
            :closable="false"
            show-icon
            title="No curated FAQ matched strongly, so these are direct passages from your course materials."
          />
          <el-alert
            v-else-if="query.outcome === 'FAQ_ONLY'"
            class="passage-note"
            type="info"
            :closable="false"
            show-icon
            title="A curated FAQ matched, but no supporting document passage contained enough of your search terms."
          />
          <el-alert
            v-else
            class="passage-note"
            type="success"
            :closable="false"
            show-icon
            title="The curated FAQ matched first; the passages below are the supporting material retrieved from the same course context."
          />

          <div v-if="query.passages.length === 0" class="empty-panel">
            <div class="empty-icon"><el-icon><Document /></el-icon></div>
            <h3>No supporting passages were returned</h3>
            <p>The answer above comes from a curated FAQ, not from extracted passage text.</p>
          </div>
          <div v-else class="passage-list">
            <PassageCard v-for="passage in query.passages" :key="passage.id || passage.rank" :passage="passage" />
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  ChatDotRound,
  ChatLineSquare,
  Clock,
  Collection,
  Delete,
  Document,
  Files,
  Search,
  Timer,
} from '@element-plus/icons-vue'
import PassageCard from '../../components/PassageCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import HighlightText from '../../components/HighlightText.vue'
import { studentApi } from '../../api/student'
import { getErrorMessage } from '../../utils/errors'
import { formatDateTime } from '../../utils/format'
import { outcomeMeta } from '../../utils/labels'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const deleting = ref(false)
const error = ref('')
const query = ref(null)

watch(
  () => route.params.id,
  () => loadQuery(),
  { immediate: true },
)

async function loadQuery() {
  loading.value = true
  error.value = ''
  try {
    query.value = await studentApi.getQuery(route.params.id)
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load this query.')
    query.value = null
  } finally {
    loading.value = false
  }
}

function askAnother() {
  router.push({ name: 'student-ask' })
}

async function deleteRecord() {
  if (!query.value) return
  try {
    await ElMessageBox.confirm(
      'This removes the query and its stored result snapshots from your history. It cannot be undone.',
      'Delete this query record?',
      { confirmButtonText: 'Delete record', cancelButtonText: 'Keep it', type: 'warning' },
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    await studentApi.deleteQuery(query.value.id)
    ElMessage.success('Query removed from your history.')
    router.replace('/student/history')
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not delete this query.'))
  } finally {
    deleting.value = false
  }
}
</script>

<style scoped>
.detail-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--ink-600);
  font-size: 0.82rem;
  font-weight: 650;
}

.back-link:hover {
  color: var(--indigo);
}

.detail-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.question-card {
  padding: 30px 32px;
  border-radius: var(--radius-lg);
  background:
    radial-gradient(circle at 95% 0%, rgba(20, 125, 122, 0.12), transparent 17rem),
    var(--surface);
  border: 1px solid var(--line);
  box-shadow: var(--shadow-sm);
}

.question-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.question-top h1 {
  margin: 10px 0 0;
  max-width: 840px;
  font-size: clamp(1.8rem, 3.3vw, 2.7rem);
  line-height: 1.18;
  color: var(--ink-950);
  overflow-wrap: anywhere;
}

.question-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 20px;
  margin-top: 20px;
  color: var(--ink-500);
  font-size: 0.73rem;
}

.question-meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.question-meta .el-icon {
  color: var(--teal);
  font-size: 13px;
}

.faq-match-card {
  margin-top: 20px;
  padding: 26px 30px;
  border-radius: var(--radius-lg);
  background: linear-gradient(160deg, #fbf1df, #f8e9cf);
  border: 1px solid rgba(200, 141, 50, 0.28);
  box-shadow: 0 10px 30px rgba(157, 112, 37, 0.08);
}

.faq-match-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.faq-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 10px;
  border-radius: 9px;
  background: var(--ink-900);
  color: #f8dfab;
  font-size: 0.66rem;
  font-weight: 800;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.faq-match-meta {
  color: var(--ink-600);
  font-size: 0.7rem;
  font-weight: 600;
}

.faq-match-meta span + span::before {
  content: '·';
  margin: 0 7px;
  color: var(--ink-400);
}

.faq-match-card h2 {
  margin: 18px 0 12px;
  font-size: 1.6rem;
  color: var(--ink-950);
}

.faq-answer {
  color: var(--ink-800);
  font-family: var(--font-display);
  font-size: 1.06rem;
  line-height: 1.75;
}

.faq-match-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(200, 141, 50, 0.25);
}

.faq-cite {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--ink-600);
  font-size: 0.72rem;
}

.matched-terms {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.term-pill {
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(255, 253, 248, 0.64);
  border: 1px solid rgba(157, 112, 37, 0.16);
  color: var(--amber-deep);
  font-family: var(--font-mono);
  font-size: 0.64rem;
}

.passages-section {
  margin-top: 30px;
}

.passages-section .section-title-row {
  margin-bottom: 14px;
}

.passages-section h2 {
  margin-top: 7px;
  font-size: 1.75rem;
}

.passage-note {
  margin-bottom: 16px;
}

.passage-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.no-results-card {
  margin-top: 20px;
  padding: 46px 36px;
  text-align: center;
}

.no-results-mark {
  width: 64px;
  height: 64px;
  margin: 0 auto 20px;
  display: grid;
  place-items: center;
  border-radius: 20px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 28px;
}

.no-results-card .eyebrow {
  justify-content: center;
}

.no-results-card h2 {
  margin: 14px auto 16px;
  max-width: 600px;
  font-size: 2rem;
  color: var(--ink-950);
}

.no-results-card > p {
  max-width: 620px;
  margin: 0 auto;
  color: var(--ink-600);
  line-height: 1.75;
}

.no-results-tips {
  max-width: 500px;
  margin: 24px auto 26px;
  padding: 18px 22px;
  border-radius: 14px;
  background: var(--surface-2);
  text-align: left;
}

.no-results-tips strong {
  color: var(--ink-800);
  font-size: 0.78rem;
  letter-spacing: 0.05em;
  text-transform: uppercase;
}

.no-results-tips ul {
  margin: 10px 0 0;
  padding-left: 20px;
  color: var(--ink-600);
  font-size: 0.83rem;
  line-height: 1.8;
}

@media (max-width: 760px) {
  .question-card {
    padding: 22px 18px;
  }

  .question-top {
    flex-direction: column;
  }

  .faq-match-card {
    padding: 22px 18px;
  }

  .no-results-card {
    padding: 30px 18px;
  }

  .detail-actions {
    width: 100%;
  }

  .detail-actions .el-button {
    flex: 1;
  }
}
</style>
