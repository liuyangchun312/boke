<script setup>
import { ArrowRight, Heart, MessageCircle } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import PhotoCredit from './PhotoCredit.vue'
import PostTitle from './PostTitle.vue'
import { FALLBACK_COVER, formatDate } from '../utils/blog'

defineProps({
  post: { type: Object, required: true },
  featured: Boolean,
  list: Boolean
})
const recoverImage = (event) => {
  const image = event.target
  if (image.getAttribute('src') === FALLBACK_COVER) return
  image.removeAttribute('srcset')
  image.src = FALLBACK_COVER
}
</script>

<template>
  <article v-reveal class="story-card" :class="{ 'is-featured': featured }">
    <RouterLink
      class="story-card-link"
      :to="{ name: 'article', params: { slug: post.slug } }"
      :aria-label="'阅读《' + post.title + '》'"
    >
      <div class="story-card-image photo-frame">
        <img
          :src="post.image"
          :srcset="post.imageSrcset || undefined"
          :sizes="list ? '26vw' : '(max-width: 760px) 90vw, 50vw'"
          :alt="post.imageCredit?.caption || post.title"
          width="1280"
          height="960"
          :loading="featured ? 'eager' : 'lazy'"
          @error="recoverImage"
        />
      </div>
      <div class="story-card-body">
        <div class="story-meta">
          <span v-if="post.category" class="story-category">{{ post.category }}</span>
          <time :datetime="post.date">{{ formatDate(post.date) }}</time>
          <span>{{ post.readTime }}阅读</span>
        </div>
        <h3><PostTitle :title="post.title" /></h3>
        <p>{{ post.excerpt }}</p>
        <span v-if="featured" class="read-on">阅读全文<ArrowRight :size="17" /></span>
      </div>
    </RouterLink>
    <footer class="story-footer">
      <span :aria-label="post.likeCount + ' 次点赞'"><Heart :size="15" />{{ post.likeCount }}</span>
      <span :aria-label="post.commentCount + ' 则留言'"><MessageCircle :size="15" />{{ post.commentCount }}</span>
      <PhotoCredit v-if="post.imageCredit" :photo="post.imageCredit" compact />
    </footer>
  </article>
</template>
