<template>
  <div class="stat-card rise-in" :class="[`stat-card--${tone}`, `rise-in-delay-${delay}`]">
    <div class="stat-icon">
      <el-icon><component :is="icon" /></el-icon>
    </div>
    <div class="stat-copy">
      <span class="stat-label">{{ label }}</span>
      <strong class="stat-value">{{ value }}</strong>
      <span v-if="caption" class="stat-caption">{{ caption }}</span>
    </div>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  caption: { type: String, default: '' },
  icon: { type: [Object, Function], required: true },
  tone: { type: String, default: 'indigo' },
  delay: { type: Number, default: 0 },
})
</script>

<style scoped>
.stat-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 20px;
  border-radius: var(--radius);
  border: 1px solid rgba(216, 206, 187, 0.8);
  background: var(--surface);
  box-shadow: var(--shadow-sm);
  min-height: 126px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat-icon {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 13px;
  font-size: 21px;
  flex: 0 0 auto;
}

.stat-card--indigo .stat-icon {
  background: var(--indigo-soft);
  color: var(--indigo);
}

.stat-card--teal .stat-icon {
  background: var(--teal-soft);
  color: var(--teal);
}

.stat-card--amber .stat-icon {
  background: var(--amber-soft);
  color: var(--amber-deep);
}

.stat-card--red .stat-icon {
  background: var(--red-soft);
  color: var(--red);
}

.stat-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.stat-label {
  font-size: 0.73rem;
  line-height: 1.2;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-500);
}

.stat-value {
  margin-top: 4px;
  font-family: var(--font-display);
  font-size: 2.15rem;
  line-height: 1.05;
  color: var(--ink-950);
  font-weight: 600;
}

.stat-caption {
  margin-top: 6px;
  color: var(--ink-600);
  font-size: 0.8rem;
  line-height: 1.35;
}

@media (max-width: 480px) {
  .stat-card {
    min-height: 108px;
    padding: 16px;
  }

  .stat-value {
    font-size: 1.8rem;
  }
}
</style>
