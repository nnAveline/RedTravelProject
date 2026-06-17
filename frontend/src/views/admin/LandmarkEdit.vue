<template>
  <div v-if="loading"><a-spin tip="加载中…" /></div>
  <div v-else-if="form">
    <a-page-header :title="form.title?.zh || form.id" @back="$router.push('/admin/landmarks')" />
    <a-tabs v-model:activeKey="localeTab">
      <a-tab-pane key="zh" tab="中文" />
      <a-tab-pane key="en" tab="English" />
      <a-tab-pane key="ug" tab="维吾尔语" />
    </a-tabs>
    <a-form layout="vertical" class="form-grid">
      <a-form-item label="标题">
        <a-input v-model:value="form.title[localeTab]" />
      </a-form-item>
      <a-form-item label="地点">
        <a-input v-model:value="form.location[localeTab]" />
      </a-form-item>
      <a-form-item label="类型">
        <a-input v-model:value="form.type[localeTab]" />
      </a-form-item>
      <a-form-item label="等级">
        <a-input v-model:value="form.level[localeTab]" />
      </a-form-item>
      <a-form-item label="简介">
        <a-textarea v-model:value="form.intro[localeTab]" :rows="4" />
      </a-form-item>
      <a-form-item label="标签（逗号分隔）">
        <a-input :value="tagsInput" @update:value="setTags" />
      </a-form-item>
      <a-divider />
      <a-form-item label="地址"><a-input v-model:value="form.address" /></a-form-item>
      <a-form-item label="电话"><a-input v-model:value="form.phone" /></a-form-item>
      <a-form-item label="开放时间"><a-input v-model:value="form.openTime" /></a-form-item>
      <a-form-item label="坐标"><a-input v-model:value="form.coordinates" placeholder="经度,纬度" /></a-form-item>
      <a-form-item label="交通"><a-input v-model:value="form.transportation" /></a-form-item>
      <a-form-item label="价值说明"><a-textarea v-model:value="form.valueText" :rows="2" /></a-form-item>
      <a-form-item label="视频 URL"><a-input v-model:value="form.videoUrl" /></a-form-item>
      <a-form-item label="建议游览时长（分钟）"><a-input-number v-model:value="form.visitDurationMinutes" :min="0" style="width: 180px" /></a-form-item>
      <a-form-item label="排序"><a-input-number v-model:value="form.sortOrder" style="width: 180px" /></a-form-item>
      <a-form-item label="图片目录标识（folder）"><a-input v-model:value="form.folder" /></a-form-item>
      <a-form-item label="上架">
        <a-switch v-model:checked="form.enabled" />
      </a-form-item>
    </a-form>
    <a-button type="primary" :loading="saving" @click="save">保存</a-button>

    <a-divider>景点图片</a-divider>
    <a-upload
      :show-upload-list="false"
      :before-upload="beforeUpload"
      accept="image/*"
    >
      <a-button>上传图片</a-button>
    </a-upload>
    <div class="image-list">
      <div v-for="img in form.images" :key="img.id" class="image-item">
        <img :src="assetUrl(img.url)" alt="" />
        <a-space>
          <a-tag v-if="img.cover" color="red">封面</a-tag>
          <a-button size="small" @click="setCover(img.id)">设为封面</a-button>
          <a-popconfirm title="删除此图？" @confirm="removeImage(img.id)">
            <a-button size="small" danger>删除</a-button>
          </a-popconfirm>
        </a-space>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  getAdminLandmark,
  updateAdminLandmark,
  uploadLandmarkImage,
  deleteLandmarkImage,
  reorderLandmarkImages,
} from '../../api/admin'

const route = useRoute()
const loading = ref(true)
const saving = ref(false)
const form = ref(null)
const localeTab = ref('zh')

const tagsInput = computed(() => {
  const tags = form.value?.tags?.[localeTab.value]
  return Array.isArray(tags) ? tags.join('，') : ''
})

function setTags(val) {
  form.value.tags[localeTab.value] = val.split(/[,，]/).map((s) => s.trim()).filter(Boolean)
}

function assetUrl(path) {
  if (!path) return ''
  const normalized = path.replace(/\\/g, '/')
  if (normalized.startsWith('http')) return normalized
  if (normalized.startsWith('/travel')) return normalized
  return '/travel' + (normalized.startsWith('/') ? normalized : '/' + normalized)
}

function emptyI18n() {
  return { zh: '', en: '', ug: '' }
}

function normalize(data) {
  return {
    ...data,
    title: { ...emptyI18n(), ...(data.title || {}) },
    location: { ...emptyI18n(), ...(data.location || {}) },
    type: { ...emptyI18n(), ...(data.type || {}) },
    level: { ...emptyI18n(), ...(data.level || {}) },
    intro: { ...emptyI18n(), ...(data.intro || {}) },
    tags: { zh: [], en: [], ug: [], ...(data.tags || {}) },
    images: data.images || [],
    visitDurationMinutes: data.visitDurationMinutes ?? 60,
    sortOrder: data.sortOrder ?? 0,
    enabled: data.enabled !== false,
  }
}

async function load() {
  loading.value = true
  try {
    form.value = normalize(await getAdminLandmark(route.params.id))
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    form.value = normalize(await updateAdminLandmark(route.params.id, form.value))
    message.success('已保存')
  } catch (e) {
    message.error(e.response?.data?.error || '保存失败')
  } finally {
    saving.value = false
  }
}

function beforeUpload(file) {
  uploadLandmarkImage(route.params.id, file, form.value.images.length === 0)
    .then(() => { message.success('上传成功'); load() })
    .catch((e) => {
      const msg = e.response?.data?.error || e.message || '上传失败'
      message.error(msg)
    })
  return false
}

async function setCover(imageId) {
  const items = form.value.images.map((img) => ({
    id: img.id,
    sortOrder: img.sortOrder,
    cover: img.id === imageId,
  }))
  await reorderLandmarkImages(route.params.id, items)
  message.success('已设为封面')
  load()
}

async function removeImage(imageId) {
  await deleteLandmarkImage(route.params.id, imageId)
  message.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.form-grid { max-width: 720px; margin-top: 16px; }
.image-list { display: flex; flex-wrap: wrap; gap: 16px; margin-top: 16px; }
.image-item { width: 180px; }
.image-item img { width: 100%; height: 120px; object-fit: cover; border-radius: 6px; margin-bottom: 8px; }
</style>
