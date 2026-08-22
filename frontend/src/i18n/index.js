import { createI18n } from 'vue-i18n'
import zh from './zh'
import en from './en'
import ug from './ug'
import ru from './ru'

const LOCALE_KEY = 'xjred_locale'

export const supportedLocales = [
  { code: 'zh', name: '中文' },
  { code: 'en', name: 'English' },
  { code: 'ug', name: 'ئۇيغۇرچە' },
  { code: 'ru', name: 'Русский' },
]

/** 语言代码列表（由 supportedLocales 派生，单一来源） */
export const localeCodes = supportedLocales.map((l) => l.code)

/** 默认兜底语言代码 */
export const defaultLocale = 'zh'

/** 生成「空的多语言对象」，fill 传字符串或数组 */
export function makeEmptyI18n(fill = '') {
  return Object.fromEntries(localeCodes.map((c) => [c, fill]))
}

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
  messages: { zh, en, ug, ru },
})

export function setLocale(code) {
  i18n.global.locale.value = code
  try {
    localStorage.setItem(LOCALE_KEY, code)
  } catch {}
}

export default i18n
