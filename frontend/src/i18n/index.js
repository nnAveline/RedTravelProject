import { createI18n } from 'vue-i18n'
import zh from './zh'
import en from './en'
import ug from './ug'

const LOCALE_KEY = 'xjred_locale'

export const supportedLocales = [
  { code: 'zh', name: '中文' },
  { code: 'en', name: 'English' },
  { code: 'ug', name: 'ئۇيغۇرچە' },
]

function getSavedLocale() {
  try {
    return localStorage.getItem(LOCALE_KEY) || 'zh'
  } catch {
    return 'zh'
  }
}

export const i18n = createI18n({
  legacy: false,
  locale: getSavedLocale(),
  fallbackLocale: 'zh',
  messages: { zh, en, ug },
})

export function setLocale(code) {
  i18n.global.locale.value = code
  try {
    localStorage.setItem(LOCALE_KEY, code)
  } catch {}
}

export default i18n
