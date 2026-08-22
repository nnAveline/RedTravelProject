<template>
  <div class="custom-route-page">
    <section class="content-section">
      <div class="container">
        <div class="section-header ">
          <a-typography-title :level="2" class="section-title">{{ t('customRoute.title') }}</a-typography-title>
          <a-typography-text type="secondary">{{ t('customRoute.subtitle') }}</a-typography-text>
        </div>

        <div class="route-builder  reveal-delay-1">
          <a-card :title="t('customRoute.optionalTitle')" class="panel landmarks-panel">
            <template #extra>
              <div class="panel-header-extra">
                <a-input-search
                  v-model:value="landmarkSearchQuery"
                  :placeholder="t('common.search') || '搜索...'"
                  size="small"
                  allow-clear
                  class="panel-search"
                />
                <a-typography-text type="secondary" class="hint">{{ t('customRoute.hint') }}</a-typography-text>
              </div>
            </template>
            <a-spin :spinning="landmarksLoading" :tip="t('common.loading')">
              <a-empty v-if="!landmarksLoading && filteredLandmarks.length === 0" :description="t('customRoute.noLandmarks')" />
              <ul v-else class="landmark-list">
                <li
                  v-for="item in filteredLandmarks"
                  :key="item.id"
                  class="landmark-option"
                  :class="{ disabled: selectedIds.has(item.id) }"
                  @click="addToRoute(item)"
                >
                  <span class="name">{{ item.title }}</span>
                  <a-tag v-if="selectedIds.has(item.id)" color="primary">{{ t('customRoute.added') }}</a-tag>
                </li>
              </ul>
            </a-spin>
          </a-card>
          <a-card class="panel route-panel">
            <template #title>
              {{ t('customRoute.myRoute') }} <a-typography-text type="secondary">({{ t('customRoute.placesCount', { n: routeItems.length }) }})</a-typography-text>
            </template>
            <a-empty v-if="routeItems.length === 0" :description="t('customRoute.addFromLeft')" />
            <template v-else>
              <draggable
                v-model="routeItems"
                item-key="id"
                class="route-list"
                handle=".drag-handle"
                ghost-class="route-item-ghost"
              >
                <template #item="{ element, index }">
                  <div class="route-item">
                    <span class="drag-handle" :title="t('customRoute.dragOrder')">⋮⋮</span>
                    <span class="order">{{ index + 1 }}</span>
                    <span class="name">{{ element.title }}</span>
                    <span class="actions">
                      <a-button type="text" size="small" :disabled="index === 0" @click="moveUp(index)">↑</a-button>
                      <a-button type="text" size="small" :disabled="index === routeItems.length - 1" @click="moveDown(index)">↓</a-button>
                      <a-button type="primary" danger size="small" @click="removeFromRoute(element.id)">{{ t('customRoute.remove') }}</a-button>
                    </span>
                  </div>
                </template>
              </draggable>
              <div class="date-row">
                <a-form layout="inline" class="date-form">
                  <a-form-item :label="t('customRoute.departDate')">
                    <input v-model="startDate" type="date" class="ant-input date-input" :min="todayStr" />
                  </a-form-item>
                  <a-form-item :label="t('customRoute.returnDate')">
                    <input v-model="endDate" type="date" class="ant-input date-input" :min="startDate || todayStr" :max="maxEndDateStr || undefined" />
                  </a-form-item>
                </a-form>
                <a-typography-text type="secondary" class="date-hint">{{ t('customRoute.dateRangeHint') }}</a-typography-text>
              </div>
              <a-typography-text v-if="generateError" type="danger" class="generate-error">{{ generateError }}</a-typography-text>
              <div class="action-row">
                <a-button type="primary" size="large" :loading="generating" @click="generateRoute">{{ t('customRoute.generateBtn') }}</a-button>
              </div>
              <div class="save-row">
                <a-input v-model:value="routeName" :placeholder="t('customRoute.routeNamePlaceholder')" allow-clear class="route-name-input" />
                <a-button type="primary" :loading="saving" @click="saveRoute">{{ t('customRoute.saveRoute') }}</a-button>
              </div>
            </template>
          </a-card>
        </div>

        <a-card v-if="savedRoutes.length > 0" :title="t('customRoute.savedRoutes')" class="saved-routes">
          <a-list :data-source="savedRoutes" item-layout="horizontal">
            <template #renderItem="{ item: r }">
              <a-list-item>
                <a-list-item-meta>
                  <template #title>
                    <router-link :to="`/routes/${r.id}`" class="saved-link">{{ r.name }}</router-link>
                  </template>
                  <template #description>
                    <a-typography-text type="secondary">{{ t('customRoute.placesCount', { n: r.landmarkIds.length }) }}</a-typography-text>
                  </template>
                </a-list-item-meta>
                <template #actions>
                  <a-button type="text" danger size="small" @click="deleteRoute(r.id)">{{ t('common.delete') }}</a-button>
                </template>
              </a-list-item>
            </template>
          </a-list>
        </a-card>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { message } from 'ant-design-vue'
import draggable from 'vuedraggable'
import { getLandmarksList } from '../api/landmarks'
import { 
  getRoutesList as apiGetRoutes, 
  saveRoute as apiSaveRoute, 
  deleteRouteById as apiDeleteRoute,
  generateRoute as apiGenerateRoute 
} from '../api/routes'

const { t, locale } = useI18n()
const router = useRouter()

const landmarksList = ref([])
const landmarksLoading = ref(true)
const landmarkSearchQuery = ref('')
const routeItems = ref([])

// 过滤后的地标列表
const filteredLandmarks = computed(() => {
  const query = landmarkSearchQuery.value.trim().toLowerCase()
  if (!query) return landmarksList.value
  return landmarksList.value.filter(item => {
    return (item.title || '').toLowerCase().includes(query) || 
           (item.location || '').toLowerCase().includes(query)
  })
})

const routeName = ref('')
const savedRoutes = ref([])
const startDate = ref('')
const endDate = ref('')
const generating = ref(false)
const saving = ref(false)
const generateError = ref('')

const selectedIds = computed(() => new Set(routeItems.value.map((i) => i.id)))

// 今天 YYYY-MM-DD，用于出发日期 min
const todayStr = computed(() => new Date().toISOString().slice(0, 10))
// 出发日期后一个月（31 天内），用于返回日期 max
const maxEndDateStr = computed(() => {
  const s = startDate.value
  if (!s) return ''
  const d = new Date(s + 'T00:00:00')
  d.setDate(d.getDate() + 30)
  return d.toISOString().slice(0, 10)
})

function addToRoute(item) {
  if (selectedIds.value.has(item.id)) return
  routeItems.value = [...routeItems.value, { id: item.id, title: item.title }]
}

function removeFromRoute(id) {
  routeItems.value = routeItems.value.filter((i) => i.id !== id)
}

function moveUp(idx) {
  if (idx <= 0) return
  const arr = [...routeItems.value]
  ;[arr[idx - 1], arr[idx]] = [arr[idx], arr[idx - 1]]
  routeItems.value = arr
}

function moveDown(idx) {
  if (idx >= routeItems.value.length - 1) return
  const arr = [...routeItems.value]
  ;[arr[idx], arr[idx + 1]] = [arr[idx + 1], arr[idx]]
  routeItems.value = arr
}

async function loadSaved() {
  try {
    const list = await apiGetRoutes()
    savedRoutes.value = list || []
  } catch (err) {
    console.error('加载路线失败:', err)
    savedRoutes.value = []
  }
}

async function saveRoute() {
  const name = (routeName.value || '').trim() || `${t('customRoute.myRoute')} ${new Date().toLocaleDateString()}`
  const landmarkIds = routeItems.value.map((i) => i.id)
  if (landmarkIds.length === 0) {
    message.warning(t('customRoute.addFromLeft'))
    return
  }
  
  const payload = { 
    name, 
    landmarkIds, 
    startDate: startDate.value || undefined, 
    endDate: endDate.value || undefined 
  }
  
  saving.value = true
  try {
    const saved = await apiSaveRoute(payload)
    savedRoutes.value = [saved, ...savedRoutes.value]
    routeName.value = ''
    routeItems.value = []
    startDate.value = ''
    endDate.value = ''
    message.success(t('common.success') || '保存成功')
  } catch (err) {
    console.error('保存路线失败:', err)
    if (err?.response?.status === 401) {
      message.error(t('customRoute.loginRequired'))
      router.push('/login')
    } else {
      message.error(t('common.error') || '保存失败')
    }
  } finally {
    saving.value = false
  }
}

async function generateRoute() {
  const landmarkIds = routeItems.value.map((i) => i.id)
  if (landmarkIds.length === 0) {
    message.warning(t('customRoute.addFromLeft'))
    return
  }
  const today = new Date().toISOString().slice(0, 10)
  let s = startDate.value || today
  let e = endDate.value || s
  if (new Date(e) < new Date(s)) e = s
  if (new Date(s) < new Date(today)) {
    generateError.value = t('customRoute.generateErrorDatePast')
    message.warning(generateError.value)
    return
  }
  const startD = new Date(s + 'T00:00:00')
  const endD = new Date(e + 'T00:00:00')
  const daysDiff = Math.round((endD - startD) / 86400000) + 1
  if (daysDiff > 31) {
    generateError.value = t('customRoute.generateErrorRange')
    message.warning(generateError.value)
    return
  }
  generateError.value = ''
  generating.value = true
  try {
    const res = await apiGenerateRoute({ landmarkIds, startDate: s, endDate: e, locale: locale.value })
    // 生成成功后自动保存
    const saved = await apiSaveRoute(res)
    savedRoutes.value = [saved, ...savedRoutes.value]
    message.success(t('common.success') || '生成成功')
    router.push(`/routes/${saved.id}`)
  }  catch (err) {
    console.error('生成行程详情:', err) // 打印完整错误
  if (err.code === 'ECONNABORTED') {
      message.error(t('customRoute.aiTimeout'))
  } else if (err?.response?.status === 401) {
      message.error(t('customRoute.loginRequired'))
      router.push('/login')
    } else if (err?.response?.status === 400) {
      generateError.value = t('customRoute.generateErrorDatePast') + ' ' + t('customRoute.generateErrorRange')
      message.error(generateError.value)
    } else {
      message.error(t('common.error') || '生成失败')
    }
  } finally {
    generating.value = false
  }
}

async function deleteRoute(id) {
  try {
    await apiDeleteRoute(id)
    savedRoutes.value = savedRoutes.value.filter((r) => r.id !== id)
    message.success(t('common.success') || '删除成功')
  } catch (err) {
    console.error('删除路线失败:', err)
    message.error(t('common.error') || '删除失败')
  }
}

async function fetchLandmarks() {
  landmarksLoading.value = true
  try {
    landmarksList.value = await getLandmarksList(locale.value)
    // 切换语言后，用当前语言的列表更新「我的路线」里已选地点的标题
    if (routeItems.value.length > 0) {
      routeItems.value = routeItems.value.map((item) => {
        const lm = landmarksList.value.find((l) => l.id === item.id)
        return { ...item, title: lm ? lm.title : item.title }
      })
    }
  } catch (e) {
    console.error(e)
  } finally {
    landmarksLoading.value = false
  }
}

onMounted(async () => {
  loadSaved()
  await fetchLandmarks()
})
watch(locale, fetchLandmarks)
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 60vh; }

.route-builder {
  display: grid;
  gap: 1.5rem;
  grid-template-columns: 1fr 1fr;
  margin-bottom: 2rem;
}
@media (max-width: 768px) {
  .route-builder { grid-template-columns: 1fr; }
}
.panel { min-height: 320px; }
.landmarks-panel { background: #fff; }
.route-panel { background: var(--bg-tertiary); }
.route-panel :deep(.ant-card-head) { background: transparent; border-bottom-color: rgba(127,29,29,0.08); }
.panel-header-extra { display: flex; align-items: center; gap: 0.75rem; }
.panel-search { width: 180px; }
.hint { font-size: 0.85rem; }
.landmark-list { list-style: none; margin: 0; padding: 0; max-height: 360px; overflow-y: auto; }
.landmark-option {
  display: flex; justify-content: space-between; align-items: center;
  padding: 0.6rem 0.75rem;
  border-radius: 6px;
  cursor: pointer;
  margin-bottom: 0.35rem;
  border: 1px solid rgba(0,0,0,0.08);
  transition: all 0.2s;
}
.landmark-option:hover:not(.disabled) { border-color: var(--ant-color-primary); background: rgba(127,29,29,0.08); }
.landmark-option.disabled { opacity: 0.6; cursor: default; }

.empty-route { padding: 2rem; text-align: center; }
.route-list { min-height: 120px; }
.drag-handle { cursor: grab; color: rgba(0,0,0,0.45); padding: 0 0.25rem; user-select: none; }
.drag-handle:active { cursor: grabbing; }
.route-item-ghost { opacity: 0.6; }
.route-item {
  display: flex; align-items: center; gap: 0.5rem;
  padding: 0.5rem 0.75rem;
  border: 1px solid rgba(0,0,0,0.08);
  border-radius: 6px;
  margin-bottom: 0.5rem;
  background: #fef2f2;
}
.order { width: 1.5rem; color: var(--ant-color-primary); font-weight: 700; }
.route-item .name { flex: 1; }
.actions { display: flex; gap: 0.25rem; align-items: center; }
.date-row { margin-top: 1rem; }
.date-form { margin-bottom: 0; }
.date-input { min-width: 160px; }
.date-hint { display: block; margin-top: 0.35rem; font-size: 0.85rem; }
.generate-error { display: block; margin-top: 0.5rem; font-size: 0.9rem; }
.action-row { margin-top: 1rem; }
.save-row { margin-top: 1rem; display: flex; gap: 0.5rem; align-items: center; }
.route-name-input { flex: 1; max-width: 280px; }

.saved-routes { margin-top: 1rem; }
.saved-link { color: var(--ant-color-primary); font-weight: 500; }
.saved-link:hover { color: var(--ant-color-primary-hover); }
</style>
