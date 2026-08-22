<template>
  <div class="login-page">
    <section class="content-section">
      <div class="container narrow">
        <a-card class="login-card reveal">
          <template #title>
            <a-radio-group v-model:value="mode" button-style="solid" size="large" class="mode-tabs">
              <a-radio-button value="login">{{ t('login.tabLogin') }}</a-radio-button>
              <a-radio-button value="register">{{ t('login.tabRegister') }}</a-radio-button>
              <a-radio-button value="forgot">{{ t('login.tabForgot') }}</a-radio-button>
            </a-radio-group>
          </template>
          <a-typography-text type="secondary" class="hint">{{ modeHint }}</a-typography-text>
          <a-form layout="vertical" class="login-form">
            <a-form-item :label="t('login.phone')" name="phone">
              <a-input v-model:value="phone" :placeholder="t('login.phonePlaceholder')" size="large" allow-clear />
            </a-form-item>
            <a-form-item :label="mode === 'forgot' ? t('login.newPassword') : t('login.password')" name="password">
              <a-input-password v-model:value="password" :placeholder="mode === 'forgot' ? t('login.newPasswordPlaceholder') : t('login.passwordPlaceholder')" size="large" allow-clear />
            </a-form-item>
            <a-form-item v-if="mode === 'register' || mode === 'forgot'" :label="t('login.confirmPassword')" name="confirmPassword">
              <a-input-password v-model:value="confirmPassword" :placeholder="t('login.confirmPlaceholder')" size="large" allow-clear />
            </a-form-item>
            <a-form-item>
              <a-button type="primary" block size="large" :loading="loading" @click="handleSubmit">
                {{ submitText }}
              </a-button>
            </a-form-item>
            <a-typography-text v-if="loginError" type="danger" class="error-msg">{{ loginError }}</a-typography-text>
            <a-typography-text v-if="successMsg" type="success" class="success-msg">{{ successMsg }}</a-typography-text>
          </a-form>
        </a-card>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { login as apiLogin, register as apiRegister, resetPassword as apiResetPassword } from '../api/auth'
import { clearAuthCache } from '../router'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const mode = ref('login') // 'login' | 'register' | 'forgot'
const phone = ref('')
const password = ref('')
const confirmPassword = ref('')
const loading = ref(false)
const loginError = ref('')
const successMsg = ref('')

const USER_STORAGE_KEY = 'xjred_user'

const modeHint = computed(() => {
  if (mode.value === 'register') return t('login.registerHint')
  if (mode.value === 'forgot') return t('login.forgotHint')
  return t('login.hint')
})

const submitText = computed(() => {
  if (mode.value === 'register') return t('login.submitRegister')
  if (mode.value === 'forgot') return t('login.submitReset')
  return t('login.submit')
})

async function handleSubmit() {
  loginError.value = ''
  successMsg.value = ''
  const p = (phone.value || '').trim()
  const pw = (password.value || '').trim()
  const cp = (confirmPassword.value || '').trim()
  if (!p) {
    loginError.value = t('login.phoneRequired')
    return
  }
  if (!/^1\d{10}$/.test(p)) {
    loginError.value = t('login.phoneInvalid')
    return
  }
  if (!pw) {
    loginError.value = t('login.passwordRequired')
    return
  }
  if (mode.value === 'register' || mode.value === 'forgot') {
    if (!cp) {
      loginError.value = t('login.confirmRequired')
      return
    }
    if (pw !== cp) {
      loginError.value = t('login.passwordMismatch')
      return
    }
  }
  loading.value = true
  try {
    let res
    if (mode.value === 'register') {
      res = await apiRegister(p, pw)
    } else if (mode.value === 'forgot') {
      res = await apiResetPassword(p, pw)
    } else {
      res = await apiLogin(p, pw)
    }
    
    if (res.code === 200) {
      if (mode.value === 'forgot') {
        successMsg.value = res.message || t('login.resetSuccess')
        password.value = ''
        confirmPassword.value = ''
        setTimeout(() => { mode.value = 'login' }, 1500)
      } else if (res.user) {
        try {
          localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(res.user))
        } catch {}
        clearAuthCache()
        window.dispatchEvent(new Event('storage'))
        const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
        router.replace(redirect && redirect.startsWith('/') ? redirect : '/profile')
      }
    } else {
      loginError.value = res.message || t('login.failed')
    }
  } catch (e) {
    console.error(e)
    loginError.value = e.response?.data?.message || t('login.failed')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.content-section {
  padding: 3rem 0;
  min-height: 100vh;
  display: flex;
  align-items: center;
  background: linear-gradient(rgba(26,10,10,0.75), rgba(26,10,10,0.6)),
    url('/travel/images/棉棉籽籽主题背景图.jpg') center center no-repeat;
  background-size: cover;
}
.narrow { max-width: 420px; margin: 0 auto; width: 100%; }
.login-card {
  border-radius: var(--radius-lg);
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  box-shadow: var(--shadow-xl);
  border: 1px solid rgba(255,255,255,0.3);
}
.mode-tabs { width: 100%; display: flex; }
.mode-tabs :deep(.ant-radio-button-wrapper) { flex: 1; text-align: center; font-size: 0.9rem; }
.hint { display: block; margin-bottom: 1.25rem; font-size: 0.9rem; }
.login-form { margin-top: 0.5rem; }
.error-msg { display: block; margin-top: 0.75rem; font-size: 0.9rem; }
.success-msg { display: block; margin-top: 0.75rem; font-size: 0.9rem; }
</style>
