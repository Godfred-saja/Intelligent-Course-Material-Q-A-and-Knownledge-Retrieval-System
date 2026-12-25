<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Teaching workspace</span>
        <h1>Search my library</h1>
        <p>
          Test the retrieval experience against your own courses. This searches only materials in
          courses assigned to you and does not add a student query to anyone's history.
        </p>
      </div>
    </div>

    <section class="surface-card search-panel rise-in">
      <form class="search-form" @submit.prevent="search">
        <div class="search-input">
          <label for="instructor-search-question" class="field-label">Question or keywords</label>
          <el-input
            id="instructor-search-question"
            v-model="question"
            size="large"
            maxlength="1000"
            placeholder="What is database normalization?"
            :prefix-icon="Search"
            clearable
            @keyup.enter="search"
          />
        </div>
        <div class="search-course">
          <label class="field-label">Course</label>
          <el-select v-model="courseId" size="large" placeholder="All my courses" clearable>
            <el-option v-for="course in courses" :key="course.id" :label="`${course.code} · ${course.title}`" :value="course.id" />
          </el-select>
        </div>
        <el-button type="primary" size="large" native-type="submit" :loading="searching" class="search-button">
          <span>{{ searching ? 'Searching…' : 'Search' }}</span>
        </el-button>
      </form>
      <p class="search-hint">
        Instructor search uses the same FAQ priority, FULLTEXT candidate retrieval and relevance
        ranking as the student workflow. It is a quick way to test whether a topic is covered.
      </p>
    </section>

    <el-alert v-if="error" class="mt-2" type="error" :closable="false" show-icon :title="error" />

    <div v-if="result" class="search-results rise-in">
      <div class="result-summary">
        <div>
          <span class="eyebrow">Search result</span>
          <h2>{{ result.question }}</h2>
        </div>
        <StatusChip :label="outcomeMeta(result.outcome).label" :tone="outcomeMeta(result.outcome).tone" />
      </div>

      <section v-if="result.faqMatch" class="faq-match-card">
        <div class="faq-head">
          <span class="faq-badge"><el-icon><ChatLineSquare /></el-icon>Curated FAQ</span>
          <span class="faq-course">{{ result.faqMatch.courseCode }} · {{ result.faqMatch.relevancePercent }}% match</span>
        </div>
        <h3>{{ result.faqMatch.question }}</h3>
        <div class="faq-answer">
          <HighlightText :text="result.faqMatch.answer" :terms="result.faqMatch.matchedTerms" />
        </div>
      </section>

      <section v-if="result.passages.length > 0" class="result-passages">
        <div class="section-title-row">
          <div>
            <span class="eyebrow">Evidence trail</span>
            <h2>Matching passages</h2>
          </div>
          <span class="hint">{{ result.passages.length }} returned</span>
        </div>
        <div class="passage-list">
          <PassageCard v-for="passage in result.passages" :key="passage.chunkId || passage.rank" :passage="passage" />
        </div>
      </section>

      <section v-else class="empty-panel no-passages">
        <div class="empty-icon"><el-icon><Document /></el-icon></div>
        <h3>{{ result.faqMatch ? 'Only the FAQ matched' : 'No sufficiently relevant material found' }}</h3>
        <p v-if="result.faqMatch">
          The curated FAQ is relevant, but no stored passage in your courses contained enough of the
          question terms. Supporting document passages will appear here after you upload more material.
        </p>
        <p v-else>
          Try broader words, check another course, or upload a document that covers this topic. No
          answer is fabricated when evidence is missing.
        </p>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatLineSquare, Document, Search } from '@element-plus/icons-vue'
import HighlightText from '../../components/HighlightText.vue'
import PassageCard from '../../components/PassageCard.vue'
import StatusChip from '../../components/StatusChip.vue'
import { instructorApi } from '../../api/instructor'
import { getErrorMessage } from '../../utils/errors'
import { outcomeMeta } from '../../utils/labels'

const courses = ref([])
const question = ref('')
const courseId = ref(null)
const searching = ref(false)
const error = ref('')
const result = ref(null)

onMounted(async () => {
  try {
    courses.value = await instructorApi.getCourses()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not load your courses.'))
  }
})

async function search() {
  if (searching.value) return
  const trimmed = question.value.trim()
  if (trimmed.length < 2) {
    ElMessage.warning('Enter at least two characters to search.')
    return
  }
  searching.value = true
  error.value = ''
  try {
    result.value = await instructorApi.searchMaterials({
      question: trimmed,
      courseId: courseId.value || null,
    })
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'The search could not be completed.')
    result.value = null
  } finally {
    searching.value = false
  }
}
</script>

<style scoped>
.search-panel {
  padding: 26px 28px;
}

.search-form {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 250px auto;
  gap: 14px;
  align-items: end;
}

.field-label {
  display: block;
  margin-bottom: 7px;
  color: var(--ink-700);
  font-size: 0.72rem;
  font-weight: 750;
  letter-spacing: 0.07em;
  text-transform: uppercase;
}

.search-course {
  min-width: 0;
}

.search-button {
  height: 40px;
  min-width: 130px;
}

.search-hint {
  margin: 17px 0 0;
  padding-top: 14px;
  border-top: 1px solid var(--line);
  color: var(--ink-500);
  font-size: 0.73rem;
  line-height: 1.6;
}

.search-results {
  margin-top: 28px;
}

.result-summary {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.result-summary h2 {
  margin: 8px 0 0;
  color: var(--ink-950);
  font-size: clamp(1.7rem, 3vw, 2.3rem);
  line-height: 1.2;
  overflow-wrap: anywhere;
}

.faq-match-card {
  padding: 24px 28px;
  margin-bottom: 22px;
  border-radius: var(--radius-lg);
  background: linear-gradient(160deg, #fbf1df, #f8e9cf);
  border: 1px solid rgba(200, 141, 50, 0.28);
}

.faq-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.faq-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border-radius: 9px;
  background: var(--ink-900);
  color: #f8dfab;
  font-size: 0.64rem;
  font-weight: 800;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.faq-course {
  color: var(--ink-600);
  font-size: 0.71rem;
  font-weight: 600;
}

.faq-match-card h3 {
  margin: 17px 0 11px;
  color: var(--ink-950);
  font-size: 1.45rem;
}

.faq-answer {
  color: var(--ink-800);
  font-family: var(--font-display);
  font-size: 1.02rem;
  line-height: 1.75;
}

.result-passages .section-title-row {
  margin-bottom: 14px;
}

.result-passages h2 {
  margin-top: 7px;
  font-size: 1.65rem;
}

.passage-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.no-passages {
  margin-top: 10px;
}

@media (max-width: 900px) {
  .search-form {
    grid-template-columns: 1fr 1fr;
  }

  .search-input {
    grid-column: 1 / -1;
  }

  .search-button {
    width: 100%;
  }
}

@media (max-width: 600px) {
  .search-panel {
    padding: 20px 16px;
  }

  .search-form {
    grid-template-columns: 1fr;
  }

  .search-input {
    grid-column: auto;
  }

  .faq-match-card {
    padding: 20px 16px;
  }
}
</style>
