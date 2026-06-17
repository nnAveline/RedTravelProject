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
            <h4><span class="card-icon">📍</span>{{ t('landmarkDetail.location') }}</h4>
            <p>{{ detail.location }}</p>
          </section>
          <section class="card">
            <h4><span class="card-icon">🕐</span>{{ t('landmarkDetail.opening') }}</h4>
            <p>{{ detail.openingHours }}</p>
          </section>
          <section class="card">
            <h4><span class="card-icon">🚗</span>{{ t('landmarkDetail.transport') }}</h4>
            <p>{{ detail.transportation }}</p>
          </section>
          <section class="card">
            <h4><span class="card-icon">⭐</span>{{ t('landmarkDetail.value') }}</h4>
            <p>{{ detail.value }}</p>
          </section>
          <section class="card" v-if="detail.tags?.length">
            <h4><span class="card-icon">🏷️</span>{{ t('landmarkDetail.relatedTopics') }}</h4>
            <div class="taglist">
              <span v-for="t in detail.tags" :key="t" class="tag">{{ t }}</span>
            </div>
          </section>
          <section class="card" v-if="detail.relatedLinks?.length">
            <h4><span class="card-icon">🔗</span>{{ t('landmarkDetail.recommended') }}</h4>
            <ul>
              <li v-for="(link, i) in detail.relatedLinks" :key="i">
                <router-link :to="link.url">{{ link.text }}</router-link>
              </li>
            </ul>
          </section>
        </aside>
      </div>

      <!-- 评价区域 -->
      <div class="container review-section reveal-delay-1">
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
.loading, .error { padding: 3rem; text-align: center; color: var(--text-muted); }
.hero {
  position: relative;
  width: 100%;
  min-height: 400px;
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
  padding: 2rem 1rem 1.5rem;
  background: linear-gradient(transparent, rgba(0,0,0,0.75));
  color: #fff;
  font-size: clamp(1.5rem, 4vw, 2.25rem);
  font-weight: 600;
  text-shadow: 0 2px 8px rgba(0,0,0,0.5);
}
.main-grid {
  display: grid;
  gap: 2.5rem;
  padding: 2.5rem 1rem;
  grid-template-columns: 1fr;
}
@media (min-width: 900px) {
  .main-grid { grid-template-columns: 1fr 320px; }
}
.content { color: var(--text-secondary); }
.content .title {
  color: var(--text-primary);
  margin-bottom: 1.25rem;
  font-size: 1.35rem;
  font-weight: 600;
  padding-bottom: 0.5rem;
  border-bottom: 2px solid var(--bg-secondary);
}
.video-intro { margin-bottom: 1.5rem; }
.video-title { color: var(--xjred); font-size: 1.1rem; margin-bottom: 0.5rem; font-weight: 600; }
.intro-video { width: 100%; max-width: 640px; border-radius: var(--radius-md); border: 1px solid var(--bg-secondary); }
.content p { margin-bottom: 1rem; line-height: 1.8; color: var(--text-secondary); }
.content .dropcap::first-letter { font-size: 2.5rem; color: var(--xjred); float: left; line-height: 1; margin-right: 0.5rem; margin-top: 0.1rem; font-weight: 700; }
.quotes { margin: 1.5rem 0; }
.quote { border-left: 4px solid var(--xjred); padding-left: 1rem; margin-bottom: 0.75rem; color: var(--text-tertiary); font-style: italic; }
.gallery {
  display: grid;
  gap: 0.75rem;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  margin-top: 1rem;
}
.gallery-item { height: 140px; background-size: cover; background-position: center; border-radius: var(--radius-md); transition: transform var(--transition-base); }
.gallery-item:hover { transform: scale(1.03); }
.sidebar .card {
  background: var(--bg-secondary);
  border: none;
  border-radius: var(--radius-md);
  padding: 1.25rem;
  margin-bottom: 1rem;
  transition: transform var(--transition-base), box-shadow var(--transition-base);
}
.sidebar .card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}
.sidebar h4 { color: var(--xjred); font-size: 0.95rem; margin-bottom: 0.75rem; font-weight: 600; display: flex; align-items: center; gap: 0.4rem; }
.card-icon { font-size: 1.1rem; line-height: 1; }

.stats-bar {
  padding: 1rem;
  text-align: center;
  color: var(--text-tertiary);
  font-size: 0.95rem;
  background: var(--bg-secondary);
  border-bottom: 1px solid rgba(0,0,0,0.04);
}

.review-section {
  padding: 2rem 1rem 3rem;
}

.review-title {
  color: var(--text-primary);
  font-size: 1.25rem;
  margin-bottom: 1.25rem;
  border-left: 4px solid var(--xjred);
  padding-left: 0.75rem;
  font-weight: 600;
}

.review-item {
  border-bottom: 1px solid var(--bg-secondary);
  padding: 1.25rem 0;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.review-user {
  font-weight: 600;
  color: var(--text-primary);
}

.review-stars {
  color: #f59e0b;
  letter-spacing: 2px;
}

.review-content {
  color: var(--text-secondary);
  line-height: 1.6;
}

.review-form {
  margin-top: 2rem;
  padding: 1.25rem;
  background: var(--bg-secondary);
  border-radius: var(--radius-md);
}

.review-form h4 {
  color: var(--xjred);
  margin-bottom: 0.75rem;
  font-weight: 600;
}

.rating-input {
  margin-bottom: 0.5rem;
}
.sidebar p { color: var(--text-secondary); font-size: 0.875rem; line-height: 1.6; }
.taglist { display: flex; flex-wrap: wrap; gap: 0.35rem; }
.tag { background: var(--bg-primary); color: var(--text-secondary); padding: 0.3rem 0.7rem; border-radius: var(--radius-sm); font-size: 0.8rem; border: 1px solid rgba(0,0,0,0.06); }
.sidebar ul { list-style: none; }
.sidebar li { margin-bottom: 0.4rem; }
.sidebar a { color: var(--xjred); text-decoration: none; font-size: 0.875rem; font-weight: 500; }
.sidebar a:hover { color: var(--xjred-light); text-decoration: underline; }
</style>
