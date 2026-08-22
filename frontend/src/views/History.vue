<template>
  <div class="history-page">
    <section class="content-section">
      <div class="container">
        <div class="section-header ">
          <a-typography-title :level="2" class="section-title">{{ t('history.title') }}</a-typography-title>
          <a-typography-text type="secondary">{{ t('history.subtitle', { count: events.length }) }}</a-typography-text>
        </div>
      </div>

      <a-spin :spinning="loading" :tip="t('common.loading')">
        <div v-if="!loading && events.length === 0" class="container">
          <a-empty :description="t('history.noData')" />
        </div>
        <div v-else class="history-content-layout">
          <div class="side-image left-side">
            <img :src="imageBase + '/images/棉棉1.png'" :alt="t('common.mascotMianmian')" />
          </div>
          <a-timeline class="timeline-wrap">
            <a-timeline-item
              v-for="(evt, idx) in sortedEvents"
              :key="idx"
              :color="'#7f1d1d'"
            >
              <a-card size="small" class="timeline-card" hoverable @click="openDetail(evt)">
                <a-typography-text strong class="year">{{ evt.year }}{{ t('history.yearSuffix') }}</a-typography-text>
                <a-typography-title :level="5" class="evt-title">{{ evt.title }}</a-typography-title>
                <a-typography-paragraph type="secondary" :ellipsis="{ rows: 2 }">{{ evt.desc }}</a-typography-paragraph>
              </a-card>
            </a-timeline-item>
          </a-timeline>
          <div class="side-image right-side">
            <img :src="imageBase + '/images/籽籽1.png'" :alt="t('common.mascotZizi')" />
          </div>
        </div>
      </a-spin>
    </section>

    <a-modal
      v-model:open="modalVisible"
      :title="selectedEvent ? `${selectedEvent.year}${t('history.yearSuffix')} · ${selectedEvent.title}` : ''"
      :footer="null"
      width="560px"
      @cancel="closeDetail"
    >
      <template v-if="selectedEvent">
        <a-typography-paragraph>{{ selectedEvent.desc }}</a-typography-paragraph>
        <a-typography-paragraph v-if="selectedEvent.detail">
          <a-typography-text strong>{{ t('history.detailLabel') }}</a-typography-text><br />
          {{ selectedEvent.detail }}
        </a-typography-paragraph>
        <div v-if="eventImages.length" class="modal-images">
          <a-typography-text strong>{{ t('history.relatedImages') }}</a-typography-text>
          <div class="image-list">
            <div v-for="(img, i) in eventImages" :key="i" class="image-item">
              <img :src="img.src.startsWith('http') || img.src.startsWith(imageBase) ? img.src : imageBase + img.src" :alt="img.caption" />
              <a-typography-text v-if="img.caption" type="secondary" class="image-caption">{{ img.caption }}</a-typography-text>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <a-button type="primary" @click="closeDetail">{{ t('common.close') }}</a-button>
        </div>
      </template>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { getHistoryEvents } from '../api/history'

const { t, locale } = useI18n()

const events = ref([])
const loading = ref(true)
const selectedEvent = ref(null)
const modalVisible = ref(false)
const imageBase = '/travel'

const sortedEvents = computed(() => {
  return [...events.value].sort((a, b) => (a.year || 0) - (b.year || 0))
})

const eventImages = computed(() => {
  if (!selectedEvent.value) return []
  
  // 检查标题中是否包含已知景点名称，如果包含则返回固定格式的图片
  const title = selectedEvent.value.title || ''
  const landmarks = [
    '毛泽民故居',
    '中国工农红军西路军总支队纪念馆',
    '三五九旅屯垦纪念馆',
    '克拉玛依一号井',
    '新疆兵团军垦博物馆',
    '三五九旅',
    '军垦博物馆'
  ]
  
  // 映射关系：标题关键词 -> 实际文件夹名
  const landmarkMap = {
    '毛泽民故居': '毛泽民故居',
    '中国工农红军西路军总支队纪念馆': '中国工农红军西路军总支队纪念馆',
    '三五九旅屯垦纪念馆': '第一师阿拉尔市三五九旅屯垦纪念馆',
    '三五九旅': '第一师阿拉尔市三五九旅屯垦纪念馆',
    '克拉玛依一号井': '克拉玛依市克拉玛依一号井',
    '新疆兵团军垦博物馆': '兵团第八师石河子市新疆生产建设兵团军垦博物馆',
    '军垦博物馆': '兵团第八师石河子市新疆生产建设兵团军垦博物馆'
  }
  
  const keyword = landmarks.find(name => title.includes(name))
  if (keyword) {
    const folderName = landmarkMap[keyword]
    return [{
      src: `/images/${folderName}/${folderName}_1.png`,
      caption: keyword
    }]
  }
  
  // 如果不是特定景点，则不显示图片（根据用户要求去除照片）
  return []
})

function openDetail(evt) {
  selectedEvent.value = evt
  modalVisible.value = true
}

function closeDetail() {
  modalVisible.value = false
  selectedEvent.value = null
}

async function fetchEvents() {
  loading.value = true
  try {
    events.value = await getHistoryEvents(locale.value)
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(fetchEvents)
watch(locale, fetchEvents)
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 60vh; }

.history-content-layout {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  width: 100%;
  margin: 0;
}

.side-image {
  flex: 1;
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.side-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.8;
}

.timeline-wrap { 
  flex: 0 0 640px; 
  margin: 0;
  padding: 40px 20px;
  background: rgba(255, 255, 255, 0.9);
  min-height: 100vh;
  box-shadow: 0 0 20px rgba(0,0,0,0.05);
  z-index: 1;
}
.timeline-card { cursor: pointer; transition: transform var(--transition-base), box-shadow var(--transition-base), border-color var(--transition-base); border: 1px solid transparent; }
.timeline-card:hover { transform: translateX(4px); box-shadow: var(--shadow-md); border-color: rgba(127,29,29,0.15); }
.year { color: var(--ant-color-primary); font-size: 0.9rem; }
.evt-title { margin: 0.35rem 0 0.5rem !important; }

.modal-images { margin-top: 1rem; }
.image-list { display: flex; flex-direction: column; gap: 1rem; margin-top: 0.5rem; }
.image-item img { width: 100%; border-radius: 6px; display: block; }
.image-caption { display: block; font-size: 0.85rem; margin-top: 0.35rem; }
.modal-footer { margin-top: 1rem; }
</style>
