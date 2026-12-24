<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ArrowRight, BookOpen, CalendarDays, Menu, Moon, Search, Sun, UserRound, X } from 'lucide-vue-next'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const mobileMenuOpen = ref(false)
const searchOpen = ref(false)
const searchQuery = ref('')
const searchInput = ref(null)
const searchDialog = ref(null)
const searchTrigger = ref(null)
const menuTrigger = ref(null)
const navigation = ref(null)
const dark = ref(window.matchMedia('(prefers-color-scheme: dark)').matches)
const themeKey = 'taihe-appearance'
try {
  const saved = localStorage.getItem(themeKey)
  if (saved) dark.value = saved === 'dark'
} catch { /* Private windows may disallow storage. */ }
watch(dark, (value) => {
  document.documentElement.dataset.theme = value ? 'dark' : 'light'
  document.querySelector('meta[name="theme-color"]').content = value ? '#101b2b' : '#edf4fa'
}, { immediate: true })
const toggleTheme = () => {
  dark.value = !dark.value
  try {
    localStorage.setItem(themeKey, dark.value ? 'dark' : 'light')
  } catch { /* Keep the selection for this page. */ }
}
let mobileViewport
const publicQuery = computed(() => ({
  ...(route.query.category ? { category: route.query.category } : {}),
  ...(route.query.tag ? { tag: route.query.tag } : {}),
  ...(route.query.q ? { q: route.query.q } : {})
}))

const closeSearch = () => {
  searchDialog.value?.close()
  searchOpen.value = false
  searchTrigger.value?.focus()
}
const toggleSearch = async () => {
  if (searchOpen.value) return closeSearch()
  mobileMenuOpen.value = false
  searchQuery.value = String(route.query.q || '')
  searchOpen.value = true
  searchDialog.value.showModal()
  await nextTick()
  searchInput.value?.focus()
}
const search = () => {
  const q = searchQuery.value.trim()
  closeSearch()
  router.push({
    name: 'home',
    query: { ...publicQuery.value, q: q || undefined },
    hash: '#story-index'
  })
}
const toggleMobileMenu = async () => {
  mobileMenuOpen.value = !mobileMenuOpen.value
  if (!mobileMenuOpen.value) return
  await nextTick()
  navigation.value?.querySelector('a')?.focus()
}
const closeMenuOnDesktop = (event) => {
  if (!event.matches) mobileMenuOpen.value = false
}
const closeMenuOnFocusExit = (event) => {
  if (
    mobileMenuOpen.value &&
    event.relatedTarget &&
    !event.currentTarget.contains(event.relatedTarget)
  )
    mobileMenuOpen.value = false
}
const handleKey = (event) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k' && !document.querySelector('.editor-overlay')) {
    event.preventDefault()
    if (!event.repeat) toggleSearch()
    return
  }
  if (event.key !== 'Escape' || !mobileMenuOpen.value) return
  mobileMenuOpen.value = false
  menuTrigger.value?.focus()
}
watch(
  () => route.fullPath,
  () => {
    mobileMenuOpen.value = false
    searchDialog.value?.close()
    searchOpen.value = false
  }
)
watch([mobileMenuOpen, searchOpen], ([menu, search]) => {
  document.body.style.overflow = menu || search ? 'hidden' : ''
})
onMounted(() => {
  document.addEventListener('keydown', handleKey)
  mobileViewport = window.matchMedia('(max-width: 760px)')
  mobileViewport.addEventListener('change', closeMenuOnDesktop)
})
onBeforeUnmount(() => {
  document.removeEventListener('keydown', handleKey)
  mobileViewport?.removeEventListener('change', closeMenuOnDesktop)
  document.body.style.overflow = ''
})
</script>

<template>
  <header class="site-header" @focusout="closeMenuOnFocusExit">
    <button v-if="mobileMenuOpen" class="menu-shade" type="button" tabindex="-1" aria-label="收起导航" @click="mobileMenuOpen = false"></button>
    <div v-glint class="header-inner container-wide glass">
      <RouterLink class="brand" :to="{ name: 'home' }" aria-label="返回刘杨春的泰和乡土手记首页">
        <img src="/favicon.svg" width="40" height="40" alt="" />
        <strong>刘杨春的博客</strong>
      </RouterLink>
      <nav
        id="main-navigation"
        ref="navigation"
        class="main-nav"
        @click="mobileMenuOpen = false"
        :class="{ 'is-open': mobileMenuOpen }"
        aria-label="主导航"
      >
        <RouterLink class="nav-link" :class="{ 'is-reading': route.name === 'article' }" :to="{ name: 'home' }">
          <BookOpen :size="17" />阅读手记
        </RouterLink>
        <RouterLink class="nav-link" :to="{ name: 'archives', query: publicQuery }">
          <CalendarDays :size="17" />年月档案
        </RouterLink>
        <RouterLink class="nav-link" :to="{ name: 'about' }">
          <UserRound :size="17" />关于作者
        </RouterLink>
      </nav>
      <div class="header-actions">
        <button
          ref="searchTrigger"
          class="icon-button"
          type="button"
          title="搜索文章 (Ctrl / ⌘ K)"
          aria-label="搜索文章"
          aria-keyshortcuts="Control+k Meta+k"
          :aria-expanded="searchOpen"
          aria-controls="journal-search"
          @click="toggleSearch"
        >
          <Search :size="20" />
        </button>
        <button
          class="icon-button"
          type="button"
          :title="dark ? '切换到浅色模式' : '切换到深色模式'"
          :aria-label="dark ? '切换到浅色模式' : '切换到深色模式'"
          @click="toggleTheme"
        >
          <Sun v-if="dark" :size="20" /><Moon v-else :size="20" />
        </button>
        <button
          ref="menuTrigger"
          class="icon-button menu-trigger"
          type="button"
          :title="mobileMenuOpen ? '关闭菜单' : '打开菜单'"
          :aria-label="mobileMenuOpen ? '关闭菜单' : '打开菜单'"
          :aria-expanded="mobileMenuOpen"
          aria-controls="main-navigation"
          @click="toggleMobileMenu"
        >
          <X v-if="mobileMenuOpen" :size="22" /><Menu v-else :size="22" />
        </button>
      </div>
    </div>
  </header>
  <dialog
    id="journal-search"
    ref="searchDialog"
    class="search-dialog glass"
    aria-labelledby="search-title"
    @close="searchOpen = false"
    @click="
      (event) => {
        if (event.target === searchDialog) closeSearch()
      }
    "
  >
    <div class="search-dialog-head">
      <h2 id="search-title">搜索手记</h2>
      <button
        class="icon-button"
        type="button"
        title="关闭搜索"
        aria-label="关闭搜索"
        @click="closeSearch"
      >
        <X :size="21" />
      </button>
    </div>
    <form class="search-dock" role="search" @submit.prevent="search">
      <div class="search-dock-input">
        <Search :size="21" :stroke-width="1.5" /><input
          ref="searchInput"
          v-model="searchQuery"
          type="search"
          placeholder="地名、风物，或一段日常"
          aria-label="搜索标题、正文或标签"
        />
      </div>
      <button class="search-submit" type="submit" title="开始搜索" aria-label="开始搜索">
        <ArrowRight :size="23" />
      </button>
    </form>
  </dialog>
</template>
