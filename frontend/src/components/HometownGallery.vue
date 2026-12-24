<script setup>
import { computed, ref } from 'vue'
import { ArrowLeft, ArrowRight, ArrowUpRight, Maximize2, X } from 'lucide-vue-next'
import { photographs } from '../data/photographs'
import PhotoCredit from './PhotoCredit.vue'

const photos = [photographs.town, photographs.river, photographs.village, photographs.street, photographs.fields]
const previews = photos.slice(0, 2)
const viewer = ref(null)
const selected = ref(0)
const current = computed(() => photos[selected.value])
const show = (index) => {
  selected.value = index
  viewer.value.showModal()
}
const step = (direction) => {
  selected.value = (selected.value + direction + photos.length) % photos.length
}
</script>

<template>
  <section class="hometown-gallery container-wide" aria-labelledby="gallery-title">
    <div class="section-heading">
      <h2 id="gallery-title">家乡影像</h2>
      <span class="eyebrow">In photographs</span>
      <button class="index-link" type="button" @click="show(0)">
        浏览全部 {{ photos.length }} 张<ArrowUpRight :size="16" />
      </button>
    </div>
    <div class="gallery-grid">
      <figure v-for="(photo, index) in previews" :key="photo.image" v-reveal>
        <button type="button" class="gallery-frame photo-frame" :aria-label="'放大查看' + photo.caption" @click="show(index)">
          <img :src="photo.image" :srcset="photo.srcset" sizes="(max-width: 760px) 90vw, 50vw" :alt="photo.caption" loading="lazy" />
          <Maximize2 :size="20" />
        </button>
        <figcaption>
          <span>{{ photo.caption }}</span>
          <PhotoCredit :photo="photo" compact />
        </figcaption>
      </figure>
    </div>
    <dialog
      ref="viewer"
      class="gallery-viewer"
      aria-label="家乡影像大图"
      @click.self="viewer.close()"
      @keydown.left.prevent="step(-1)"
      @keydown.right.prevent="step(1)"
    >
      <button class="icon-button viewer-close" type="button" aria-label="关闭大图" @click="viewer.close()"><X :size="22" /></button>
      <img :src="current.image" :alt="current.caption" loading="lazy" />
      <div class="viewer-tools">
        <button class="icon-button" type="button" aria-label="上一张照片" @click="step(-1)"><ArrowLeft :size="20" /></button>
        <div aria-live="polite">
          <span class="viewer-count">{{ selected + 1 }} / {{ photos.length }}</span>
          <PhotoCredit :photo="current" />
        </div>
        <button class="icon-button" type="button" aria-label="下一张照片" @click="step(1)"><ArrowRight :size="20" /></button>
      </div>
    </dialog>
  </section>
</template>
