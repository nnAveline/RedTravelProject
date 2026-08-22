<template>
  <div class="route-detail-page">
    <section class="content-section">
      <div class="container">
        <a-empty v-if="!route" :description="t('routeDetail.notFound')" />
        <template v-else>
          <div class="route-header">
            <a-button type="link" class="back-link" @click="$router.push('/routes')">{{ t('routeDetail.backToRoutes') }}</a-button>
            <div class="route-title-row">
              <a-input
                v-if="editingName"
                v-model:value="editingNameValue"
                size="large"
                class="route-name-input"
                @press-enter="saveRouteName"
                @blur="saveRouteName"
              />
              <h1 v-else class="route-name" @click="editingName = true">{{ route.name }}</h1>
              <a-button v-if="editingName" type="primary" size="small" @click="saveRouteName">{{ t('routeDetail.saveName') }}</a-button>
              <a-button v-else type="text" size="small" @click="editingName = true">{{ t('routeDetail.editName') }}</a-button>
            </div>
            <p v-if="route.startDate && route.endDate">{{ route.startDate }}{{ t('routeDetail.toDate') }}{{ route.endDate }} · {{ t('routeDetail.placesCount', { n: totalStops }) }}</p>
            <p v-else>{{ t('routeDetail.placesCount', { n: totalStops }) }}</p>
          </div>

          <div v-if="route.reasonable === false && route.suggestion" class="reason-block">
            <span class="reason-label">{{ t('routeDetail.suggestionLabel') }}</span>{{ route.suggestion }}
          </div>

          <!-- AI 建议展示 -->
          <div v-if="route.aiSuggestion" class="ai-suggestion-block">
            <div class="ai-header">
              <span class="ai-icon">🤖</span>
              <span class="ai-label">{{ t('routeDetail.aiSuggestion') }}</span>
            </div>
            <div class="ai-content markdown-body" v-html="renderedAiSuggestion"></div>
          </div>

          <a-spin v-if="loading" :tip="t('common.loading')" />

          <!-- 无 days 时显示一键生成；有 days 时显示刷新 -->
          <div v-if="route.landmarkIds && route.landmarkIds.length > 0" class="generate-refresh-row">
            <template v-if="!route.days || route.days.length === 0">
              <a-typography-text type="secondary" class="date-hint-inline">{{ t('routeDetail.generateHint') }}</a-typography-text>
              <a-form layout="inline" class="inline-dates">
                <a-form-item :label="t('customRoute.departDate')">
                  <input v-model="generateStartDate" type="date" class="ant-input date-input-sm" :min="todayStr" />
                </a-form-item>
                <a-form-item :label="t('customRoute.returnDate')">
                  <input v-model="generateEndDate" type="date" class="ant-input date-input-sm" :min="generateStartDate || todayStr" />
                </a-form-item>
              </a-form>
              <a-button type="primary" size="small" :loading="refreshing" @click="generateFirstTime">{{ t('customRoute.generateBtn') }}</a-button>
            </template>
            <template v-else>
              <a-button type="default" size="small" :loading="refreshing" @click="refreshRoute">{{ t('routeDetail.refresh') }}</a-button>
            </template>
          </div>
          <a-typography-text v-if="route.landmarkIds && route.landmarkIds.length > 0" type="secondary" class="refresh-warning">{{ t('routeDetail.refreshWarning') }}</a-typography-text>

          <!-- 按天展示（一键生成后的结构） -->
          <template v-if="route.days && route.days.length > 0">
            <div v-for="(day, dayIdx) in route.days" :key="day.date" class="day-block">
              <div class="day-header-row">
                <h2 class="day-title">{{ t('routeDetail.dayN', { n: dayIdx + 1 }) }} · {{ formatDate(day.date) }}</h2>
                <div v-if="day.weather" class="day-weather">
                  <span class="weather-text">{{ day.weather.textDay }} {{ day.weather.tempMin }}°/{{ day.weather.tempMax }}°</span>
                  <i :class="`qi-${day.weather.iconDay}`" class="weather-icon-qi"></i>
                </div>
                <p v-else class="weather-placeholder-inline">{{ t('routeDetail.weatherUnavailable') }}</p>
              </div>
              <div class="day-timeline">
                <template v-for="(stop, stopIdx) in day.stops" :key="stop.landmarkId">
                  <div
                    class="sequence-item day-stop"
                    @click="$router.push(`/landmarks/${stop.landmarkId}`)"
                  >
                    <span class="seq-num">{{ stopIdx + 1 }}</span>
                    <div class="card-preview" :style="cardStyle(stop.landmarkId)"></div>
                    <div class="card-info">
                      <h3>{{ landmarkTitles[stop.landmarkId] || stop.landmarkId }}</h3>
                      <p v-if="landmarkBrief[stop.landmarkId]" class="brief">{{ landmarkBrief[stop.landmarkId] }}</p>
                      <p class="visit-time">{{ t('routeDetail.visitMinutes', { n: stop.visitMinutes || 60 }) }}</p>
                      <span class="link-text">{{ t('routeDetail.clickDetail') }}</span>
                    </div>
                  </div>
                  <div v-if="day.segments && day.segments[stopIdx]" class="segment-row">
                    <span class="segment-icon">→</span>
                    <span class="segment-text">
                      {{ t('routeDetail.toLandmark', { name: landmarkTitles[day.segments[stopIdx].to] || day.segments[stopIdx].to }) }}
                      {{ t('routeDetail.km', { km: day.segments[stopIdx].distanceKm, min: day.segments[stopIdx].durationMinutes }) }}，{{ day.segments[stopIdx].transport || t('routeDetail.drive') }}
                    </span>
                  </div>
                </template>
              </div>
            </div>
          </template>

          <!-- 无 days 时按原顺序列表展示 -->
          <div v-else class="landmarks-sequence">
            <div
              v-for="(id, idx) in (route.landmarkIds || [])"
              :key="id"
              class="sequence-item"
              @click="$router.push(`/landmarks/${id}`)"
            >
              <span class="seq-num">{{ idx + 1 }}</span>
              <div class="card-preview" :style="cardStyle(id)"></div>
              <div class="card-info">
                <h3>{{ landmarkTitles[id] || id }}</h3>
                <p v-if="landmarkBrief[id]" class="brief">{{ landmarkBrief[id] }}</p>
                <span class="link-text">{{ t('routeDetail.clickDetail') }}</span>
              </div>
            </div>
          </div>
        </template>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { message } from 'ant-design-vue'
import { marked } from 'marked'
import { getLandmarkDetail } from '../api/landmarks'
import { 
  generateRoute as apiGenerateRoute,
  saveRoute as apiSaveRoute,
  getRouteById as apiGetRouteById
} from '../api/routes'

const { t, locale } = useI18n()

const routeParams = useRoute()
const route = ref(null)
const loading = ref(false)
const refreshing = ref(false)
const editingName = ref(false)
const editingNameValue = ref('')
const landmarkTitles = ref({})
const landmarkBrief = ref({})
const landmarkFolders = ref({})
const imageBase = '/travel'
const todayStr = computed(() => new Date().toISOString().slice(0, 10))
const generateStartDate = ref('')
const generateEndDate = ref('')

const renderedAiSuggestion = computed(() => {
  return route.value?.aiSuggestion ? marked(route.value.aiSuggestion) : ''
})

watch(route, (r) => {
  if (r) {
    editingNameValue.value = r.name
    editingName.value = false
    if (!r.days?.length && r.landmarkIds?.length) {
      generateStartDate.value = r.startDate || todayStr.value
      generateEndDate.value = r.endDate || todayStr.value
    }
  }
}, { immediate: true })

async function generateFirstTime() {
  if (!route.value?.landmarkIds?.length) return
  const start = generateStartDate.value || route.value.startDate || todayStr.value
  const end = generateEndDate.value || route.value.endDate || start
  if (new Date(end) < new Date(start)) {
    message.warning(t('customRoute.generateErrorDatePast'))
    return
  }
  refreshing.value = true
  try {
    const res = await apiGenerateRoute({
      landmarkIds: route.value.landmarkIds,
      startDate: start,
      endDate: end,
      locale: locale.value,
    })
    const updated = {
      ...route.value,
      name: route.value.name,
      startDate: res.startDate,
      endDate: res.endDate,
      days: res.days,
      reasonable: res.reasonable,
      suggestion: res.suggestion,
      aiSuggestion: res.aiSuggestion,
    }
    // 保存到后端
    const saved = await apiSaveRoute(updated)
    route.value = saved
    message.success(t('common.success') || '生成并保存成功')
  } catch (e) {
    console.error('生成失败:', e)
    message.error(t('common.error') || '生成失败')
  } finally {
    refreshing.value = false
  }
}

const imageMap = {
  kurban: '库尔班·吐鲁木纪念馆0.jpg',
  xijun: '中国工农红军西路军总支队纪念馆0.jpg',
  malan: '和硕县马兰红山军博园0.jpg',
  kelamayi: '克拉玛依一号井0.jpg',
  sanwu: '三五九旅屯垦纪念馆0.jpg',
  junken: '新疆兵团军垦博物馆0.jpg',
}

const landmarkImages = ref({})

const totalStops = computed(() => {
  if (!route.value) return 0
  if (route.value.days && route.value.days.length > 0) {
    return route.value.days.reduce((sum, d) => sum + (d.stops?.length || 0), 0)
  }
  return route.value.landmarkIds?.length || 0
})

function cardStyle(id) {
  const customImg = landmarkImages.value[id]
  if (customImg) {
    const finalUrl = customImg.startsWith(imageBase) ? customImg : (customImg.startsWith('/') ? `${imageBase}${customImg}` : `${imageBase}/${customImg}`)
    return { backgroundImage: `url(${finalUrl})` }
  }
  if (imageMap[id]) {
    return { backgroundImage: `url(${imageBase}/images/${imageMap[id]})` }
  }
  const folder = landmarkFolders.value[id]
  if (folder) {
    return { backgroundImage: `url(${imageBase}/images/${encodeURIComponent(folder)}/${encodeURIComponent(folder)}_1.png)` }
  }
  return { backgroundImage: `url(${imageBase}/images/棉棉籽籽主题背景图.jpg)` }
}

function formatDate(ymd) {
  if (!ymd) return ''
  const d = new Date(ymd + 'T00:00:00')
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
}

function collectLandmarkIds() {
  if (!route.value) return []
  if (route.value.days && route.value.days.length > 0) {
    const ids = new Set()
    route.value.days.forEach((d) => (d.stops || []).forEach((s) => ids.add(s.landmarkId)))
    return [...ids]
  }
  return route.value.landmarkIds || []
}

async function saveRouteName() {
  if (!route.value) return
  const name = (editingNameValue.value || '').trim() || route.value.name
  if (name === route.value.name) {
    editingName.value = false
    return
  }
  
  try {
    const updated = { ...route.value, name }
    const saved = await apiSaveRoute(updated)
    route.value = saved
    editingName.value = false
    message.success(t('common.success') || '修改成功')
  } catch (err) {
    console.error('更新路线名失败:', err)
    message.error(t('common.error') || '更新失败')
  }
}

async function refreshRoute() {
  if (!route.value?.landmarkIds?.length || !route.value.startDate || !route.value.endDate) return
  refreshing.value = true
  try {
    const res = await apiGenerateRoute({
      landmarkIds: route.value.landmarkIds,
      startDate: route.value.startDate,
      endDate: route.value.endDate,
      locale: locale.value,
    })
    const updated = {
      ...route.value,
      name: route.value.name,
      startDate: res.startDate,
      endDate: res.endDate,
      days: res.days,
      reasonable: res.reasonable,
      suggestion: res.suggestion,
      aiSuggestion: res.aiSuggestion,
    }
    const saved = await apiSaveRoute(updated)
    route.value = saved
    message.success(t('common.success') || '刷新并保存成功')
  } catch (e) {
    console.error('刷新路线失败:', e)
    message.error(t('common.error') || '刷新失败')
  } finally {
    refreshing.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const data = await apiGetRouteById(routeParams.params.id)
    route.value = data || null
    if (route.value) await fetchLandmarkInfos()
  } catch (err) {
    console.error('加载路线详情失败:', err)
    route.value = null
  } finally {
    loading.value = false
  }
})

async function fetchLandmarkInfos() {
  if (!route.value) return
  loading.value = true
  const ids = collectLandmarkIds()
  const loc = locale.value
  const titles = {}
  const briefs = {}
  const folders = {}
  const images = {}
  try {
    for (const id of ids) {
      try {
        const detail = await getLandmarkDetail(id, loc)
        if (detail) {
          titles[id] = detail.title
          briefs[id] = detail.description?.[0] || detail.value || ''
          folders[id] = detail.folder || ''
          images[id] = detail.mainImage || ''
        } else {
          titles[id] = id
        }
      } catch (e) {
        console.error(`Failed to fetch landmark ${id}:`, e)
        titles[id] = id
      }
    }
    landmarkTitles.value = titles
    landmarkBrief.value = briefs
    landmarkFolders.value = folders
    landmarkImages.value = images
  } catch (e) {
    console.error('fetchLandmarkInfos error:', e)
  } finally {
    loading.value = false
  }
}

watch(locale, () => {
  if (route.value) fetchLandmarkInfos()
})
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 60vh; }
.empty, .loading { text-align: center; padding: 3rem; color: var(--text-tertiary); }
.route-header { margin-bottom: 1.5rem; }
.back-link { color: var(--xjred); text-decoration: none; font-size: 0.95rem; font-weight: 500; }
.back-link:hover { text-decoration: underline; }
.route-title-row { display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; margin: 0.5rem 0 0.25rem; }
.route-title-row .route-name-input { max-width: 320px; }
.route-name { cursor: pointer; color: var(--text-primary); font-size: 1.5rem; margin: 0; font-weight: 700; }
.route-name:hover { text-decoration: underline; }
.route-header h1 { color: var(--text-primary); font-size: 1.5rem; margin: 0; font-weight: 700; }
.route-header p { color: var(--text-tertiary); font-size: 0.95rem; margin: 0; }
.generate-refresh-row { display: flex; align-items: center; gap: 0.75rem; margin-bottom: 0.35rem; flex-wrap: wrap; }
.generate-refresh-row .date-hint-inline { margin-right: 0.5rem; font-size: 0.875rem; }
.generate-refresh-row .inline-dates { margin-bottom: 0; margin-right: 0.5rem; }
.generate-refresh-row .date-input-sm { min-width: 130px; }
.refresh-row { display: flex; align-items: center; gap: 0.75rem; margin-bottom: 0.35rem; }
.weather-text { font-size: 0.875rem; }
.refresh-warning { display: block; font-size: 0.85rem; margin-bottom: 1rem; color: #9ca3af; }
.reason-block { background: #fef3c7; border: 1px solid #f59e0b; border-radius: var(--radius-md); padding: 0.75rem 1rem; margin-bottom: 1rem; font-size: 0.95rem; }
.reason-label { font-weight: 600; color: #92400e; margin-right: 0.35rem; }
.ai-suggestion-block { background: #eff6ff; border: 1px solid #3b82f6; border-radius: var(--radius-md); padding: 1rem; margin-bottom: 1.5rem; }
.ai-header { display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.5rem; }
.ai-icon { font-size: 1.2rem; }
.ai-label { font-weight: 600; color: #1e40af; }
.ai-content { color: #1e3a8a; line-height: 1.6; font-size: 0.95rem; }
.ai-content :deep(p) { margin-bottom: 0.75rem; }
.ai-content :deep(h1), .ai-content :deep(h2), .ai-content :deep(h3) { color: #1e40af; margin-top: 1rem; margin-bottom: 0.5rem; }
.ai-content :deep(ul), .ai-content :deep(ol) { padding-left: 1.5rem; margin-bottom: 0.75rem; }
.ai-content :deep(li) { margin-bottom: 0.25rem; }
.ai-content :deep(strong) { color: #1d4ed8; }
.day-block { background: #fff; border-radius: var(--radius-md); padding: 1.25rem; margin-bottom: 1.5rem; border: 1px solid rgba(0,0,0,0.06); box-shadow: var(--shadow-sm); }
.day-header-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; border-bottom: 1px dashed var(--bg-secondary); padding-bottom: 0.5rem; }
.day-weather { display: flex; align-items: center; gap: 0.5rem; background: var(--bg-secondary); padding: 0.25rem 0.75rem; border-radius: 1rem; }
.weather-text { font-size: 0.9rem; color: var(--text-secondary); }
.weather-icon-qi { font-size: 1.5rem; color: var(--ant-color-primary); line-height: 1; }
.weather-placeholder-inline { color: var(--text-muted); font-size: 0.875rem; margin: 0; }
.day-title { color: var(--text-primary); font-size: 1.2rem; margin: 0; font-weight: 700; }
.day-timeline { display: flex; flex-direction: column; gap: 0; }
.day-stop { margin-bottom: 0; }
.segment-row { display: flex; align-items: center; gap: 0.5rem; padding: 0.5rem 0 0.5rem 2.5rem; color: var(--text-tertiary); font-size: 0.9rem; }
.segment-icon { color: var(--xjred); }
.landmarks-sequence { display: flex; flex-direction: column; gap: 1rem; }
.sequence-item {
  display: flex; align-items: center; gap: 1rem;
  background: #fff; border-radius: var(--radius-md); overflow: hidden;
  border: 1px solid rgba(0,0,0,0.06); cursor: pointer;
  transition: box-shadow var(--transition-base), transform var(--transition-base);
}
.sequence-item:hover { box-shadow: var(--shadow-lg); transform: translateY(-2px); }
.day-timeline .sequence-item { border-radius: var(--radius-sm); }
.seq-num {
  width: 2.5rem; height: 2.5rem; display: flex; align-items: center; justify-content: center;
  background: var(--xjred); color: #fff; font-weight: 700; flex-shrink: 0;
}
.card-preview { width: 160px; height: 100px; flex-shrink: 0; background-size: cover; background-position: center; }
.card-info { flex: 1; padding: 1rem; }
.card-info h3 { color: var(--text-primary); font-size: 1.1rem; margin: 0 0 0.35rem; font-weight: 600; }
.brief { color: var(--text-tertiary); font-size: 0.875rem; line-height: 1.4; margin: 0 0 0.5rem; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.visit-time { color: #059669; font-size: 0.875rem; margin: 0.25rem 0 0.35rem; }
.link-text { font-size: 0.85rem; color: var(--xjred); font-weight: 500; }
</style>
