<template>
  <a-config-provider :theme="antTheme">
    <div class="app">
      <template v-if="!isAdminRoute">
        <header class="header" :class="{ scrolled: isScrolled }">
          <div class="header-banner">{{ t('nav.banner') }}</div>
          <div class="container nav-wrap">
            <router-link to="/" class="nav-brand">{{ t('nav.brand') }}</router-link>
            <nav class="nav-links">
              <router-link to="/">{{ t('nav.home') }}</router-link>
              <router-link to="/history">{{ t('nav.history') }}</router-link>
              <router-link to="/landmarks">{{ t('nav.landmarks') }}</router-link>
              <router-link to="/routes">{{ t('nav.routes') }}</router-link>
              <router-link to="/ar">{{ t('nav.ar') }}</router-link>
              <router-link to="/qa">{{ t('nav.qa') }}</router-link>
              <router-link to="/about">{{ t('nav.about') }}</router-link>
              <router-link v-if="isLoggedIn" to="/profile" class="nav-button">{{ t('nav.profile') }}</router-link>
              <router-link v-else to="/login" class="nav-button">{{ t('nav.login') }}</router-link>
              <router-link v-if="isAdmin" to="/admin" class="nav-button admin-link">管理后台</router-link>
              <span class="lang-switcher">
                <template v-for="loc in supportedLocales" :key="loc.code">
                  <a-button
                    type="text"
                    size="small"
                    :class="{ active: locale === loc.code }"
                    @click="setLocale(loc.code)"
                  >{{ loc.name }}</a-button>
                  <span v-if="loc.code !== 'ru'" class="lang-sep">|</span>
                </template>
              </span>
            </nav>
          </div>
        </header>
      </template>
      <main class="main" :class="{ 'admin-main': isAdminRoute }">
        <router-view v-slot="{ Component, route: routeMeta }">
          <transition name="fade-up" mode="out-in">
            <component :is="Component" :key="routeMeta.matched[0]?.path || routeMeta.path" />
          </transition>
        </router-view>
      </main>
      <template v-if="!isAdminRoute">
        <footer class="footer">
          <div class="container footer-grid">
            <div class="footer-section">
              <h3>{{ t('footer.title') }}</h3>
              <p>{{ t('footer.address') }}</p>
              <p>{{ t('footer.phone') }}</p>
            </div>
            <div class="footer-section">
              <h4>{{ t('footer.navTitle') }}</h4>
              <ul>
                <li><router-link to="/history">{{ t('footer.history') }}</router-link></li>
                <li><router-link to="/landmarks">{{ t('footer.landmarks') }}</router-link></li>
                <li><router-link to="/ar">{{ t('footer.ar') }}</router-link></li>
              </ul>
            </div>
          </div>
          <div class="footer-bottom">
            <p>{{ t('footer.copyright') }}</p>
          </div>
        </footer>
      </template>
    </div>
  </a-config-provider>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { theme } from 'ant-design-vue'
import { supportedLocales, localeCodes, setLocale as setI18nLocale, i18n } from './i18n'
import { getProjectName } from './api/admin'
import { getCachedAuthMe, clearAuthCache, getAuthCacheSnapshot } from './router'

const USER_STORAGE_KEY = 'xjred_user'
const isLoggedIn = ref(false)
const isAdmin = ref(false)
const isScrolled = ref(false)

const router = useRouter()
const route = useRoute()
const { t, locale } = useI18n()

const isAdminRoute = computed(() => route.path.startsWith('/admin'))

function syncLoginState() {
  try {
    isLoggedIn.value = !!localStorage.getItem(USER_STORAGE_KEY)
  } catch {}
}

async function syncAdminState() {
  try {
    if (!localStorage.getItem(USER_STORAGE_KEY)) {
      isAdmin.value = false
      return
    }
    const cached = getAuthCacheSnapshot()
    if (cached) {
      isAdmin.value = !!(cached && cached.role === 'ADMIN')
      return
    }
    const me = await getCachedAuthMe()
    isAdmin.value = !!(me && me.role === 'ADMIN')
  } catch {
    isAdmin.value = false
  }
}

function handleAuthStateChange() {
  syncLoginState()
  clearAuthCache()
  syncAdminState()
}

let revealObserver = null
function setupReveal() {
  if (revealObserver) revealObserver.disconnect()
  revealObserver = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible')
        revealObserver.unobserve(entry.target)
      }
    })
  }, { threshold: 0.08, rootMargin: '0px 0px -30px 0px' })

  document.querySelectorAll('.reveal').forEach((el) => {
    el.classList.remove('visible')
    revealObserver.observe(el)
  })
}

function hasRevealElements() {
  return !!document.querySelector('.reveal')
}

async function refreshRevealIfNeeded() {
  await nextTick()
  if (!hasRevealElements()) {
    if (revealObserver) revealObserver.disconnect()
    return
  }
  setupReveal()
}

function onScroll() {
  isScrolled.value = window.scrollY > 20
}

router.afterEach(() => {
  syncLoginState()
  void refreshRevealIfNeeded()
})

watch(isLoggedIn, (loggedIn) => {
  if (!loggedIn) {
    isAdmin.value = false
    return
  }
  void syncAdminState()
}, { immediate: true })

onMounted(async () => {
  syncLoginState()
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('storage', handleAuthStateChange)
  onScroll()
  void refreshRevealIfNeeded()

  try {
    const res = await getProjectName()
    if (res.projectName) {
      // 项目名可为多语言对象 {zh,en,ug,ru}，旧数据为字符串
      const nameMap = typeof res.projectName === 'object'
        ? res.projectName
        : { zh: res.projectName }
      const zhName = nameMap.zh || Object.values(nameMap)[0] || ''
      window.__projectName = zhName
      const desc = {
        zh: '数字化技术解码新疆红色记忆',
        en: "Decoding Xinjiang's Red Memory through Digital Technology",
        ug: 'رەقەملىك تېخنىكا ئارقىلىق شىنجاڭ قىزىل خاتىرىسىنى يېشىش',
        ru: 'Расшифровка красной памяти Синьцзяна с помощью цифровых технологий',
      }
      for (const localeCode of localeCodes) {
        const name = nameMap[localeCode] || zhName
        const tagline = desc[localeCode] || desc.zh
        i18n.global.mergeLocaleMessage(localeCode, {
          nav: { brand: name },
          footer: {
            title: `${name} - ${tagline}`,
            copyright: `© 2026 ${name} - ${tagline}`,
          },
          home: { title: name },
        })
      }
    }
  } catch {
    // Ignore optional project-name override failures.
  }
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('storage', handleAuthStateChange)
  if (revealObserver) revealObserver.disconnect()
})

const antTheme = {
  algorithm: theme.defaultAlgorithm,
  token: {
    colorPrimary: '#7f1d1d',
    colorPrimaryHover: '#991b1b',
    colorPrimaryActive: '#b91c1c',
    borderRadius: 6,
  },
}

function setLocale(code) {
  setI18nLocale(code)
  locale.value = code
}
</script>

<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  html { scroll-behavior: smooth; }
  body {
    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
    background: var(--bg-primary);
    color: var(--text-primary);
    line-height: 1.6;
    -webkit-font-smoothing: antialiased;
    -moz-osx-font-smoothing: grayscale;
  }

  .header {
    position: sticky;
    top: 0;
    z-index: 100;
    background: linear-gradient(to right, #7f1d1d, #991b1b);
    transition: background var(--transition-base), box-shadow var(--transition-base);
  }
  .header.scrolled {
    background: rgba(255, 255, 255, 0.92);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    box-shadow: var(--shadow-md);
  }
  .header-banner {
    text-align: center;
    padding: 0.4rem;
    font-size: 0.8rem;
    color: rgba(255,255,255,0.85);
    background: rgba(0,0,0,0.15);
    transition: all var(--transition-base);
    overflow: hidden;
  }
  .header.scrolled .header-banner {
    max-height: 0;
    padding: 0;
    opacity: 0;
  }

  .nav-wrap {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 0.875rem 0;
    transition: padding var(--transition-base);
  }
  .header.scrolled .nav-wrap {
    padding: 0.6rem 0;
  }

  .nav-brand {
    font-size: 1.25rem;
    font-weight: 700;
    color: #fff;
    text-decoration: none;
    letter-spacing: 0.5px;
    transition: color var(--transition-base);
  }
  .header.scrolled .nav-brand {
    color: var(--xjred);
  }

  .nav-links {
    display: flex;
    gap: 1.25rem;
    align-items: center;
    flex-wrap: wrap;
  }
  .nav-links a {
    color: #fff;
    text-decoration: none;
    font-size: 0.9rem;
    font-weight: 500;
    transition: color var(--transition-fast);
    position: relative;
  }
  .header.scrolled .nav-links a {
    color: var(--text-secondary);
  }
  .nav-links a::after {
    content: '';
    position: absolute;
    bottom: -4px;
    left: 0;
    width: 0;
    height: 2px;
    background: var(--xjgold);
    border-radius: 1px;
    transition: width var(--transition-base);
  }
  .nav-links a:hover::after,
  .nav-links a.router-link-active::after {
    width: 100%;
  }
  .nav-links a:hover,
  .nav-links a.router-link-active {
    color: #fde047;
  }
  .header.scrolled .nav-links a:hover,
  .header.scrolled .nav-links a.router-link-active {
    color: var(--xjred);
  }

  .nav-button {
    padding: 0.35rem 0.75rem;
    border: 1px solid rgba(255,255,255,0.4);
    border-radius: var(--radius-sm);
    color: #fff;
    background: transparent;
    font-size: 0.85rem;
    transition: all var(--transition-fast);
  }
  .nav-button:hover {
    background: #fff;
    color: var(--xjred);
    border-color: #fff;
  }
  .header.scrolled .nav-button {
    border-color: var(--xjred);
    color: var(--xjred);
  }
  .header.scrolled .nav-button:hover {
    background: var(--xjred);
    color: #fff;
  }

  .lang-switcher {
    display: inline-flex;
    align-items: center;
    gap: 0.25rem;
    margin-left: 0.5rem;
  }
  .lang-switcher .ant-btn {
    color: rgba(255,255,255,0.9);
    min-width: auto;
    padding: 0 0.4rem;
    font-size: 0.8rem;
  }
  .header.scrolled .lang-switcher .ant-btn {
    color: var(--text-secondary);
  }
  .lang-switcher .ant-btn:hover,
  .lang-switcher .ant-btn.active {
    color: #fde047;
  }
  .header.scrolled .lang-switcher .ant-btn:hover,
  .header.scrolled .lang-switcher .ant-btn.active {
    color: var(--xjred);
  }
  .lang-sep {
    color: rgba(255,255,255,0.45);
    font-size: 0.75rem;
  }
  .header.scrolled .lang-sep {
    color: var(--text-muted);
  }

  .main {
    min-height: calc(100vh - 180px);
    background: var(--bg-primary);
  }
  .main.admin-main {
    min-height: 100vh;
    padding: 0;
    margin: 0;
  }

  .footer {
    background: linear-gradient(135deg, #5c1515 0%, #7f1d1d 100%);
    padding: 3rem 0 1.25rem;
    margin-top: 0;
  }
  .footer-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
    gap: 2.5rem;
    margin-bottom: 2rem;
  }
  .footer-section h3 {
    margin-bottom: 1rem;
    font-size: 1.1rem;
    color: #fff;
    font-weight: 600;
  }
  .footer-section h4 {
    margin-bottom: 0.75rem;
    font-size: 0.95rem;
    color: var(--xjgold);
    font-weight: 500;
    letter-spacing: 0.5px;
  }
  .footer-section ul { list-style: none; }
  .footer-section li { margin-bottom: 0.4rem; }
  .footer-section a {
    color: rgba(255,255,255,0.75);
    text-decoration: none;
    font-size: 0.875rem;
    transition: color var(--transition-fast), padding-left var(--transition-fast);
  }
  .footer-section a:hover {
    color: #fff;
    padding-left: 4px;
  }
  .footer-section p {
    color: rgba(255,255,255,0.65);
    font-size: 0.875rem;
    margin-bottom: 0.35rem;
    line-height: 1.7;
  }
  .footer-bottom {
    border-top: 1px solid rgba(255,255,255,0.12);
    padding-top: 1.25rem;
    text-align: center;
  }
  .footer-bottom p {
    color: rgba(255,255,255,0.5);
    font-size: 0.8rem;
  }

  .fade-up-enter-active,
  .fade-up-leave-active {
    transition: opacity 0.25s ease, transform 0.3s ease;
  }
  .fade-up-enter-from {
    opacity: 0;
    transform: translateY(16px);
  }
  .fade-up-leave-to {
    opacity: 0;
    transform: translateY(-8px);
  }
</style>
