<script setup>
import { computed, ref } from 'vue'
import { ArrowDown, ChevronLeft, ChevronRight, MapPin } from 'lucide-vue-next'
import { photographs } from '../data/photographs'
import PhotoCredit from './PhotoCredit.vue'

// The decorative landscape has no known location. Only documentary photos get a place caption.
const scenes = [
  { image: '/covers/countryside.jpg', caption: '山间梯田' },
  { ...photographs.river, srcset: photographs.river.srcset + ', /photos/taihe-river-1800.webp 1800w' },
  photographs.town,
  photographs.fields
]
const selected = ref(0)
const scene = computed(() => scenes[selected.value])
const move = (direction) => {
  selected.value = (selected.value + direction + scenes.length) % scenes.length
}
</script>

<template>
  <section class="field-hero" aria-labelledby="journal-title">
    <div class="scenery" :class="{ 'bright-scene': selected !== 0 }" aria-hidden="true">
      <Transition name="landscape">
        <img
          :key="scene.image"
          :src="scene.image"
          :srcset="scene.srcset"
          sizes="(max-width: 760px) 1000px, 100vw"
          alt=""
          fetchpriority="high"
        />
      </Transition>
    </div>
    <div class="field-hero-content container-wide">
      <div class="hero-intro">
        <p class="hero-place"><MapPin :size="16" />江西 · 吉安 · 泰和</p>
        <h1 id="journal-title">泰和乡土手记</h1>
        <p class="hero-description">从赣江边出发，<br />把家乡的风物与日常，慢慢写下来。</p>
        <a v-glint class="hero-read-link glass" href="#story-index">翻开手记<ArrowDown :size="18" /></a>
      </div>
      <div class="cover-controls" role="group" aria-label="封面风景">
        <div class="cover-caption" aria-live="polite">
          <span class="sr-only">{{ scene.caption }}，第 {{ selected + 1 }} 张，共 {{ scenes.length }} 张</span>
          <PhotoCredit v-if="scene.author" :photo="scene" compact />
        </div>
        <div v-glint class="scene-picker glass">
          <button type="button" aria-label="上一张风景" @click="move(-1)"><ChevronLeft :size="19" /></button>
          <div class="scene-dots">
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
          <button type="button" aria-label="下一张风景" @click="move(1)"><ChevronRight :size="19" /></button>
        </div>
      </div>
    </div>
  </section>
</template>
