<template>
  <span class="highlight-text">
    <template v-for="(part, index) in parts" :key="index">
      <mark v-if="part.match">{{ part.text }}</mark>
      <template v-else>{{ part.text }}</template>
    </template>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  text: { type: String, default: '' },
  terms: { type: Array, default: () => [] },
})

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

const parts = computed(() => {
  const text = props.text || ''
  const terms = Array.from(
    new Set(
      (props.terms || [])
        .map((term) => String(term || '').trim())
        .filter((term) => term.length > 0),
    ),
  ).sort((a, b) => b.length - a.length)

  if (text.length === 0) return []
  if (terms.length === 0) return [{ text, match: false }]

  const pattern = new RegExp(terms.map(escapeRegExp).join('|'), 'gi')
  const result = []
  let lastIndex = 0
  let match

  while ((match = pattern.exec(text)) !== null) {
    if (match.index > lastIndex) {
      result.push({ text: text.slice(lastIndex, match.index), match: false })
    }
    result.push({ text: match[0], match: true })
    lastIndex = match.index + match[0].length
    if (match[0].length === 0) pattern.lastIndex += 1
  }

  if (lastIndex < text.length) {
    result.push({ text: text.slice(lastIndex), match: false })
  }
  return result
})
</script>

<style scoped>
.highlight-text {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

mark {
  padding: 0 3px;
}
</style>
