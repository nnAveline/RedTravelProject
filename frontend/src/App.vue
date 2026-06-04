<template>
  <a-config-provider :theme="antTheme">
    <div class="app">
      <template v-if="!isAdminRoute">
        <header class="header">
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
                  <span v-if="loc.code !== 'ug'" class="lang-sep">|</span>
                </template>
              </span>
            </nav>
          </div>
        </header>
      </template>
      <main class="main" :class="{ 'admin-main': isAdminRoute }">
        <router-view v-slot="{ Component, route: routeMeta }">
          <transition name="fade" mode="out-in">
            <component :is="Component" :key="routeMeta.fullPath" />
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
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { theme } from 'ant-design-vue'
import { supportedLocales, setLocale as setI18nLocale, i18n } from './i18n'
import { getProjectName, getAuthMe } from './api/admin'

const USER_STORAGE_KEY = 'xjred_user'
const isLoggedIn = ref(false)
const isAdmin = ref(false)
function syncLoginState() {
  try {
    isLoggedIn.value = !!localStorage.getItem(USER_STORAGE_KEY)
  } catch {}
}
async function syncAdminState() {
  try {
    const me = await getAuthMe()
    isAdmin.value = !!(me && me.role === 'ADMIN')
  } catch {
    isAdmin.value = false
  }
}
onMounted(async () => {
  syncLoginState()
  syncAdminState()
  try {
    const res = await getProjectName()
    if (res.projectName) {
      window.__projectName = res.projectName
      const desc = '数字化技术解码新疆红色记忆'
      const overrides = {
        nav: { brand: res.projectName },
        footer: {
          title: `${res.projectName}——${desc}`,
          copyright: `© 2026 ${res.projectName}——${desc}`,
        },
        home: { title: res.projectName },
      }
      for (const locale of ['zh', 'en', 'ug']) {
        i18n.global.mergeLocaleMessage(locale, overrides)
      }
    }
  } catch { /* ignore */ }
})
const router = useRouter()
const route = useRoute()
const isAdminRoute = computed(() => route.path.startsWith('/admin'))
router.afterEach(() => {
  syncLoginState()
  syncAdminState()
})

const { t, locale } = useI18n()

// 浅色 + 红色主色（与 header/footer 一致）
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
  body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #fff; color: rgba(0,0,0,0.85); line-height: 1.6; }
  .container { max-width: 1200px; margin: 0 auto; padding: 0 1rem; }

  .header { background: linear-gradient(to right, #7f1d1d, #991b1b); }
  .header-banner { text-align: center; padding: 0.5rem; font-size: 0.875rem; color: rgba(255,255,255,0.9); }
  .nav-wrap { display: flex; justify-content: space-between; align-items: center; padding: 1rem 0; }
  .nav-brand { font-size: 1.25rem; font-weight: bold; color: #fff; text-decoration: none; }
  .nav-links { display: flex; gap: 1rem; align-items: center; flex-wrap: wrap; }
  .nav-links a { color: #fff; text-decoration: none; transition: color 0.3s; }
  .nav-links a:hover, .nav-links a.router-link-active { color: #fde047; }
  .nav-button { padding: 0.4rem 0.75rem; border: 1px solid rgba(255,255,255,0.35); border-radius: 0.5rem; color: #fff; background: transparent; }
  .nav-button:hover { background: #fff; color: #7f1d1d; }
  .lang-switcher { display: inline-flex; align-items: center; gap: 0.25rem; margin-left: 0.5rem; }
  .lang-switcher .ant-btn { color: rgba(255,255,255,0.9); min-width: auto; padding: 0 0.4rem; }
  .lang-switcher .ant-btn:hover, .lang-switcher .ant-btn.active { color: #fde047; }
  .lang-sep { color: rgba(255,255,255,0.5); font-size: 0.8rem; }

  .main { min-height: calc(100vh - 180px); background: #fff; }
  .main.admin-main { min-height: 100vh; padding: 0; margin: 0; }

  .footer { background: #7f1d1d; padding: 2rem 0 1rem; margin-top: 3rem; }
  .footer-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 2rem; margin-bottom: 1.5rem; }
  .footer-section h3, .footer-section h4 { margin-bottom: 0.75rem; font-size: 1rem; color: #fff; }
  .footer-section ul { list-style: none; }
  .footer-section li { margin-bottom: 0.25rem; }
  .footer-section a { color: #fca5a5; text-decoration: none; font-size: 0.875rem; }
  .footer-section a:hover { color: #fff; }
  .footer-section p { color: #fca5a5; font-size: 0.875rem; margin-bottom: 0.25rem; }
  .footer-bottom { border-top: 1px solid #991b1b; padding-top: 1rem; text-align: center; }
  .footer-bottom p { color: #fca5a5; font-size: 0.875rem; }

  .fade-enter-active, .fade-leave-active { transition: opacity 0.2s ease; }
  .fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
