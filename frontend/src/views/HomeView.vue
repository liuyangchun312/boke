<script setup>
import { computed, ref, watch } from 'vue'
import { ArrowDown, ArrowRight, ArrowUpRight, ChevronDown, LayoutGrid, List, ListFilter, Search, X } from 'lucide-vue-next'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import JournalCover from '../components/JournalCover.vue'
import PostCard from '../components/PostCard.vue'
import PhotoCredit from '../components/PhotoCredit.vue'
import RequestState from '../components/RequestState.vue'
import { usePublicPosts } from '../composables/usePublicPosts'
import { photographs } from '../data/photographs'
import { filterPosts } from '../utils/blog'
import '../home.css'

const route = useRoute()
const router = useRouter()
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
const withFilter = (key, value) => ({ ...route.query, [key]: value || undefined })
const topics = [
  {
    title: '江河与田野',
    english: 'RIVERS & FIELDS',
    category: '江河田园',
    photo: photographs.fields,
    note: '水路、农时，与四季的细小变化。'
  },
  {
    title: '小城的日常',
    english: 'EVERYDAY TAIHE',
    category: '小城日常',
    photo: photographs.village,
    note: '走进街巷，留一段时间给生活。'
  },
  {
    title: '人文与旧迹',
    english: 'PLACES & MEMORIES',
    category: '人文古迹',
    photo: photographs.street,
    note: '从一首诗、一处地名，读懂家乡。'
  }
]
</script>

<template>
  <main id="main-content" class="home-page">
    <JournalCover />
    <section id="story-index" class="story-index container-wide" aria-labelledby="index-title">
      <h2 id="index-title" class="sr-only">{{ sectionTitle }}</h2>
      <div class="category-strip">
        <nav v-glint class="category-list glass" aria-label="文章分类">
          <RouterLink
            class="category-pill"
            :class="{ active: !filters.category }"
            :aria-current="!filters.category ? 'true' : 'false'"
            :to="{ name: 'home', query: withFilter('category', '') }"
          >全部手记</RouterLink>
          <RouterLink
            v-for="category in categories"
            :key="category"
            class="category-pill"
            :class="{ active: filters.category === category }"
            :aria-current="filters.category === category ? 'true' : 'false'"
            :to="{ name: 'home', query: withFilter('category', category) }"
          >{{ category }}</RouterLink>
        </nav>
        <label class="category-picker glass">
          <ListFilter :size="18" />
          <select
            :value="filters.category"
            aria-label="文章分类"
            @change="router.push({ name: 'home', query: withFilter('category', $event.target.value) })"
          >
            <option value="">全部手记</option>
            <option v-for="category in categories" :key="category" :value="category">{{ category }}</option>
          </select>
          <ChevronDown :size="16" />
        </label>
        <div v-glint class="view-options glass">
          <span class="category-count" aria-live="polite">{{ loading ? '…' : filteredPosts.length }} 篇手记</span>
          <div class="view-switch" role="group" aria-label="文章布局">
            <button type="button" title="网格视图" aria-label="网格视图" :aria-pressed="!listMode" @click="listMode = false">
              <LayoutGrid :size="18" />
            </button>
            <button type="button" title="列表视图" aria-label="列表视图" :aria-pressed="listMode" @click="listMode = true">
              <List :size="20" />
            </button>
          </div>
        </div>
      </div>
      <div v-if="hasFilters" class="active-filter">
        <span v-if="filters.q">搜索：{{ filters.q }}</span
        ><span v-if="filters.tag">主题：{{ filters.tag }}</span
        ><RouterLink :to="{ name: 'home', hash: '#story-index' }"
          ><X :size="14" />清除筛选</RouterLink
        >
      </div>
      <RequestState v-if="loading" state="loading" light />
      <RequestState v-else-if="error" state="error" :message="error" light @retry="load" />
      <template v-else-if="filteredPosts.length">
        <div class="story-grid" :class="{ 'story-list': listMode }">
          <PostCard v-for="post in visiblePosts" :key="post.id" :post="post" />
        </div>
        <div class="story-more">
          <button v-if="remainingPosts" type="button" class="story-more-button glass" @click="showMore">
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
      <div v-if="!loading && !error && tags.length" class="tag-section">
        <span class="tag-intro">字里行间</span>
        <div class="tag-list">
          <RouterLink
            v-for="tag in tags"
            :key="tag"
            class="tag-link"
            :class="{ active: filters.tag === tag }"
            :to="{ name: 'home', query: withFilter('tag', filters.tag === tag ? '' : tag) }"
            >{{ tag }}</RouterLink
          >
        </div>
      </div>
    </section>
    <section class="field-topics">
      <div class="container-wide">
        <div v-reveal class="section-heading">
          <div>
            <p class="eyebrow">A SENSE OF PLACE</p>
            <h2>在泰和，慢一点。</h2>
          </div>
          <p class="section-note">把熟悉的地方，重新看一遍。</p>
        </div>
        <div class="topic-grid">
          <article v-for="(topic, index) in topics" :key="topic.title" v-reveal class="topic">
            <RouterLink :to="{ name: 'home', query: { category: topic.category } }"
              ><div class="topic-image">
                <img
                  :src="topic.photo.image"
                  :srcset="topic.photo.srcset"
                  sizes="(max-width: 600px) 100vw, (max-width: 900px) 45vw, 30vw"
                  :alt="topic.photo.caption"
                  width="1280"
                  height="960"
                  loading="lazy"
                /><span>{{ String(index + 1).padStart(2, '0') }}</span>
              </div>
              <div class="topic-heading">
                <h3>{{ topic.title }}</h3>
                <ArrowUpRight :size="24" />
              </div>
              <small>{{ topic.english }}</small>
              <p>{{ topic.note }}</p></RouterLink
            ><PhotoCredit :photo="topic.photo" compact />
          </article>
        </div>
      </div>
    </section>
    <section v-reveal class="letter-section container-wide">
      <div class="letter-label">
        <span class="eyebrow">A NOTE FROM HOME</span
        ><span class="letter-seal" aria-hidden="true">刘</span>
        <small class="letter-meta">写于江西 · 泰和<br />二〇二六年</small>
      </div>
      <div class="letter-copy">
        <h2>家乡不只是远方。<br />也是眼前，<br class="letter-break" /><em>值得认真过的一天。</em></h2>
        <p>
          我是刘杨春。写快阁的诗，写赣江的风，也写街巷里真实而普通的生活。这本手记，留给泰和，也留给愿意停一停的你。
        </p>
        <RouterLink class="text-link" :to="{ name: 'about' }"
          >关于我与这本手记<ArrowUpRight :size="18"
        /></RouterLink>
      </div>
    </section>
  </main>
</template>
