<script setup>
import { ArrowUpRight, CalendarDays, Clock3, Heart, MessageCircle } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import PhotoCredit from './PhotoCredit.vue'
import { FALLBACK_COVER, formatDate } from '../utils/blog'

defineProps({
  post: { type: Object, required: true }
})
const recoverImage = (event) => {
  const image = event.target
  if (image.getAttribute('src') === FALLBACK_COVER) return
  image.removeAttribute('srcset')
  image.src = FALLBACK_COVER
}
</script>

<template>
  <article v-reveal class="story-card glass">
    <RouterLink
      class="story-card-link"
      :to="{ name: 'article', params: { slug: post.slug } }"
      :aria-label="'阅读《' + post.title + '》'"
    >
      <div class="story-card-image">
        <img
          :src="post.image"
          :srcset="post.imageSrcset || undefined"
          sizes="(max-width: 640px) 100vw, (max-width: 960px) 50vw, 33vw"
          :alt="post.imageCredit?.caption || post.title"
          width="1280"
          height="960"
          loading="lazy"
          @error="recoverImage"
        />
        <span v-if="post.category" class="story-category glass">{{ post.category }}</span>
        <span class="story-image-arrow glass" aria-hidden="true"><ArrowUpRight :size="20" /></span>
      </div>
      <div class="story-card-body">
        <div class="story-meta">
          <time :datetime="post.date"><CalendarDays :size="14" />{{ formatDate(post.date) }}</time>
          <span><Clock3 :size="14" />{{ post.readTime }}</span>
        </div>
        <h3>{{ post.title }}</h3>
        <p>{{ post.excerpt }}</p>
      </div>
    </RouterLink>
    <footer class="story-footer">
      <span :aria-label="post.likeCount + ' 次点赞'"><Heart :size="15" />{{ post.likeCount }}</span>
      <span :aria-label="post.commentCount + ' 则留言'"><MessageCircle :size="15" />{{ post.commentCount }}</span>
      <PhotoCredit v-if="post.imageCredit" :photo="post.imageCredit" compact />
    </footer>
  </article>
</template>
