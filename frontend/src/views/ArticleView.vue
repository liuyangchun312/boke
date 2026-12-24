<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ArrowLeft, ArrowRight, ArrowUpRight, Check, ChevronDown, Copy, Eye, Share2 } from 'lucide-vue-next'
import { RouterLink, useRoute } from 'vue-router'
import CommentSection from '../components/CommentSection.vue'
import ArticleLike from '../components/ArticleLike.vue'
import PhotoCredit from '../components/PhotoCredit.vue'
import PostTitle from '../components/PostTitle.vue'
import RequestState from '../components/RequestState.vue'
import { usePublicPosts } from '../composables/usePublicPosts'
import { fetchPost } from '../services/api'
import { FALLBACK_COVER, formatDate, normalizePost, pickRelatedPosts } from '../utils/blog'
import { renderMarkdownDocument } from '../utils/markdown'
import { applyArticleMeta, applySiteMeta } from '../utils/seo'

const route = useRoute()
const post = ref(null)
const loading = ref(true)
const error = ref('')
const missing = ref(false)
const shareMessage = ref('')
const readingProgress = ref(0)
const { posts } = usePublicPosts()
const mobile = window.matchMedia('(max-width: 760px)')
const expandContents = ref(!mobile.matches)
const resizeContents = () => { expandContents.value = !mobile.matches }
let requestId = 0
let controller
let shareTimer
let progressFrame = 0

const markdownDocument = computed(() => renderMarkdownDocument(post.value?.content || ''))
const currentIndex = computed(() => posts.value.findIndex((item) => item.slug === post.value?.slug))
const newerPost = computed(() => currentIndex.value > 0 ? posts.value[currentIndex.value - 1] : null)
const olderPost = computed(() => currentIndex.value >= 0 ? posts.value[currentIndex.value + 1] : null)
const relatedPosts = computed(() => pickRelatedPosts(posts.value, post.value, 3))
const recoverImage = (event) => {
  if (event.target.getAttribute('src') === FALLBACK_COVER) return
  event.target.removeAttribute('srcset')
  event.target.src = FALLBACK_COVER
}

const load = async () => {
  const current = ++requestId
  controller?.abort()
  controller = new AbortController()
  loading.value = true
  error.value = ''
  missing.value = false
  post.value = null
  readingProgress.value = 0
  applySiteMeta({ title: '正在读取文章 · 刘杨春', path: route.fullPath, noindex: true })
  try {
    const result = await fetchPost(String(route.params.slug), { signal: controller.signal })
    if (current !== requestId) return
    post.value = normalizePost(result)
    applyArticleMeta(post.value)
  } catch (cause) {
    if (cause?.name === 'AbortError' || current !== requestId) return
    if (cause?.status === 404) {
      missing.value = true
      applySiteMeta({ title: '文章未找到 · 刘杨春', path: route.fullPath, noindex: true })
    } else {
      error.value = cause?.message || '暂时无法读取这篇文章。'
      applySiteMeta({ title: '文章暂时无法读取 · 刘杨春', path: route.fullPath, noindex: true })
    }
  } finally {
    if (current === requestId) {
      loading.value = false
      await nextTick()
      if (current === requestId) updateReadingProgress()
    }
  }
}

const updateReadingProgress = () => {
  if (progressFrame) return
  progressFrame = window.requestAnimationFrame(() => {
    progressFrame = 0
    const article = document.querySelector('.article-page')
    if (!article) return
    const start = article.offsetTop
    const distance = article.scrollHeight - window.innerHeight
    readingProgress.value = distance <= 0 ? 100 : Math.min(100, Math.max(0, ((window.scrollY - start) / distance) * 100))
  })
}

const announceShare = (message) => {
  shareMessage.value = message
  window.clearTimeout(shareTimer)
  shareTimer = window.setTimeout(() => { shareMessage.value = '' }, 2800)
}

const share = async () => {
  const data = { title: post.value.title, text: post.value.excerpt, url: window.location.href }
  try {
    if (navigator.share) {
      await navigator.share(data)
      announceShare('分享面板已打开')
    } else {
      await navigator.clipboard.writeText(data.url)
      announceShare('文章链接已复制')
    }
  } catch (cause) {
    if (cause?.name === 'AbortError') announceShare('已取消分享')
    else announceShare('分享失败，请稍后重试')
  }
}

watch(() => route.params.slug, load, { immediate: true })
onMounted(() => {
  updateReadingProgress()
  window.addEventListener('scroll', updateReadingProgress, { passive: true })
  window.addEventListener('resize', updateReadingProgress)
  mobile.addEventListener('change', resizeContents)
})
onBeforeUnmount(() => {
  requestId += 1
  controller?.abort()
  window.clearTimeout(shareTimer)
  window.cancelAnimationFrame(progressFrame)
  window.removeEventListener('scroll', updateReadingProgress)
  window.removeEventListener('resize', updateReadingProgress)
  mobile.removeEventListener('change', resizeContents)
})
</script>

<template>
  <main id="main-content" class="article-page">
    <div v-if="post && !loading" class="reading-progress" aria-hidden="true"><span :style="{ width: readingProgress + '%' }"></span></div>
    <section v-if="loading" class="article-state container-narrow"><RequestState state="loading" light /></section>
    <section v-else-if="error" class="article-state container-narrow"><RequestState state="error" :message="error" light @retry="load" /></section>
    <section v-else-if="missing" class="article-state article-missing container-narrow">
      <p class="eyebrow">404 / ARTICLE NOT FOUND</p>
      <h1>这篇手记没有找到。</h1>
      <p>文章可能尚未发布，或者地址已经改变。</p>
      <RouterLink class="text-link" :to="{ name: 'home', hash: '#story-index' }"><ArrowLeft :size="17" />回到文章索引</RouterLink>
    </section>
    <template v-else-if="post">
      <header class="article-heading container-narrow">
        <RouterLink class="back-link" :to="{ name: 'home', hash: '#story-index' }">
          <ArrowLeft :size="16" />返回手记
        </RouterLink>
        <div class="article-heading-meta">
          <RouterLink v-if="post.category" :to="{ name: 'home', query: { category: post.category } }">{{ post.category }}</RouterLink>
          <time :datetime="post.date">{{ formatDate(post.date) }}</time>
          <span>{{ post.readTime }}阅读</span>
          <span class="article-views"><Eye :size="15" />{{ post.viewCount }} 次浏览</span>
        </div>
        <h1><PostTitle :title="post.title" /></h1>
        <p v-if="post.excerpt" class="article-deck">{{ post.excerpt }}</p>
        <div class="article-byline">
          <RouterLink :to="{ name: 'about' }"><img src="/favicon.svg" width="28" height="28" alt="" />刘杨春</RouterLink>
          <span>更新于 {{ formatDate(post.updatedAt || post.date) }}</span>
        </div>
      </header>
      <figure v-if="post.image" class="article-hero container-wide">
        <img
          :src="post.image"
          :srcset="post.imageSrcset || undefined"
          sizes="(max-width: 760px) 100vw, (max-width: 1280px) 90vw, 1120px"
          :alt="post.imageCredit?.caption || post.title"
          width="1280"
          height="960"
          fetchpriority="high"
          @error="recoverImage"
        />
        <figcaption v-if="post.imageCredit"><PhotoCredit :photo="post.imageCredit" /></figcaption>
      </figure>
      <section class="article-body container-narrow">
        <article class="article-copy markdown-body" v-html="markdownDocument.html"></article>
        <aside class="article-aside" aria-label="阅读辅助">
          <details v-if="markdownDocument.headings.length" class="contents" :open="expandContents">
            <summary>本文目录<ChevronDown :size="16" /></summary>
            <ol>
              <li v-for="(heading, index) in markdownDocument.headings" :key="heading.id" :class="'toc-level-' + heading.level">
                <a :href="'#' + heading.id"><b>{{ String(index + 1).padStart(2, '0') }}</b><span>{{ heading.text }}</span></a>
              </li>
            </ol>
          </details>
          <div class="article-tools">
            <div v-if="post.tags.length" class="aside-tags">
              <RouterLink v-for="tag in post.tags" :key="tag" :to="{ name: 'home', query: { tag } }">#{{ tag }}</RouterLink>
            </div>
            <button class="share-button" type="button" @click="share"><Share2 :size="16" />分享这篇手记</button>
            <p v-if="shareMessage" class="share-feedback" role="status">
              <Check v-if="shareMessage.includes('复制')" :size="14" /><Copy v-else :size="14" />{{ shareMessage }}
            </p>
          </div>
        </aside>
      </section>

      <ArticleLike :key="post.id" :post-id="post.id" />
      <section class="article-signoff container-narrow">
        <div class="author-note">
          <img src="/favicon.svg" alt="" width="50" height="50" />
          <div>
            <h2>刘杨春</h2>
            <p>在泰和生活与行走，记录县城的风物、人文和那些值得慢慢讲述的日常。</p>
          </div>
          <RouterLink :to="{ name: 'about' }">认识作者<ArrowUpRight :size="16" /></RouterLink>
        </div>
        <nav v-if="newerPost || olderPost" class="article-pagination" aria-label="相邻文章">
          <RouterLink v-if="newerPost" :to="{ name: 'article', params: { slug: newerPost.slug } }">
            <span><ArrowLeft :size="15" />上一篇</span><strong>{{ newerPost.title }}</strong>
          </RouterLink>
          <RouterLink v-if="olderPost" class="next" :to="{ name: 'article', params: { slug: olderPost.slug } }">
            <span>下一篇<ArrowRight :size="15" /></span><strong>{{ olderPost.title }}</strong>
          </RouterLink>
        </nav>
      </section>

      <section v-if="relatedPosts.length" class="related-posts container-narrow" aria-labelledby="related-title">
        <div class="related-head">
          <div>
            <p class="eyebrow">Related notes</p>
            <h2 id="related-title">相关手记</h2>
          </div>
          <RouterLink class="index-link" :to="{ name: 'archives' }">按年月翻阅<ArrowUpRight :size="16" /></RouterLink>
        </div>
        <div class="related-grid">
          <article v-for="item in relatedPosts" :key="item.id" class="related-card">
            <RouterLink
              class="related-image photo-frame"
              :to="{ name: 'article', params: { slug: item.slug } }"
              :aria-label="'阅读《' + item.title + '》'"
            >
              <img
                :src="item.image"
                :srcset="item.imageSrcset || undefined"
                sizes="(max-width: 760px) 92px, 30vw"
                :alt="item.imageCredit?.caption || item.title"
                width="1280"
                height="960"
                loading="lazy"
              />
            </RouterLink>
            <div class="related-copy">
              <span>{{ item.category }} · {{ formatDate(item.date) }}</span>
              <h3><RouterLink :to="{ name: 'article', params: { slug: item.slug } }"><PostTitle :title="item.title" /></RouterLink></h3>
              <PhotoCredit v-if="item.imageCredit" :photo="item.imageCredit" compact />
            </div>
          </article>
        </div>
      </section>

      <CommentSection :key="post.id" :post-id="post.id" />
      <section class="article-end container-narrow"><RouterLink class="text-link" :to="{ name: 'home', hash: '#story-index' }"><ArrowLeft :size="17" />回到全部手记</RouterLink></section>
    </template>
  </main>
</template>
