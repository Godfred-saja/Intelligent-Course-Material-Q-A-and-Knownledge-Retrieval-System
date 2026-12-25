<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Curated answers</span>
        <h1>FAQ oversight</h1>
        <p>Review and curate FAQs across every course. Standard answers are prioritised when they strongly match a student question, so keep them accurate and clearly written.</p>
      </div>
    </div>
    <FaqManager mode="admin" />
  </div>
</template>

<script setup>
import FaqManager from '../../components/FaqManager.vue'
// Administrators can manage FAQs for every course through the shared manager.
</script>
