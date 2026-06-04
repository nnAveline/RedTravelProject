<template>
  <div class="detail-page">
    <div v-if="loading" class="container"><a-spin size="large" :tip="t('common.loading')" /></div>
    <a-empty v-else-if="!detail" class="container" :description="t('landmarkDetail.notFound')" />
    <template v-else>
      <section class="hero">
        <img :src="assetUrl(detail.mainImage)" :alt="detail.title" class="hero-img" />
        <h1 class="hero-title">{{ detail.title }}</h1>
      </section>
      <div class="container stats-bar" v-if="detail.clickCount !== undefined || detail.avgRating !== undefined">
        <a-space size="large">
          <span>👁 {{ detail.clickCount || 0 }} 次浏览</span>
          <span>⭐ {{ detail.avgRating || 0 }} ({{ detail.ratingCount || 0 }} 评价)</span>
        </a-space>
      </div>
      <div class="container main-grid">
        <article class="content">
          <h2 class="title">{{ t('landmarkDetail.introTitle') }}</h2>
          <div v-if="detail.videoUrl" class="video-intro">
            <h3 class="video-title">{{ t('landmarkDetail.videoTitle') }}</h3>
            <video
              :src="assetUrl(detail.videoUrl)"
              controls
              preload="metadata"
              class="intro-video"
            ></video>
          </div>
          <p v-for="(p, i) in detail.description" :key="i" :class="{ dropcap: i === 0 }">{{ p }}</p>
          <div v-if="detail.quotes?.length" class="quotes">
            <div v-for="(q, i) in detail.quotes" :key="i" class="quote"><p>{{ q }}</p></div>
          </div>
          <h2 class="title">{{ t('landmarkDetail.galleryTitle') }}</h2>
          <div class="gallery">
            <div
              v-for="(img, i) in detail.gallery"
              :key="i"
              class="gallery-item"
              :style="{ backgroundImage: `url(${assetUrl(img.src)})` }"
            />
          </div>
        </article>
        <aside class="sidebar">
          <section class="card">
            <h4>{{ t('landmarkDetail.location') }}</h4>
            <p>{{ detail.location }}</p>
          </section>
          <section class="card">
            <h4>{{ t('landmarkDetail.opening') }}</h4>
            <p>{{ detail.openingHours }}</p>
          </section>
          <section class="card">
            <h4>{{ t('landmarkDetail.transport') }}</h4>
            <p>{{ detail.transportation }}</p>
          </section>
          <section class="card">
            <h4>{{ t('landmarkDetail.value') }}</h4>
            <p>{{ detail.value }}</p>
          </section>
          <section class="card" v-if="detail.tags?.length">
            <h4>{{ t('landmarkDetail.relatedTopics') }}</h4>
            <div class="taglist">
              <span v-for="t in detail.tags" :key="t" class="tag">{{ t }}</span>
            </div>
          </section>
          <section class="card" v-if="detail.relatedLinks?.length">
            <h4>{{ t('landmarkDetail.recommended') }}</h4>
            <ul>
              <li v-for="(link, i) in detail.relatedLinks" :key="i">
                <router-link :to="link.url">{{ link.text }}</router-link>
              </li>
            </ul>
          </section>
        </aside>
      </div>

      <!-- 评价区域 -->
      <div class="container review-section">
        <h2 class="review-title">游客评价</h2>
        <a-spin v-if="reviewLoading" />
        <template v-else>
          <div v-if="reviews.length === 0" style="color:#9ca3af;padding:1rem 0;">暂无评价，来说说你的感受吧</div>
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="review-header">
              <span class="review-user">{{ r.username }}</span>
              <span class="review-stars">{{ '★'.repeat(r.rating) }}{{ '☆'.repeat(5 - r.rating) }}</span>
            </div>
            <p class="review-content" v-if="r.content">{{ r.content }}</p>
          </div>
        </template>
        <div class="review-form">
          <h4>写评价</h4>
          <div class="rating-input">
            <a-rate v-model:value="myRating" :count="5" />
          </div>
          <a-textarea v-model:value="myContent" placeholder="分享你的参观感受..." :rows="3" />
          <a-button type="primary" :loading="submitting" @click="submitReview" style="margin-top:8px">提交评价</a-button>
        </div>
      </div>
    </template>
    <AdminFloatingBtn :to="`/admin/landmarks/${route.params.id}`" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { getLandmarkDetail, getReviews, submitReview as submitReviewApi } from '../api/landmarks'
import { message } from 'ant-design-vue'
import AdminFloatingBtn from '../components/AdminFloatingBtn.vue'

const { t, locale } = useI18n()

const route = useRoute()
const imageBase = '/travel'
/** 资源 URL：API 返回的 path 若已以 / 或 http 开头则直接用，否则拼上 imageBase */
function assetUrl(path) {
  if (!path) return ''
  const normalized = String(path).replace(/\\/g, '/')
  if (normalized.startsWith('http')) return normalized
  if (normalized.startsWith(imageBase)) return normalized
  return imageBase + (normalized.startsWith('/') ? normalized : '/' + normalized)
}
const detail = ref(null)
const loading = ref(true)

async function fetchDetail() {
  const id = route.params.id
  if (!id) return
  loading.value = true
  try {
    const data = await getLandmarkDetail(id, locale.value)
    if (data) {
      if (!data.mainImage && data.coverImage) {
        data.mainImage = data.coverImage
      }
      if ((!data.gallery || data.gallery.length === 0) && data.images?.length) {
        data.gallery = data.images.map((img) => ({
          src: typeof img === 'string' ? img : img.url || img.src,
          alt: img.altText || img.alt,
        })).filter((img) => img.src)
      }
      if (!data.mainImage && data.images?.length) {
        const cover = data.images.find?.((img) => img.cover) || data.images[0]
        data.mainImage = typeof cover === 'string' ? cover : cover.url || cover.src
      }
      if (!data.mainImage) {
        const folder = data.folder || data.title
        if (folder) {
          // 按照您的要求拼接：/images/景点名/景点名_1.png
          data.mainImage = `/images/${folder}/${folder}_1.png`
        }
      }

      // 如果后端没有返回 gallery，则根据“景点名/景点名_n.png”规则自动生成最多3张
      if (!data.gallery || data.gallery.length === 0) {
        const folder = data.folder || data.title
        if (folder) {
          data.gallery = [1, 2, 3].map(n => ({
            src: `/images/${folder}/${folder}_${n}.png`
          }))
        }
      }
    }
    detail.value = data
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(fetchDetail)
watch([() => route.params.id, locale], fetchDetail)

// 评价相关
const reviews = ref([])
const reviewLoading = ref(false)
const myRating = ref(5)
const myContent = ref('')
const submitting = ref(false)

async function fetchReviews() {
  const id = route.params.id
  if (!id) return
  reviewLoading.value = true
  try {
    reviews.value = await getReviews(id)
  } catch (e) {
    console.error(e)
  } finally {
    reviewLoading.value = false
  }
}

async function submitReview() {
  const id = route.params.id
  if (!id) return
  submitting.value = true
  try {
    await submitReviewApi(id, myRating.value, myContent.value)
    message.success('评价已提交')
    myContent.value = ''
    myRating.value = 5
    await fetchReviews()
    await fetchDetail()
  } catch (e) {
    message.error(e.response?.data?.error || '提交失败，请先登录')
  } finally {
    submitting.value = false
  }
}

watch(() => route.params.id, fetchReviews)
onMounted(fetchReviews)
</script>

<style scoped>
.detail-page { min-height: 60vh; }
.loading, .error { padding: 3rem; text-align: center; color: #9ca3af; }
.hero {
  position: relative;
  width: 100%;
  min-height: 700px;
  height: 50vh;
  max-height: 560px;
  overflow: hidden;
}
.hero-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
  display: block;
}
.hero-title {
  position: absolute; bottom: 0; left: 0; right: 0;
  padding: 1.5rem 1rem; background: linear-gradient(transparent, rgba(0,0,0,0.8));
  color: #fde047; font-size: 1.75rem;
}
.main-grid {
  display: grid;
  gap: 2rem;
  padding: 2rem 1rem;
  grid-template-columns: 1fr;
}
@media (min-width: 900px) {
  .main-grid { grid-template-columns: 1fr 320px; }
}
.content { color: #374151; }
.content .title { color: #7f1d1d; margin-bottom: 1rem; font-size: 1.25rem; }
.video-intro { margin-bottom: 1.5rem; }
.video-title { color: #7f1d1d; font-size: 1.1rem; margin-bottom: 0.5rem; }
.intro-video { width: 100%; max-width: 640px; border-radius: 0.5rem; border: 1px solid #e5e7eb; }
.content p { margin-bottom: 1rem; line-height: 1.7; }
.content .dropcap::first-letter { font-size: 2rem; color: #7f1d1d; }
.quotes { margin: 1rem 0; }
.quote { border-left: 4px solid #7f1d1d; padding-left: 1rem; margin-bottom: 0.75rem; color: #6b7280; }
.gallery {
  display: grid;
  gap: 0.75rem;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  margin-top: 1rem;
}
.gallery-item { height: 140px; background-size: cover; background-position: center; border-radius: 0.5rem; }
.sidebar .card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 0.5rem;
  padding: 1rem;
  margin-bottom: 1rem;
}
.sidebar h4 { color: #7f1d1d; font-size: 0.95rem; margin-bottom: 0.5rem; }

.stats-bar {
  padding: 0.75rem 1rem;
  text-align: center;
  color: #6b7280;
  font-size: 0.95rem;
  border-bottom: 1px solid #e5e7eb;
}

.review-section {
  padding: 2rem 1rem 3rem;
}

.review-title {
  color: #7f1d1d;
  font-size: 1.25rem;
  margin-bottom: 1rem;
  border-left: 4px solid #7f1d1d;
  padding-left: 0.75rem;
}

.review-item {
  border-bottom: 1px solid #f3f4f6;
  padding: 1rem 0;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.review-user {
  font-weight: 600;
  color: #374151;
}

.review-stars {
  color: #f59e0b;
  letter-spacing: 2px;
}

.review-content {
  color: #6b7280;
  line-height: 1.6;
}

.review-form {
  margin-top: 2rem;
  padding: 1rem;
  background: #f9fafb;
  border-radius: 0.5rem;
}

.review-form h4 {
  color: #7f1d1d;
  margin-bottom: 0.75rem;
}

.rating-input {
  margin-bottom: 0.5rem;
}
.sidebar p { color: #6b7280; font-size: 0.875rem; }
.taglist { display: flex; flex-wrap: wrap; gap: 0.35rem; }
.tag { background: #f3f4f6; color: #374151; padding: 0.25rem 0.6rem; border-radius: 0.25rem; font-size: 0.8rem; }
.sidebar ul { list-style: none; }
.sidebar li { margin-bottom: 0.35rem; }
.sidebar a { color: #7f1d1d; text-decoration: none; font-size: 0.875rem; }
.sidebar a:hover { color: #991b1b; }
</style>
