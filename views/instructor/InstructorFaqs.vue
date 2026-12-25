<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <span class="eyebrow">Curated answers</span>
        <h1>Course FAQs</h1>
        <p>
          Maintain the standard answers students should see first. An FAQ is prioritised when its
          question and keywords closely match a student's query.
        </p>
      </div>
    </div>
    <FaqManager mode="instructor" />
  </div>
</template>

<script setup>
import FaqManager from '../../components/FaqManager.vue'
// This page composes the shared FAQ manager in instructor mode.
</script>
