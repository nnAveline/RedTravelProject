<template>
  <div class="landmarks-page">
    <section class="content-section">
      <div class="container">
        <div class="section-header ">
          <a-typography-title :level="2" class="section-title">{{ t('landmarks.title') }}</a-typography-title>
          <a-typography-text type="secondary">{{ t('landmarks.subtitle', { count: filteredList.length }) }}</a-typography-text>
          <div class="search-wrap">
            <a-input-search
              v-model:value="searchQuery"
              :placeholder="t('landmarks.searchPlaceholder') || '搜索景点名称、地点或描述...'"
              enter-button
              allow-clear
              size="large"
              @search="handleSearch"
            />
          </div>
        </div>
        <a-spin :spinning="loading" :tip="t('common.loading')">
          <a-empty v-if="!loading && filteredList.length === 0" :description="t('landmarks.noData')" />
          <div v-else class="gallery-grid reveal-delay-1">
            <a-card
              v-for="item in filteredList"
              :key="item.id"
              class="landmark-card"
              hoverable
              @click="$router.push(`/landmarks/${item.id}`)"
            >
              <div class="card-image" :style="cardImageStyle(item)" />
              <a-card-meta :title="item.title">
                <template #description>
                  <div class="card-meta">
                    <a-typography-text type="secondary">📍 {{ item.location }}</a-typography-text>
                    <a-typography-paragraph type="secondary" :ellipsis="{ rows: 2 }">{{ item.简介 || item.description || t('landmarks.defaultDesc') }}</a-typography-paragraph>
                    <div class="tags">
                      <a-tag v-for="t in (item.tags || []).slice(0, 3)" :key="t">{{ t }}</a-tag>
                    </div>
                  </div>
                </template>
              </a-card-meta>
            </a-card>
          </div>
        </a-spin>
      </div>
    </section>
    <AdminFloatingBtn to="/admin/landmarks" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getLandmarksList } from '../api/landmarks'
import AdminFloatingBtn from '../components/AdminFloatingBtn.vue'

const { t, locale } = useI18n()

const list = ref([])
const loading = ref(true)
const searchQuery = ref('')
const imageBase = '/travel'

// 过滤后的列表
const filteredList = computed(() => {
  const query = searchQuery.value.trim().toLowerCase()
  if (!query) return list.value
  return list.value.filter(item => {
    const title = (item.title || '').toLowerCase()
    const location = (item.location || '').toLowerCase()
    const desc = (item.简介 || item.description || '').toLowerCase()
    const tags = (item.tags || []).join(',').toLowerCase()
    return title.includes(query) || location.includes(query) || desc.includes(query) || tags.includes(query)
  })
})



function cardImageStyle(item) {
  let img
  if (item.coverImage || item.mainImage || item.images?.length || item.gallery?.length) {
    img = assetUrl(item.coverImage || item.mainImage || item.images?.find?.((image) => image.cover)?.url || item.images?.[0]?.url || item.gallery?.[0]?.src)
  } else if (item.folder) {
    img = `${imageBase}/images/${encodeURIComponent(item.folder)}/${encodeURIComponent(item.folder)}_1.png`
  } else {
    img = `${imageBase}/images/棉棉籽籽主题背景图.jpg`
  }
  return { backgroundImage: `url(${img})` }
}

function assetUrl(path) {
  if (!path) return ''
  const normalized = String(path).replace(/\\/g, '/')
  if (normalized.startsWith('http')) return normalized
  if (normalized.startsWith(imageBase)) return normalized
  return imageBase + (normalized.startsWith('/') ? normalized : '/' + normalized)
}

async function fetchList() {
  loading.value = true
  try {
    list.value = await getLandmarksList(locale.value)
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  // 搜索逻辑已通过 computed 实现
}

onMounted(fetchList)
watch(locale, fetchList)
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 60vh; }
.search-wrap { max-width: 600px; margin: 1.5rem auto 0; }

.gallery-grid {
  display: grid;
  gap: 2rem;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
}
.landmark-card {
  cursor: pointer;
  transition: transform var(--transition-base), box-shadow var(--transition-base);
  overflow: hidden;
  border-radius: var(--radius-lg);
  z-index: 1;
}
.landmark-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
  z-index: 10;
}
.card-image {
  aspect-ratio: 4 / 3;
  margin: -1px -1px 0;
  background-size: cover;
  background-position: center;
  transition: transform var(--transition-slow);
  transform-origin: center bottom;
}
.landmark-card:hover .card-image { transform: scale(1.08); }
.card-meta { margin-top: 0.25rem; }
.landmark-card :deep(.ant-card-meta-title) { color: var(--text-primary); font-weight: 600; }
.landmark-card :deep(.ant-card-meta-description) { color: var(--text-secondary); }
.tags { margin-top: 0.75rem; display: flex; flex-wrap: wrap; gap: 0.4rem; }
.tags :deep(.ant-tag) {
  background: var(--bg-secondary);
  border-color: transparent;
  color: var(--text-secondary);
  font-size: 0.8rem;
  padding: 0 0.6rem;
  border-radius: var(--radius-sm);
}
</style>
