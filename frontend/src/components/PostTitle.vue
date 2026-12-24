<script setup>
defineProps({ title: { type: String, required: true } })
</script>

<template>
  <!-- Keep a short subtitle together when the full title needs a second line. -->
  <span v-for="(part, index) in title.split(/(?<=：)/)" :key="index" class="title-phrase">{{ part }}</span>
</template>

<style scoped>
.title-phrase { display: inline-block; max-width: 100%; text-wrap: balance; vertical-align: top; }
</style>
