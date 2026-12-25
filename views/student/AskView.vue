<template>
  <div class="page-shell ask-page">
    <div class="page-head">
      <div>
        <span class="eyebrow">Knowledge retrieval</span>
        <h1>Ask your course materials.</h1>
        <p>
          Use a full question or a few keywords. CourseLens searches the processed documents you
          can access and returns the passages that best match your words.
        </p>
      </div>
    </div>

    <div class="ask-grid">
      <section class="ask-card surface-card rise-in">
        <form @submit.prevent="runSearch">
          <label for="ask-question" class="ask-label">Your question</label>
          <el-input
            id="ask-question"
            v-model="question"
            type="textarea"
            :autosize="{ minRows: 4, maxRows: 8 }"
            maxlength="1000"
            show-word-limit
            placeholder="What are the main principles discussed in Chapter 2?"
            @keydown.ctrl.enter.prevent="runSearch"
          />

          <div class="ask-options">
            <div class="course-select-wrap">
              <span class="option-label">Search in</span>
              <el-select
                v-model="courseId"
                clearable
                placeholder="All courses"
                :loading="loadingCourses"
                class="course-select"
              >
                <el-option
                  v-for="course in courses"
                  :key="course.id"
                  :label="`${course.code} · ${course.title}`"
                  :value="course.id"
                />
              </el-select>
            </div>
            <el-button
              type="primary"
              size="large"
              native-type="submit"
              :loading="searching"
              class="ask-submit"
            >
              <el-icon v-if="!searching"><Search /></el-icon>
              <span>{{ searching ? 'Finding passages…' : 'Find cited passages' }}</span>
            </el-button>
          </div>
        </form>

        <el-alert
          v-if="error"
          class="ask-alert"
          type="error"
          :closable="false"
          show-icon
          :title="error"
        />

        <div class="suggestions">
          <div class="suggestions-head">
            <span class="source-label">Try an example</span>
            <span class="suggestions-hint">These search real demo materials.</span>
          </div>
          <div class="suggestion-list">
            <button
              v-for="suggestion in availableSuggestions"
              :key="suggestion.question"
              type="button"
              class="suggestion-chip"
              @click="applySuggestion(suggestion)"
            >
              <span class="suggestion-course">{{ suggestion.courseCode }}</span>
              <span>{{ suggestion.question }}</span>
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
        </div>
      </section>

      <aside class="ask-side">
        <section class="surface-card guide-card rise-in rise-in-delay-1">
          <span class="eyebrow">Grounded by design</span>
          <h2>How the answer appears</h2>
          <div class="guide-step">
            <span class="guide-number">01</span>
            <div>
              <strong>A matching curated FAQ comes first</strong>
              <p>If an instructor's FAQ strongly matches your question, its standard answer is shown above the passages.</p>
            </div>
          </div>
          <div class="guide-step">
            <span class="guide-number">02</span>
            <div>
              <strong>Passages are pulled from your materials</strong>
              <p>MySQL full-text search narrows the candidates. Relevance scoring compares term coverage, frequency, phrase matches and source metadata.</p>
            </div>
          </div>
          <div class="guide-step guide-step--last">
            <span class="guide-number">03</span>
            <div>
              <strong>Every result keeps its citation</strong>
              <p>You see the document, course, file and PDF page number, and can download the original source.</p>
            </div>
          </div>
        </section>

        <section class="notice-card rise-in rise-in-delay-2">
          <el-icon><CircleCheck /></el-icon>
          <div>
            <strong>No fabricated answers</strong>
            <p>
              CourseLens does not generate text. If nothing is sufficiently relevant, it says so
              instead of inventing an answer or citation.
            </p>
          </div>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, CircleCheck, Search } from '@element-plus/icons-vue'
import { catalogApi } from '../../api/catalog'
import { studentApi } from '../../api/student'
import { getErrorMessage } from '../../utils/errors'

const route = useRoute()
const router = useRouter()

const courses = ref([])
const question = ref('')
const courseId = ref(null)
const loadingCourses = ref(false)
const searching = ref(false)
const error = ref('')

const suggestions = [
  { courseCode: 'CS201', question: 'What is depth-first search?' },
  { courseCode: 'CS201', question: 'What are the assessment components?' },
  { courseCode: 'CS305', question: 'What is database normalization?' },
  { courseCode: 'CS305', question: 'What is a primary key?' },
  { courseCode: 'CS201', question: 'How does BFS differ from DFS?' },
]

const availableSuggestions = computed(() =>
  suggestions.filter((suggestion) => courses.value.some((course) => course.code === suggestion.courseCode)),
)

onMounted(async () => {
  await loadCourses()

  const queryQuestion = typeof route.query.q === 'string' ? route.query.q : ''
  const queryCourseId = Number(route.query.courseId)
  if (queryQuestion) {
    question.value = queryQuestion
  }
  if (Number.isFinite(queryCourseId) && queryCourseId > 0) {
    courseId.value = queryCourseId
  }

  if (queryQuestion && route.query.auto === '1') {
    await runSearch()
  }
})

async function loadCourses() {
  loadingCourses.value = true
  try {
    courses.value = await catalogApi.getCourses()
  } catch (requestError) {
    ElMessage.error(getErrorMessage(requestError, 'Could not load the course list.'))
  } finally {
    loadingCourses.value = false
  }
}

function applySuggestion(suggestion) {
  question.value = suggestion.question
  const course = courses.value.find((item) => item.code === suggestion.courseCode)
  if (course) courseId.value = course.id
  error.value = ''
}

async function runSearch() {
  if (searching.value) return
  const trimmed = question.value.trim()
  if (trimmed.length < 2) {
    ElMessage.warning('Enter at least two characters for your question.')
    return
  }

  searching.value = true
  error.value = ''
  try {
    const result = await studentApi.search({
      question: trimmed,
      courseId: courseId.value || null,
    })
    await router.push({ name: 'student-query', params: { id: result.id } })
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'The search could not be completed. Please try again.')
  } finally {
    searching.value = false
  }
}
</script>

<style scoped>
.ask-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(300px, 0.85fr);
  gap: 24px;
  align-items: start;
}

.ask-card {
  padding: 28px 30px;
}

.ask-label {
  display: block;
  margin-bottom: 10px;
  color: var(--ink-700);
  font-size: 0.76rem;
  font-weight: 750;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.ask-card :deep(.el-textarea__inner) {
  min-height: 132px;
  padding: 16px 18px;
  border-radius: 15px;
  font-family: var(--font-display);
  font-size: 1.2rem;
  line-height: 1.55;
  color: var(--ink-900);
}

.ask-card :deep(.el-input__count) {
  bottom: 8px;
  right: 14px;
  background: transparent;
  color: var(--ink-500);
  font-size: 0.69rem;
}

.ask-options {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.course-select-wrap {
  flex: 1;
  min-width: 220px;
}

.option-label {
  display: block;
  margin-bottom: 6px;
  color: var(--ink-500);
  font-size: 0.69rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.course-select {
  width: 100%;
}

.ask-submit {
  min-width: 200px;
  height: 44px;
}

.ask-alert {
  margin-top: 18px;
}

.suggestions {
  margin-top: 30px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}

.suggestions-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.suggestions-hint {
  color: var(--ink-500);
  font-size: 0.7rem;
}

.suggestion-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.suggestion-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border: 1px solid var(--line);
  border-radius: 11px;
  background: var(--surface-2);
  color: var(--ink-700);
  font-size: 0.78rem;
  font-weight: 600;
  cursor: pointer;
  transition: border-color 0.15s ease, background 0.15s ease, transform 0.15s ease;
}

.suggestion-chip:hover {
  border-color: var(--indigo);
  background: var(--indigo-soft);
  color: var(--indigo-deep);
  transform: translateY(-1px);
}

.suggestion-course {
  padding: 2px 6px;
  border-radius: 5px;
  background: var(--surface);
  color: var(--teal);
  font-family: var(--font-mono);
  font-size: 0.62rem;
  font-weight: 700;
}

.suggestion-chip .el-icon {
  font-size: 12px;
  color: var(--ink-400);
}

.ask-side {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.guide-card {
  padding: 25px;
}

.guide-card h2 {
  margin: 9px 0 20px;
  font-size: 1.55rem;
}

.guide-step {
  display: flex;
  gap: 12px;
  padding: 0 0 18px;
  margin-bottom: 18px;
  border-bottom: 1px solid var(--line);
}

.guide-step--last {
  margin-bottom: 0;
  padding-bottom: 0;
  border-bottom: 0;
}

.guide-number {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 31px;
  height: 31px;
  border-radius: 10px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.65rem;
  font-weight: 700;
}

.guide-step strong {
  display: block;
  color: var(--ink-850, var(--ink-900));
  font-size: 0.83rem;
  line-height: 1.4;
}

.guide-step p {
  margin: 5px 0 0;
  color: var(--ink-600);
  font-size: 0.77rem;
  line-height: 1.6;
}

.notice-card {
  display: flex;
  gap: 12px;
  padding: 19px;
  border-radius: var(--radius);
  background: var(--teal-soft);
  border: 1px solid rgba(20, 125, 122, 0.16);
  color: var(--teal-deep);
}

.notice-card > .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  font-size: 19px;
}

.notice-card strong {
  display: block;
  font-size: 0.83rem;
}

.notice-card p {
  margin: 5px 0 0;
  color: #426d69;
  font-size: 0.76rem;
  line-height: 1.6;
}

@media (max-width: 1000px) {
  .ask-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 650px) {
  .ask-card {
    padding: 22px 18px;
  }

  .ask-card :deep(.el-textarea__inner) {
    font-size: 1.06rem;
  }

  .ask-submit {
    width: 100%;
  }

  .suggestion-list {
    flex-direction: column;
  }

  .suggestion-chip {
    justify-content: space-between;
  }
}
</style>
