<script setup>
import { computed, ref, watch } from 'vue'
import { ArrowRight, ArrowUpRight, Search, X } from 'lucide-vue-next'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import CategoryNav from '../components/CategoryNav.vue'
import RequestState from '../components/RequestState.vue'
import PhotoCredit from '../components/PhotoCredit.vue'
import PostTitle from '../components/PostTitle.vue'
import { photographs } from '../data/photographs'
import { usePublicPosts } from '../composables/usePublicPosts'
import { buildArchiveGroups, filterPosts, formatDate } from '../utils/blog'

const route = useRoute()
const router = useRouter()
const { posts, categories, tags, loading, error, load } = usePublicPosts()
const filters = computed(() => ({
  category: String(route.query.category || ''),
  tag: String(route.query.tag || ''),
  q: String(route.query.q || '')
}))
const filteredPosts = computed(() => filterPosts(posts.value, filters.value))
const groups = computed(() => buildArchiveGroups(filteredPosts.value))
const hasFilters = computed(() => Boolean(filters.value.category || filters.value.tag || filters.value.q))

const withFilter = (key, value) => ({
  ...(filters.value.category ? { category: filters.value.category } : {}),
  ...(filters.value.tag ? { tag: filters.value.tag } : {}),
  ...(filters.value.q ? { q: filters.value.q } : {}),
  [key]: value || undefined
})
const updateTag = (event) => router.push({ name: 'archives', query: withFilter('tag', event.target.value) })
const keyword = ref(filters.value.q)
watch(() => route.fullPath, () => { keyword.value = filters.value.q })
const search = () => router.push({ name: 'archives', query: withFilter('q', keyword.value.trim()) })
</script>

<template>
  <main id="main-content" class="archive-page">
    <header class="page-intro container-wide">
      <div>
        <p class="eyebrow">Journal archives</p>
        <h1>年月档案</h1>
        <p>循着年月，翻阅泰和的风物与日常。</p>
      </div>
      <figure>
        <img :src="photographs.town.image" :srcset="photographs.town.srcset" sizes="(max-width: 760px) 90vw, 48vw" :alt="photographs.town.caption" width="1280" height="960" />
        <figcaption><PhotoCredit :photo="photographs.town" /></figcaption>
      </figure>
    </header>

    <section class="archive-filters container-wide" aria-label="筛选文章档案">
      <CategoryNav :categories="categories" aria-label="档案分类" />
      <div class="archive-tools">
        <select v-if="tags.length" id="archive-topic" :value="filters.tag" aria-label="按主题筛选档案" @change="updateTag">
          <option value="">所有主题</option>
          <option v-for="tag in tags" :key="tag" :value="tag">{{ tag }}</option>
        </select>
        <form class="archive-search" role="search" @submit.prevent="search">
          <input v-model="keyword" type="search" aria-label="搜索档案" placeholder="搜索档案" />
          <button type="submit" class="icon-button" aria-label="在档案内搜索"><Search :size="18" /></button>
        </form>
      </div>
    </section>

    <section class="archive-index container-wide" aria-label="按年月排列的手记">
      <RequestState v-if="loading" state="loading" light />
      <RequestState v-else-if="error" state="error" :message="error" light @retry="load" />
      <template v-else>
        <div class="archive-summary">
          <span aria-live="polite">共 {{ filteredPosts.length }} 篇手记</span>
          <span v-if="filters.category">{{ filters.category }}</span>
          <span v-if="filters.tag">#{{ filters.tag }}</span>
          <span v-if="filters.q">「{{ filters.q }}」</span>
          <RouterLink v-if="hasFilters" class="archive-reset" :to="{ name: 'archives' }"><X :size="14" />清除筛选</RouterLink>
          <RouterLink class="index-link" :to="{ name: 'about', hash: '#photographs' }">影像出处<ArrowUpRight :size="15" /></RouterLink>
        </div>
        <section v-for="group in groups" :key="group.year" class="archive-year">
          <h2>{{ group.year }}</h2>
          <div class="archive-months">
            <div v-for="month in group.months" :key="month.month" class="archive-month">
              <h3 class="archive-month-label">{{ month.month || '--' }}<small>月</small></h3>
              <div class="archive-rows">
                <RouterLink
                  v-for="post in month.posts"
                  :key="post.id"
                  class="archive-row"
                  :to="{ name: 'article', params: { slug: post.slug } }"
                >
                  <time class="archive-date" :datetime="post.date">{{ formatDate(post.date) }}</time>
                  <span class="archive-thumbnail photo-frame">
                    <img :src="post.image" :srcset="post.imageSrcset || undefined" sizes="106px" :alt="post.imageCredit?.caption || ''" width="106" height="74" loading="lazy" />
                  </span>
                  <div class="archive-title">
                    <strong><PostTitle :title="post.title" /></strong>
                    <small>{{ post.category }}<template v-if="post.tags.length"> · {{ post.tags.map((tag) => '#' + tag).join(' ') }}</template></small>
                  </div>
                  <ArrowRight :size="18" />
                </RouterLink>
              </div>
            </div>
          </div>
        </section>
        <div v-if="!groups.length" class="empty-state">
          <Search :size="24" />
          <p>{{ posts.length ? '没有符合条件的档案。' : '文章档案还是空的。' }}</p>
          <RouterLink v-if="hasFilters" class="text-link" :to="{ name: 'archives' }">查看全部手记<ArrowUpRight :size="16" /></RouterLink>
        </div>
      </template>
    </section>
  </main>
</template>
