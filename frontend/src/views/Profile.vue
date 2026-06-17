<template>
  <div class="profile-page">
    <section class="content-section">
      <div class="container narrow">
        <h1 class="page-title">{{ t('profile.title') }}</h1>

        <a-card :title="t('profile.basicInfo')" class="profile-card">
          <div v-if="!editingBasic" class="info-row">
            <span class="info-label">{{ t('profile.nickname') }}</span>
            <span class="info-value">{{ displayName }}</span>
            <a-button type="link" size="small" @click="editingBasic = true">{{ t('profile.editBasic') }}</a-button>
          </div>
          <div v-else class="edit-form">
            <a-form-item :label="t('profile.nickname')">
              <a-input v-model:value="editNickname" :placeholder="t('profile.nickname')" allow-clear />
            </a-form-item>
            <a-form-item>
              <a-button type="primary" size="small" @click="saveBasic">{{ t('profile.save') }}</a-button>
              <a-button size="small" class="ml-1" @click="editingBasic = false">{{ t('common.cancel') }}</a-button>
            </a-form-item>
          </div>
          <div class="info-row">
            <span class="info-label">{{ t('profile.phone') }}</span>
            <span class="info-value">{{ user.phone || '-' }}</span>
          </div>
        </a-card>

        <a-card :title="t('profile.points')" class="profile-card">
          <div class="points-summary">
            <a-statistic :title="t('profile.points')" :value="scoreInfo.totalScore ?? 0" />
            <a-typography-text type="secondary">{{ t('qa.totalScore', { total: scoreInfo.totalScore ?? 0, daily: scoreInfo.dailyScore ?? 0 }) }}</a-typography-text>
          </div>
        </a-card>

        <!-- 积分明细：后端暂无历史记录接口，暂隐藏 -->
        <!-- <a-card :title="t('profile.pointsDetail')" class="profile-card">
          <a-typography-text type="secondary">{{ t('profile.pointsDetailDesc') }}</a-typography-text>
          <a-empty v-if="!pointsDetail.length" :description="t('profile.noPointsRecord')" class="empty-small" />
          <a-list v-else :data-source="pointsDetail" size="small">
            <template #renderItem="{ item }">
              <a-list-item>{{ item.date }} {{ item.desc }} {{ item.points > 0 ? '+' : '' }}{{ item.points }}</a-list-item>
            </template>
          </a-list>
        </a-card> -->

        <a-card :title="t('profile.mall')" class="profile-card">
          <a-typography-text type="secondary">{{ t('profile.mallDesc') }}</a-typography-text>
        </a-card>

        <div class="logout-row">
          <a-button type="primary" danger @click="handleLogout">{{ t('profile.logout') }}</a-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { getQuizScore } from '../api/quiz'
import { logout as apiLogout, getSession } from '../api/auth'
import { clearAuthCache } from '../router'

const USER_STORAGE_KEY = 'xjred_user'

const { t } = useI18n()
const router = useRouter()
const user = ref({})
const loading = ref(false)
const editingBasic = ref(false)
const editNickname = ref('')
const scoreInfo = ref({ totalScore: 0, dailyScore: 0 })
const pointsDetail = ref([])

const displayName = computed(() => (editingBasic.value ? editNickname.value : (user.value.nickname || user.value.username || user.value.phone || '-')))

function loadUser() {
  try {
    const raw = localStorage.getItem(USER_STORAGE_KEY)
    user.value = raw ? JSON.parse(raw) : {}
    editNickname.value = user.value.nickname || user.value.username || ''
  } catch {
    user.value = {}
  }
}

function saveBasic() {
  const name = (editNickname.value || '').trim() || user.value.phone
  user.value.nickname = name
  try {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user.value))
  } catch {}
  editingBasic.value = false
}

async function loadScore() {
  try {
    const res = await getQuizScore()
    scoreInfo.value = { totalScore: res.totalScore ?? 0, dailyScore: res.dailyScore ?? 0 }
  } catch {
    scoreInfo.value = { totalScore: 0, dailyScore: 0 }
  }
}

async function handleLogout() {
  try {
    await apiLogout()
  } catch {}
  try {
    localStorage.removeItem(USER_STORAGE_KEY)
    clearAuthCache()
    window.dispatchEvent(new Event('storage'))
  } catch {}
  router.replace('/login')
}

onMounted(async () => {
  loadUser()
  
  // 核心修复：实时校验 Session 是否真的有效，并同步最新数据
  try {
    loading.value = true
    const session = await getSession()
    // 如果后端返回的 session 有效（包含 userId 或 username）
    if (session && (session.userId || session.username)) {
      // 同步后端最新的 session 数据到本地 user 对象
      user.value = { 
        ...user.value, 
        id: session.userId || user.value.id, 
        phone: session.phone || session.username || user.value.phone 
      }
      // 更新本地缓存，确保页面刷新后依然有数据
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user.value))
      // Session 有效，再加载积分
      loadScore()
    } else {
      throw new Error('Session invalid')
    }
  } catch (err) {
    console.warn('Session check failed, clearing local data:', err)
    // 只有在非 401（比如网络错误）以外的明确失效情况下才清理
    if (err.response?.status === 401 || err.message === 'Session invalid') {
      localStorage.removeItem(USER_STORAGE_KEY)
      clearAuthCache()
      window.dispatchEvent(new Event('storage'))
      router.replace('/login')
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.profile-page { padding: 2rem 0; min-height: 60vh; }
.narrow { max-width: 560px; margin: 0 auto; }
.page-title { color: var(--text-primary); font-size: 1.75rem; text-align: center; margin-bottom: 1.5rem; font-weight: 700; }
.profile-card { margin-bottom: 1.25rem; }
.info-row { display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.75rem; }
.info-label { min-width: 72px; color: rgba(0,0,0,0.65); }
.info-value { flex: 1; }
.edit-form { margin-bottom: 0.75rem; }
.ml-1 { margin-left: 0.5rem; }
.points-summary { margin-bottom: 0.5rem; }
.empty-small { padding: 1rem 0; }
.logout-row { margin-top: 2rem; text-align: center; }
</style>
