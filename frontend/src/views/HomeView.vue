<script setup>
import { computed, ref, watch } from 'vue'
import { ArrowDown, ArrowRight, ArrowUpRight, ChevronDown, LayoutGrid, List, Search, X } from 'lucide-vue-next'
import { RouterLink, useRoute } from 'vue-router'
import HometownGallery from '../components/HometownGallery.vue'
import JournalCover from '../components/JournalCover.vue'
import PostCard from '../components/PostCard.vue'
import PhotoCredit from '../components/PhotoCredit.vue'
import CategoryNav from '../components/CategoryNav.vue'
import RequestState from '../components/RequestState.vue'
import { usePublicPosts } from '../composables/usePublicPosts'
import { photographs } from '../data/photographs'
import { filterPosts } from '../utils/blog'
import '../home.css'

const route = useRoute()
const { posts, categories, tags, loading, error, load } = usePublicPosts()
const filters = computed(() => ({
  category: String(route.query.category || ''),
  tag: String(route.query.tag || ''),
  q: String(route.query.q || '')
}))
const hasFilters = computed(() =>
  Boolean(filters.value.category || filters.value.tag || filters.value.q)
)
const filteredPosts = computed(() => filterPosts(posts.value, filters.value))
const listMode = ref(false)
const INITIAL_VISIBLE = 6
const PAGE_SIZE = 6
const visibleCount = ref(INITIAL_VISIBLE)
const visiblePosts = computed(() => filteredPosts.value.slice(0, visibleCount.value))
const remainingPosts = computed(() => Math.max(0, filteredPosts.value.length - visiblePosts.value.length))
watch(filters, () => { visibleCount.value = INITIAL_VISIBLE })
const showMore = () => { visibleCount.value += PAGE_SIZE }
const sectionTitle = computed(() =>
  filters.value.q
    ? `关于“${filters.value.q}”`
    : filters.value.tag
      ? `#${filters.value.tag}`
      : filters.value.category || '最近写下的'
)
const topics = [
  {
    title: '江河与田野',
    category: '江河田园',
    photo: photographs.fields,
    note: '沿着河岸和田埂，记下水位与农时。'
  },
  {
    title: '小城与日常',
    category: '小城日常',
    photo: photographs.village,
    note: '从清早的菜市，走到傍晚的街口。'
  },
  {
    title: '人文与旧迹',
    category: '人文古迹',
    photo: photographs.street,
    note: '从一首诗、一个地名，寻访泰和旧事。'
  }
]
</script>

<template>
  <main id="main-content" class="home-page">
    <JournalCover />
    <section id="story-index" class="story-index container-wide" aria-labelledby="index-title">
      <div class="category-strip">
        <div class="section-heading">
          <h2 id="index-title">最近写下的</h2>
          <span class="eyebrow">Latest notes</span>
        </div>
        <CategoryNav :categories="categories" aria-label="文章分类" />
        <div class="view-options">
          <span class="category-count" aria-live="polite">
            <span class="sr-only">{{ sectionTitle }}，</span>{{ loading ? '…' : filteredPosts.length }} 篇
          </span>
          <div class="view-switch" role="group" aria-label="文章布局">
            <button type="button" title="网格视图" aria-label="网格视图" :aria-pressed="!listMode" @click="listMode = false">
              <LayoutGrid :size="18" />
            </button>
            <button type="button" title="列表视图" aria-label="列表视图" :aria-pressed="listMode" @click="listMode = true">
              <List :size="21" />
            </button>
          </div>
        </div>
      </div>
      <div v-if="hasFilters" class="active-filter">
        <span v-if="filters.category">{{ filters.category }}</span>
        <span v-if="filters.q">搜索「{{ filters.q }}」</span>
        <span v-if="filters.tag">#{{ filters.tag }}</span>
        <RouterLink :to="{ name: 'home', hash: '#story-index' }"><X :size="14" />清除筛选</RouterLink>
      </div>
      <RequestState v-if="loading" state="loading" light />
      <RequestState v-else-if="error" state="error" :message="error" light @retry="load" />
      <template v-else-if="filteredPosts.length">
        <div class="story-grid" :class="{ 'story-list': listMode }">
          <PostCard
            v-for="(post, index) in visiblePosts"
            :key="post.id"
            :post="post"
            :featured="index === 0 && !listMode"
            :list="listMode"
          />
        </div>
        <div class="story-more">
          <button v-if="remainingPosts" type="button" class="story-more-button" @click="showMore">
            继续阅读更多手记
            <small>还有 {{ remainingPosts }} 篇</small>
            <ArrowDown :size="16" />
          </button>
          <RouterLink class="index-link" :to="{ name: 'archives', query: route.query }">
            按年月翻阅<ArrowUpRight :size="16" />
          </RouterLink>
        </div>
      </template>
      <div v-else class="empty-state">
        <Search :size="24" />
        <p>{{ posts.length ? '没有找到匹配的手记。' : '第一篇手记还在路上。' }}</p>
        <RouterLink
          v-if="posts.length"
          class="text-link"
          :to="{ name: 'home', hash: '#story-index' }"
          >查看全部手记<ArrowRight :size="16"
        /></RouterLink>
      </div>
      <details v-if="!loading && !error && tags.length" class="tag-section" :open="!!filters.tag">
        <summary>按主题翻阅<ChevronDown :size="16" /></summary>
        <div class="tag-list">
          <RouterLink
            v-for="tag in tags"
            :key="tag"
            class="tag-link"
            :class="{ active: filters.tag === tag }"
            :to="{ name: 'home', query: { ...route.query, tag: filters.tag === tag ? undefined : tag }, hash: '#story-index' }"
          >#{{ tag }}</RouterLink>
        </div>
      </details>
    </section>

    <section v-reveal class="letter-section container-wide" aria-labelledby="author-title">
      <div class="letter-copy">
        <p class="eyebrow">A note from home</p>
        <h2 id="author-title">我是刘杨春，生活在江西泰和。</h2>
        <p>这里记录赣江边的四季、县城里的日常、家乡的风物，以及那些值得慢慢讲述的人和事。</p>
        <RouterLink class="text-link" :to="{ name: 'about' }">关于我与这本手记<ArrowUpRight :size="17" /></RouterLink>
      </div>
      <img class="letter-landscape" src="/river-sketch.svg" alt="" width="520" height="230" loading="lazy" />
    </section>

    <section class="field-topics container-wide" aria-labelledby="topics-title">
      <div v-reveal class="section-heading">
        <h2 id="topics-title">从泰和出发</h2>
        <span class="eyebrow">Explore Taihe</span>
      </div>
      <div class="topic-grid">
        <article v-for="(topic, index) in topics" :key="topic.title" v-reveal class="topic">
          <RouterLink :to="{ name: 'home', query: { category: topic.category } }">
            <div class="topic-image photo-frame">
              <img
                :src="topic.photo.image"
                :srcset="topic.photo.srcset"
                sizes="(max-width: 760px) 90vw, 30vw"
                :alt="topic.photo.caption"
                width="1280"
                height="960"
                loading="lazy"
              />
            </div>
            <div class="topic-heading">
              <span aria-hidden="true">0{{ index + 1 }}</span>
              <h3>{{ topic.title }}</h3>
              <ArrowUpRight :size="20" />
            </div>
            <p>{{ topic.note }}</p>
            <span class="sr-only">浏览「{{ topic.category }}」分类</span>
          </RouterLink>
          <PhotoCredit :photo="topic.photo" compact />
        </article>
      </div>
    </section>
    <HometownGallery />
  </main>
</template>
