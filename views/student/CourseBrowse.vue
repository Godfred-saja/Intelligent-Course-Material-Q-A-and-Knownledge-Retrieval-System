<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Course catalogue</span>
        <h1>Browse your courses</h1>
        <p>Explore the courses that have been published for this workspace and open the materials and FAQs behind each one.</p>
      </div>
    </div>

    <div class="browse-toolbar">
      <el-input
        v-model="search"
        size="large"
        placeholder="Search by course code, title or instructor"
        :prefix-icon="Search"
        clearable
        class="browse-search"
      />
      <el-select v-model="categoryId" size="large" placeholder="All categories" clearable class="browse-category">
        <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
      </el-select>
    </div>

    <el-alert v-if="error" class="mb-2" type="error" :closable="false" show-icon :title="error" />

    <div v-loading="loading" class="course-grid">
      <RouterLink
        v-for="(course, index) in filteredCourses"
        :key="course.id"
        :to="`/student/courses/${course.id}`"
        class="course-card rise-in"
        :class="`rise-in-delay-${Math.min(index + 1, 3)}`"
      >
        <div class="course-card-top">
          <span class="category-pill">{{ course.categoryName }}</span>
          <span class="course-code">{{ course.code }}</span>
        </div>
        <h2>{{ course.title }}</h2>
        <p class="course-description">{{ truncate(course.description || 'No description has been added for this course yet.', 150) }}</p>

        <div class="course-instructor">
          <span class="instructor-icon"><el-icon><UserFilled /></el-icon></span>
          <span>{{ course.instructorName }}</span>
        </div>

        <div class="course-card-footer">
          <div class="course-counts">
            <span><el-icon><Files /></el-icon> {{ course.activeDocumentCount }} materials</span>
            <span><el-icon><ChatLineSquare /></el-icon> {{ course.activeFaqCount }} FAQs</span>
          </div>
          <span class="course-open"><el-icon><ArrowRight /></el-icon></span>
        </div>
      </RouterLink>
    </div>

    <div v-if="!loading && !error && filteredCourses.length === 0" class="empty-panel">
      <div class="empty-icon"><el-icon><Reading /></el-icon></div>
      <h3>No courses match those filters</h3>
      <p>Try a different keyword or clear the category filter. New courses appear here as soon as an administrator publishes them.</p>
      <el-button @click="clearFilters">Clear filters</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowRight, ChatLineSquare, Files, Reading, Search, UserFilled } from '@element-plus/icons-vue'
import { catalogApi } from '../../api/catalog'
import { getErrorMessage } from '../../utils/errors'
import { truncate } from '../../utils/format'

const loading = ref(false)
const error = ref('')
const courses = ref([])
const categories = ref([])
const search = ref('')
const categoryId = ref(null)

const filteredCourses = computed(() => {
  const term = search.value.trim().toLowerCase()
  return courses.value.filter((course) => {
    const matchesCategory = !categoryId.value || course.categoryId === categoryId.value
    const haystack = `${course.code} ${course.title} ${course.instructorName} ${course.categoryName} ${course.description || ''}`.toLowerCase()
    return matchesCategory && (!term || haystack.includes(term))
  })
})

onMounted(loadCatalogue)

async function loadCatalogue() {
  loading.value = true
  error.value = ''
  try {
    const [courseData, categoryData] = await Promise.all([
      catalogApi.getCourses(),
      catalogApi.getCategories(),
    ])
    courses.value = courseData
    categories.value = categoryData
  } catch (requestError) {
    error.value = getErrorMessage(requestError, 'Could not load the course catalogue.')
    ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
}

function clearFilters() {
  search.value = ''
  categoryId.value = null
}
</script>

<style scoped>
.browse-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.browse-search {
  flex: 1;
  min-width: 280px;
}

.browse-category {
  width: 230px;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
  min-height: 180px;
}

.course-card {
  display: flex;
  flex-direction: column;
  min-height: 292px;
  padding: 24px;
  border-radius: var(--radius-lg);
  border: 1px solid rgba(216, 206, 187, 0.82);
  background:
    linear-gradient(160deg, rgba(255, 253, 248, 0.98), rgba(251, 248, 240, 0.97));
  color: inherit;
  box-shadow: var(--shadow-sm);
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.course-card:hover {
  transform: translateY(-4px);
  border-color: rgba(44, 62, 136, 0.32);
  box-shadow: var(--shadow-md);
  color: inherit;
}

.course-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 19px;
}

.category-pill {
  display: inline-flex;
  padding: 5px 9px;
  border-radius: 8px;
  background: var(--teal-soft);
  color: var(--teal-deep);
  font-size: 0.64rem;
  font-weight: 750;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.course-code {
  font-family: var(--font-mono);
  font-size: 0.71rem;
  font-weight: 700;
  color: var(--ink-500);
}

.course-card h2 {
  margin: 0 0 12px;
  font-size: 1.55rem;
  line-height: 1.18;
  color: var(--ink-950);
}

.course-description {
  flex: 1;
  margin-bottom: 18px;
  color: var(--ink-600);
  font-size: 0.88rem;
  line-height: 1.65;
}

.course-instructor {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--ink-700);
  font-size: 0.78rem;
  font-weight: 600;
}

.instructor-icon {
  display: grid;
  place-items: center;
  width: 25px;
  height: 25px;
  border-radius: 8px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-size: 12px;
}

.course-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 18px;
  padding-top: 15px;
  border-top: 1px solid var(--line);
}

.course-counts {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--ink-500);
  font-size: 0.69rem;
}

.course-counts span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.course-counts .el-icon {
  font-size: 12px;
  color: var(--teal);
}

.course-open {
  display: grid;
  place-items: center;
  width: 31px;
  height: 31px;
  border-radius: 10px;
  background: var(--ink-950);
  color: #f3cc83;
  font-size: 14px;
  transition: transform 0.18s ease, background 0.18s ease;
}

.course-card:hover .course-open {
  transform: translateX(2px);
  background: var(--teal);
  color: #fff8e9;
}

@media (max-width: 1120px) {
  .course-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .course-grid {
    grid-template-columns: 1fr;
  }

  .browse-category {
    width: 100%;
  }

  .course-card {
    min-height: 0;
  }
}
</style>
