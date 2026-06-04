<template>
  <div class="home">
    <section class="hero">
      <div class="hero-content">
        <a-typography-title :level="1" class="hero-title">{{ t('home.title') }}</a-typography-title>
        <a-typography-text class="hero-desc">{{ t('home.desc') }}</a-typography-text>
      </div>
    </section>
    <section class="content-section">
      <div class="container">
        <div class="section-header">
          <a-typography-title :level="2" class="section-title">{{ t('home.sectionTitle') }}</a-typography-title>
          <a-typography-text type="secondary">{{ t('home.sectionDesc') }}</a-typography-text>
        </div>
        <div class="intro-text">
          <a-typography-paragraph>
            {{ t('home.intro') }}
          </a-typography-paragraph>
        </div>
        <div class="gallery-grid">
          <a-card
            v-for="item in featuredLandmarks"
            :key="item.id"
            class="gallery-card"
            hoverable
            @click="$router.push(`/landmarks/${item.id}`)"
          >
            <div class="gallery-image" :style="{ backgroundImage: `url(${imageUrl(item)})` }">
            </div>
            <a-card-meta :title="item.title" :description="item.简介 || item.description || t('home.landmarkDefaultDesc')" />
          </a-card>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getLandmarksList } from '../api/landmarks'

const { t, locale } = useI18n()

const imageBase = '/travel'
const featuredLandmarks = ref([])

function imageUrl(item) {
  if (item.folder) return imageBase + '/images/' + encodeURIComponent(item.folder) + '/' + encodeURIComponent(item.folder) + '_1.png'
  return imageBase + '/images/棉棉籽籽主题背景图.jpg'
}

async function fetchLandmarks() {
  try {
    const list = await getLandmarksList(locale.value)
    // 选出有 folder 且 folder 名不为空的前 6 个景点作为展览
    featuredLandmarks.value = list.filter(i => i.folder).slice(0, 6)
  } catch (e) {
    console.error(e)
    featuredLandmarks.value = []
  }
}

onMounted(fetchLandmarks)
watch(locale, fetchLandmarks)
</script>

<style scoped>
.hero {
  min-height: calc(100vh - 85px);
  background: linear-gradient(rgba(0,0,0,0.6), rgba(0,0,0,0.3)),
    url('/images/棉棉籽籽主题背景图.jpg') center center no-repeat;
  background-size: cover;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.hero-title { color: #fde047 !important; margin-bottom: 0.5rem !important; }
.hero-desc { font-size: 1.1rem; color: rgba(255,255,255,0.9); }

.content-section { padding: 3rem 0; background: #fff; }
.section-header { text-align: center; margin-bottom: 2rem; }
.section-title { color: var(--ant-color-primary) !important; margin-bottom: 0.25rem !important; }
.intro-text { max-width: 720px; margin: 0 auto 2rem; line-height: 1.8; }
.intro-text :deep(.ant-typography) { color: rgba(0,0,0,0.85); }

.gallery-grid {
  display: grid;
  gap: 1.5rem;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
}
.gallery-card {
  cursor: pointer;
  transition: transform 0.3s;
  overflow: hidden;
}
.gallery-card:hover { transform: scale(1.02); }
.gallery-image {
  height: 180px;
  margin: -1px -1px 0;
  background-size: cover;
  background-position: center;
}
.gallery-card :deep(.ant-card-meta-title) { color: rgba(0,0,0,0.88); }
.gallery-card :deep(.ant-card-meta-description) { color: rgba(0,0,0,0.65); }
</style>
