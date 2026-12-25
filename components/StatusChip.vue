<template>
  <span class="chip" :class="`chip--${tone}`">
    <span class="chip-dot" aria-hidden="true"></span>
    {{ label }}
  </span>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  tone: { type: String, default: 'muted' },
})
</script>

<style scoped>
.chip-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
  opacity: 0.85;
}
</style>
