<script setup>
import { computed, ref } from 'vue'
import { ArrowDown, ArrowLeft, ArrowRight, MapPin } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import { photographs } from '../data/photographs'
import PhotoCredit from './PhotoCredit.vue'

const scenes = [
  { ...photographs.river, srcset: photographs.river.srcset + ', /photos/taihe-river-1800.webp 1800w' },
  photographs.town,
  photographs.village,
  photographs.fields
]
const selected = ref(0)
const scene = computed(() => scenes[selected.value])
const move = (direction) => {
  selected.value = (selected.value + direction + scenes.length) % scenes.length
}
</script>

<template>
  <section class="field-hero container-wide" aria-labelledby="journal-title">
    <div class="hero-intro">
      <p class="hero-place">江西 · 吉安 · 泰和</p>
      <h1 id="journal-title">泰和<span class="place-seal" aria-hidden="true"></span><br />乡土手记</h1>
      <p class="hero-description">从赣江边出发，<br />把家乡的风物与日常慢慢写下来。</p>
      <RouterLink class="hero-read-link" :to="{ name: 'home', hash: '#story-index' }">
        翻开手记<ArrowDown :size="18" />
      </RouterLink>
    </div>

    <figure class="cover-plate" aria-label="封面风景">
      <div class="scenery">
        <Transition name="landscape">
          <img
            :key="scene.image"
            :src="scene.image"
            :srcset="scene.srcset"
            sizes="(max-width: 760px) 100vw, (max-width: 1440px) 60vw, 835px"
            :alt="scene.caption"
            fetchpriority="high"
          />
        </Transition>
      </div>
      <figcaption class="cover-controls">
        <div class="cover-caption" aria-live="polite" aria-atomic="true">
          <span class="cover-place"><MapPin :size="14" />{{ scene.caption }}</span>
          <PhotoCredit :photo="scene" compact />
        </div>
        <div class="scene-picker" role="group" aria-label="切换封面风景">
          <button type="button" aria-label="上一张风景" @click="move(-1)"><ArrowLeft :size="19" /></button>
          <span class="scene-count">{{ String(selected + 1).padStart(2, '0') }}</span>
          <div class="scene-steps">
            <button
              v-for="(item, i) in scenes"
              :key="item.image"
              type="button"
              :title="item.caption"
              :aria-label="item.caption"
              :aria-pressed="selected === i"
              @click="selected = i"
            ></button>
          </div>
          <span class="scene-total">{{ String(scenes.length).padStart(2, '0') }}</span>
          <button type="button" aria-label="下一张风景" @click="move(1)"><ArrowRight :size="19" /></button>
        </div>
      </figcaption>
    </figure>
  </section>
</template>
