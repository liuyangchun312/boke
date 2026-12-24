<script setup>
import { ArrowUp, LockKeyhole } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
const currentYear = new Date().getFullYear()
const toTop = () =>
  window.scrollTo({
    top: 0,
    behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'
  })
</script>

<template>
  <footer class="site-footer">
    <div class="container-wide">
      <div class="footer-top">
        <RouterLink class="brand" :to="{ name: 'home' }">
          <img src="/favicon.svg" width="44" height="44" alt="" />
          <span class="brand-copy"><strong>泰和乡土手记</strong><small>LIU YANGCHUN / FIELD NOTES</small></span>
        </RouterLink>
        <button class="footer-up" type="button" title="回到顶部" aria-label="回到顶部" @click="toTop">
          <ArrowUp :size="20" />
        </button>
      </div>
      <div class="footer-bottom">
        <span>© {{ currentYear }} 刘杨春</span>
        <p>江西 · 吉安 · 泰和</p>
        <nav class="footer-links" aria-label="页脚导航">
          <RouterLink :to="{ name: 'home', hash: '#story-index' }">乡土手记</RouterLink>
          <RouterLink :to="{ name: 'archives' }">年月档案</RouterLink>
          <RouterLink :to="{ name: 'about' }">关于我</RouterLink>
          <RouterLink :to="{ name: 'about', hash: '#photographs' }">影像出处</RouterLink>
          <RouterLink class="footer-admin" :to="{ name: 'admin' }" title="站点管理" aria-label="站点管理">
            <LockKeyhole :size="15" />
          </RouterLink>
        </nav>
      </div>
    </div>
  </footer>
</template>
