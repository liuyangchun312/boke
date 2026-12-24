<script setup>
import { ArrowLeft, ArrowRight, ChevronDown } from 'lucide-vue-next'
import { RouterLink, useRoute } from 'vue-router'
import PhotoCredit from '../components/PhotoCredit.vue'
import { photographs } from '../data/photographs'

const route = useRoute()
</script>

<template>
  <main id="main-content" class="about-page">
    <section class="about-hero container-wide">
      <div>
        <p class="eyebrow">About the author</p>
        <h1>我是刘杨春，<br />在泰和写手记。</h1>
        <p class="about-hero-intro">写快阁的月色、武山的白凤乌鸡、赣江边的风，也写泰和街巷里真实而普通的一天。</p>
      </div>
      <figure v-reveal class="about-landscape">
        <img :src="photographs.village.image" :srcset="photographs.village.srcset" sizes="(max-width: 760px) 90vw, 50vw" :alt="photographs.village.caption" width="1280" height="964" />
        <figcaption><PhotoCredit :photo="photographs.village" /></figcaption>
      </figure>
    </section>

    <section class="about-copy container-narrow">
      <aside class="about-sidebar" aria-label="作者小档案">
        <div class="about-portrait">
          <img src="/favicon.svg" width="44" height="44" alt="" />
          <div><strong>刘杨春</strong><small class="eyebrow">Liu Yangchun</small></div>
        </div>
        <dl>
          <div><dt>坐标</dt><dd>江西 · 吉安 · 泰和</dd></div>
          <div><dt>在写</dt><dd>乡土、人文与日常</dd></div>
          <div><dt>更新</dt><dd>不定期，认真写完再发</dd></div>
        </dl>
      </aside>
      <div class="about-main">
        <div class="about-prose">
          <h2>为什么写这本手记</h2>
          <p>我生活在江西泰和。一座县城常常被几句简介概括，但我想记下的，是人如何生活、地名怎样被念起、旧建筑与今天发生了什么联系。</p>
          <p>读到黄庭坚笔下的“澄江”，我会想到今天的江岸。写到县城里的早市，我想知道，哪一种菜刚刚上市，又有哪一种快要过季了。这些小事，慢慢拼成我熟悉的泰和。</p>
          <h2>我如何写</h2>
          <p>每篇手记都尽量从一个具体的地方、一件小事写起。涉及历史沿革、人物和文化遗产时，我会核对公开资料，把史实、地方传说与自己的感受分开写。</p>
          <p>日常的事，可以慢一点。等到一件事讲清楚了，再翻开下一页。</p>
        </div>
        <nav class="about-links" aria-label="翻阅手记">
          <RouterLink class="text-link" :to="{ name: 'home', hash: '#story-index' }"><ArrowLeft :size="16" />最近写下的</RouterLink>
          <RouterLink class="text-link" :to="{ name: 'archives' }">年月档案<ArrowRight :size="16" /></RouterLink>
        </nav>
      </div>
    </section>
    <details id="photographs" class="photo-sources container-narrow" :open="route.hash === '#photographs'">
      <summary><span>影像出处</span><small class="eyebrow">Photo credits</small><ChevronDown :size="18" /></summary>
      <p>点击摄影者姓名可查看原图和来源，右侧链接为授权说明。照片配合版面作了缩放和裁切，拍摄地点以图注为准。</p>
      <div v-for="photo in photographs" :key="photo.image" class="photo-source">
        <img :src="photo.image" :srcset="photo.srcset" sizes="72px" width="72" height="48" loading="lazy" alt="" />
        <span>{{ photo.caption }}</span>
        <PhotoCredit :photo="photo" compact />
      </div>
      <p>登录页的梯田风景用作背景，拍摄地点未标注。</p>
    </details>
  </main>
</template>
