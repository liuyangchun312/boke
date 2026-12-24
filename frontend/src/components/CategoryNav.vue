<script setup>
import { onMounted, onUpdated, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'

defineProps({ categories: { type: Array, required: true } })
const route = useRoute()
const strip = ref(null)
const destination = (category) => ({
  name: route.name,
  query: { ...route.query, category: category || undefined },
  hash: route.name === 'home' && !category ? '#story-index' : ''
})

// Revealing the selected link must not move the page away from the router's scroll target.
const revealCategory = () => {
  const list = strip.value
  const active = list.querySelector('[aria-current="true"]')
  if (!active) return
  const { left, right } = active.getBoundingClientRect()
  const bounds = list.getBoundingClientRect()
  if (left < bounds.left || right > bounds.right) {
    list.scrollLeft += (left + right - bounds.left - bounds.right) / 2
  }
}
onMounted(revealCategory)
onUpdated(revealCategory)
</script>

<template>
  <nav ref="strip" class="category-list">
    <RouterLink
      v-for="category in ['', ...categories]"
      :key="category"
      :aria-current="(route.query.category || '') === category ? 'true' : 'false'"
      :to="destination(category)"
    >{{ category || '全部手记' }}</RouterLink>
  </nav>
</template>
