<template>
  <article class="passage-card">
    <div class="passage-head">
      <span class="passage-rank">{{ String(passage.rank).padStart(2, '0') }}</span>
      <div class="passage-source">
        <div class="source-line">
          <span class="source-label">{{ passage.courseCode }} · {{ passage.courseTitle }}</span>
          <span class="source-separator">/</span>
          <span class="source-label">{{ pageLabel(passage.pageNumber) }}</span>
        </div>
        <h3>{{ passage.documentTitle }}</h3>
        <div class="passage-file">
          <el-icon><Document /></el-icon>
          {{ passage.fileName }}
          <span class="dot">·</span>
          Passage {{ passage.chunkIndex }}
        </div>
      </div>
      <div class="passage-score">
        <strong>{{ passage.relevancePercent }}%</strong>
        <span>{{ relevanceText(passage.relevanceLabel) }}</span>
      </div>
    </div>

    <div class="passage-body">
      <HighlightText :text="passage.snippet" :terms="passage.matchedTerms" />
    </div>

    <div class="passage-foot">
      <div v-if="passage.matchedTerms?.length" class="matched-terms">
        <span class="matched-label">Matched terms</span>
        <span v-for="term in passage.matchedTerms" :key="term" class="term-pill">{{ term }}</span>
      </div>
      <div class="passage-actions">
        <el-button
          v-if="passage.documentId"
          size="small"
          plain
          :loading="downloading"
          @click="downloadSource"
        >
          <el-icon><Download /></el-icon>
          <span>Download source</span>
        </el-button>
        <span v-else class="source-missing">Source file removed</span>
      </div>
    </div>
  </article>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Download } from '@element-plus/icons-vue'
import HighlightText from './HighlightText.vue'
import { documentsApi } from '../api/documents'
import { pageLabel } from '../utils/format'
import { getErrorMessage } from '../utils/errors'

const props = defineProps({
  passage: { type: Object, required: true },
})

const downloading = ref(false)

function relevanceText(label) {
  if (label === 'strong') return 'Strong match'
  if (label === 'good') return 'Good match'
  if (label === 'partial') return 'Partial match'
  return 'Match'
}

async function downloadSource() {
  if (!props.passage.documentId || downloading.value) return
  downloading.value = true
  try {
    await documentsApi.download(props.passage.documentId, props.passage.fileName)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, 'Could not download the source file.'))
  } finally {
    downloading.value = false
  }
}
</script>

<style scoped>
.passage-card {
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  transition: box-shadow 0.18s ease, transform 0.18s ease;
}

.passage-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.passage-head {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 22px 24px 18px;
}

.passage-rank {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: var(--indigo-soft);
  color: var(--indigo);
  font-family: var(--font-mono);
  font-size: 0.82rem;
  font-weight: 700;
}

.passage-source {
  flex: 1;
  min-width: 0;
}

.source-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
}

.source-line .source-label {
  font-size: 0.63rem;
}

.source-separator {
  color: var(--line-strong);
}

.passage-source h3 {
  margin: 6px 0 5px;
  font-size: 1.14rem;
  line-height: 1.3;
  color: var(--ink-950);
  overflow-wrap: anywhere;
}

.passage-file {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px;
  color: var(--ink-500);
  font-size: 0.74rem;
  line-height: 1.4;
}

.passage-file .el-icon {
  font-size: 13px;
}

.passage-file .dot {
  opacity: 0.5;
}

.passage-score {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  flex: 0 0 auto;
  min-width: 72px;
}

.passage-score strong {
  font-family: var(--font-display);
  font-size: 1.55rem;
  line-height: 1;
  color: var(--teal-deep);
}

.passage-score span {
  color: var(--ink-500);
  font-size: 0.67rem;
  font-weight: 650;
  white-space: nowrap;
}

.passage-body {
  margin: 0 24px;
  padding: 18px 20px;
  border-left: 3px solid var(--amber);
  border-radius: 0 13px 13px 0;
  background: var(--surface-2);
  color: var(--ink-800);
  font-family: var(--font-display);
  font-size: 1.01rem;
  line-height: 1.72;
}

.passage-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 16px 24px 20px;
}

.matched-terms {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.matched-label {
  margin-right: 2px;
  color: var(--ink-500);
  font-size: 0.67rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.term-pill {
  padding: 3px 8px;
  border-radius: 999px;
  background: var(--teal-soft);
  color: var(--teal-deep);
  font-family: var(--font-mono);
  font-size: 0.66rem;
}

.source-missing {
  color: var(--ink-500);
  font-size: 0.72rem;
  font-style: italic;
}

@media (max-width: 700px) {
  .passage-head {
    padding: 18px 18px 14px;
    gap: 12px;
  }

  .passage-score {
    min-width: 58px;
  }

  .passage-score strong {
    font-size: 1.3rem;
  }

  .passage-score span {
    display: none;
  }

  .passage-body {
    margin: 0 18px;
    padding: 15px;
    font-size: 0.96rem;
  }

  .passage-foot {
    padding: 14px 18px 18px;
  }
}
</style>
