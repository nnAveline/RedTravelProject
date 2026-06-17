<template>
  <div class="about-page">
    <section class="content-section">
      <div class="container narrow">
        <a-typography-title :level="1" class="page-title">{{ t('about.title') }}</a-typography-title>
        <a-typography-paragraph class="lead">{{ t('about.lead') }}</a-typography-paragraph>
        <a-typography-paragraph>{{ t('about.intro') }}</a-typography-paragraph>

        <section class="blind-box-section">
          <div class="blind-box-header">
            <a-typography-title :level="3" class="blind-box-title">
              {{ tt('about.blindBox.title', '文创盲盒展示') }}
            </a-typography-title>
            <a-typography-paragraph class="blind-box-desc">
              {{ tt('about.blindBox.desc', '保留盲盒展示，用更简洁的方式呈现平台原创 IP。') }}
            </a-typography-paragraph>
          </div>

          <div
            class="series-switcher"
            role="tablist"
            :aria-label="tt('about.blindBox.seriesAria', '盲盒系列切换')"
          >
            <button
              v-for="series in blindBoxSeries"
              :key="series.id"
              type="button"
              class="series-chip"
              :class="{ active: series.id === activeSeriesId }"
              @click="selectSeries(series.id)"
            >
              <span>{{ series.shortName }}</span>
              <small>{{ series.items.length }} {{ tt('about.blindBox.countUnit', '款') }}</small>
            </button>
          </div>

          <div class="blind-box-stage">
            <div class="blind-box-card" :class="{ opened: hasOpened }">
              <div class="blind-box-face blind-box-front">
                <span class="blind-box-badge">{{ tt('about.blindBox.badge', '未揭晓') }}</span>
                <strong>?</strong>
                <p>{{ activeSeries.shortName }}</p>
                <span>{{ tt('about.blindBox.hint', '点击下方按钮，随机抽取一款') }}</span>
              </div>
              <div class="blind-box-face blind-box-back">
                <img :src="revealedItem.image" :alt="revealedItem.name" class="blind-box-image" />
              </div>
            </div>

            <div class="blind-box-copy">
              <span class="series-label">{{ activeSeries.label }}</span>
              <h3>{{ hasOpened ? revealedItem.name : tt('about.blindBox.pending', '等待开盒中') }}</h3>
              <p>{{ activeSeries.description }}</p>
              <div class="blind-box-actions">
                <button type="button" class="open-button" @click="drawBlindBox">
                  {{ hasOpened ? tt('about.blindBox.redraw', '再抽一次') : tt('about.blindBox.open', '立即开盒') }}
                </button>
                <span>{{ tt('about.blindBox.actionHint', '每次都会在当前系列中随机揭晓一款形象。') }}</span>
              </div>
            </div>
          </div>

          <div class="gallery-panel">
            <div class="gallery-head">
              <h4>{{ tt('about.blindBox.galleryTitle', '全套款式') }}</h4>
              <span>{{ activeSeries.items.length }} / {{ activeSeries.items.length }}</span>
            </div>
            <div class="gallery-grid">
              <button
                v-for="item in activeSeries.items"
                :key="item.name"
                type="button"
                class="gallery-item"
                :class="{ selected: item.name === revealedItem.name }"
                @click="pickItem(item)"
              >
                <img :src="item.image" :alt="item.name" />
                <span>{{ item.name }}</span>
              </button>
            </div>
          </div>
        </section>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'

const { t, te } = useI18n()

function tt(key, fallback) {
  return te(key) ? t(key) : fallback
}

function resolvePublicImage(name) {
  return `${import.meta.env.BASE_URL}images/${encodeURIComponent(name)}`
}

function makeItems(filePrefix, count, i18nPrefix, fallbackItemName) {
  return Array.from({ length: count }, (_, index) => {
    const itemNumber = index + 1
    const fileName = `${filePrefix}${itemNumber}.png`
    return {
      name: `${tt(`about.blindBox.${i18nPrefix}.item`, fallbackItemName)} ${itemNumber}`,
      image: resolvePublicImage(fileName),
    }
  })
}

const blindBoxSeries = computed(() => [
  {
    id: 'mmzz',
    shortName: tt('about.blindBox.mmzz.shortName', '棉棉籽籽'),
    label: tt('about.blindBox.mmzz.label', '记忆守护者·棉棉籽籽红色场馆系列盲盒'),
    description: tt(
      'about.blindBox.mmzz.desc',
      '围绕新疆红色场馆与原创 IP 联动打造，通过更轻量的潮玩表达，把历史记忆与文旅纪念感做成可收藏的系列内容。'
    ),
    items: makeItems('棉棉籽籽盲盒', 4, 'mmzz', '棉棉籽籽盲盒'),
  },
  {
    id: 'mm',
    shortName: tt('about.blindBox.mm.shortName', '棉棉'),
    label: tt('about.blindBox.mm.label', '丝路漫记原创 IP “棉棉” 主题盲盒'),
    description: tt(
      'about.blindBox.mm.desc',
      '提取新疆风物、民俗与日常生活中的温暖意象，用统一的角色语言去呈现地域文化。'
    ),
    items: makeItems('棉棉盲盒', 6, 'mm', '棉棉盲盒'),
  },
  {
    id: 'zz',
    shortName: tt('about.blindBox.zz.shortName', '籽籽'),
    label: tt('about.blindBox.zz.label', '丝路漫记原创 IP “籽籽” 主题盲盒'),
    description: tt(
      'about.blindBox.zz.desc',
      '聚焦新疆本土非遗、民俗与田园风物，将文化细节压缩进单个角色造型里，兼顾收藏陈列与年轻化传播。'
    ),
    items: makeItems('籽籽盲盒', 6, 'zz', '籽籽盲盒'),
  },
])

const activeSeriesId = ref('mmzz')
const hasOpened = ref(false)
const revealedItemName = ref('')

const activeSeries = computed(
  () => blindBoxSeries.value.find((series) => series.id === activeSeriesId.value) ?? blindBoxSeries.value[0]
)

const revealedItem = computed(
  () => activeSeries.value.items.find((item) => item.name === revealedItemName.value) ?? activeSeries.value.items[0]
)

if (!revealedItemName.value) {
  revealedItemName.value = blindBoxSeries.value[0].items[0].name
}

function drawBlindBox() {
  const items = activeSeries.value.items
  const nextItem = items[Math.floor(Math.random() * items.length)]
  revealedItemName.value = nextItem.name
  hasOpened.value = false
  window.setTimeout(() => {
    hasOpened.value = true
  }, 120)
}

function selectSeries(seriesId) {
  activeSeriesId.value = seriesId
  const nextSeries = blindBoxSeries.value.find((series) => series.id === seriesId) ?? blindBoxSeries.value[0]
  revealedItemName.value = nextSeries.items[0].name
  hasOpened.value = false
}

function pickItem(item) {
  revealedItemName.value = item.name
  hasOpened.value = true
}
</script>

<style scoped>
.content-section {
  padding: 2rem 0;
  min-height: 50vh;
}

.narrow {
  max-width: 720px;
  margin: 0 auto;
}

.lead {
  font-size: 1.1rem;
  color: var(--text-secondary);
  margin-bottom: 1.5rem !important;
}

.blind-box-section {
  margin-top: 2.5rem;
  padding-top: 2rem;
  border-top: 1px solid rgba(127, 29, 29, 0.08);
}

.blind-box-title {
  margin-bottom: 0.75rem !important;
  color: var(--text-primary) !important;
}

.blind-box-desc {
  color: var(--text-secondary);
  margin-bottom: 1.5rem !important;
}

.series-switcher {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-bottom: 1.5rem;
}

.series-chip {
  display: inline-flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0.7rem 1rem;
  border: 1px solid rgba(127, 29, 29, 0.12);
  border-radius: var(--radius-full);
  background: #fff;
  color: var(--text-primary);
  cursor: pointer;
  transition: all var(--transition-base);
}

.series-chip small {
  color: var(--text-tertiary);
}

.series-chip:hover,
.series-chip.active {
  border-color: var(--xjred);
  color: var(--xjred);
  box-shadow: var(--shadow-sm);
}

.series-chip.active small {
  color: var(--xjred);
}

.blind-box-stage {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 1.5rem;
  align-items: center;
  margin-bottom: 1.5rem;
}

.blind-box-card {
  position: relative;
  height: 360px;
  perspective: 1200px;
}

.blind-box-face {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.75rem;
  border-radius: var(--radius-lg);
  overflow: hidden;
  backface-visibility: hidden;
  transition: transform 0.8s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.blind-box-front {
  padding: 1.5rem;
  background: linear-gradient(135deg, var(--xjred), var(--xjred-light));
  color: #fff;
  text-align: center;
}

.blind-box-front strong {
  font-size: 4rem;
  line-height: 1;
}

.blind-box-back {
  transform: rotateY(180deg);
  background: #fff;
  border: 1px solid rgba(127, 29, 29, 0.08);
  box-shadow: var(--shadow-sm);
}

.blind-box-card.opened .blind-box-front {
  transform: rotateY(180deg);
}

.blind-box-card.opened .blind-box-back {
  transform: rotateY(360deg);
}

.blind-box-badge,
.series-label {
  display: inline-flex;
  align-self: flex-start;
  padding: 0.3rem 0.7rem;
  border-radius: var(--radius-full);
  font-size: 0.8rem;
}

.blind-box-badge {
  align-self: center;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.series-label {
  background: var(--bg-tertiary);
  color: var(--xjred);
}

.blind-box-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.blind-box-copy h3 {
  margin: 0.9rem 0 0.75rem;
  color: var(--text-primary);
  font-size: 1.5rem;
}

.blind-box-copy p {
  margin: 0;
  color: var(--text-secondary);
  line-height: 1.85;
}

.blind-box-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.85rem;
  align-items: center;
  margin-top: 1.25rem;
}

.blind-box-actions span {
  color: var(--text-tertiary);
  font-size: 0.92rem;
}

.open-button {
  padding: 0.75rem 1.2rem;
  border: none;
  border-radius: var(--radius-full);
  background: var(--xjred);
  color: #fff;
  cursor: pointer;
  transition: background var(--transition-base), transform var(--transition-base);
}

.open-button:hover {
  background: var(--xjred-light);
  transform: translateY(-1px);
}

.gallery-panel {
  padding: 1rem;
  border: 1px solid rgba(127, 29, 29, 0.08);
  border-radius: var(--radius-lg);
  background: #fff;
}

.gallery-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}

.gallery-head h4 {
  margin: 0;
  color: var(--text-primary);
}

.gallery-head span {
  color: var(--text-tertiary);
}

.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 0.9rem;
}

.gallery-item {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  padding: 0.7rem;
  border: 1px solid rgba(127, 29, 29, 0.08);
  border-radius: var(--radius-md);
  background: #fff;
  cursor: pointer;
  transition: all var(--transition-base);
}

.gallery-item img {
  width: 100%;
  aspect-ratio: 1 / 1.12;
  object-fit: cover;
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}

.gallery-item span {
  color: var(--text-secondary);
  font-size: 0.92rem;
}

.gallery-item:hover,
.gallery-item.selected {
  border-color: rgba(127, 29, 29, 0.28);
  box-shadow: var(--shadow-sm);
  transform: translateY(-2px);
}

@media (max-width: 768px) {
  .blind-box-stage {
    grid-template-columns: 1fr;
  }

  .blind-box-card {
    height: 320px;
  }
}
</style>
