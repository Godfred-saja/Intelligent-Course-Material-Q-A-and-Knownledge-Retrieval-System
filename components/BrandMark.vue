<template>
  <div class="brand" :class="{ 'brand--light': light, 'brand--compact': compact, 'brand--icon': iconOnly }">
    <span class="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 64 64" role="img">
        <circle cx="31" cy="30" r="13" fill="none" stroke="currentColor" stroke-width="4.5" />
        <path d="M40 40l11 11" stroke="var(--amber)" stroke-width="5.5" stroke-linecap="round" />
        <path d="M24 30h14M24 24h9" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" opacity=".75" />
      </svg>
    </span>
    <span v-if="!iconOnly" class="brand-copy">
      <span class="brand-name">CourseLens</span>
      <span v-if="!compact" class="brand-tag">Course knowledge, clearly cited</span>
    </span>
  </div>
</template>

<script setup>
defineProps({
  light: { type: Boolean, default: false },
  compact: { type: Boolean, default: false },
  iconOnly: { type: Boolean, default: false },
})
</script>

<style scoped>
.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: var(--ink-950);
}

.brand--light {
  color: #f8f3e6;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  flex: 0 0 auto;
  border-radius: 14px;
  background: linear-gradient(145deg, var(--ink-800), var(--teal));
  color: #f7f3e9;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.16);
}

.brand-mark svg {
  width: 31px;
  height: 31px;
}

.brand--light .brand-mark {
  background: rgba(255, 253, 246, 0.1);
  border: 1px solid rgba(255, 253, 246, 0.16);
  box-shadow: none;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.1;
}

.brand-name {
  font-family: var(--font-display);
  font-size: 1.5rem;
  font-weight: 600;
  letter-spacing: -0.02em;
}

.brand-tag {
  font-size: 0.68rem;
  letter-spacing: 0.07em;
  text-transform: uppercase;
  color: var(--ink-500);
  font-weight: 700;
}

.brand--light .brand-tag {
  color: rgba(248, 243, 230, 0.55);
}

.brand--compact .brand-name {
  font-size: 1.3rem;
}
</style>
