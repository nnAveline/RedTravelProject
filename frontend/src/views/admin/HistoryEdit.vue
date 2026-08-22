<template>
  <div v-if="loading"><a-spin tip="加载中…" /></div>
  <div v-else-if="form">
    <a-page-header :title="form.title?.zh || form.id" @back="$router.push('/admin/history')" />
    <a-form layout="vertical" class="form-grid">
      <a-form-item label="年份"><a-input-number v-model:value="form.year" :precision="0" style="width: 180px" /></a-form-item>
      <a-tabs v-model:activeKey="localeTab">
        <a-tab-pane v-for="loc in supportedLocales" :key="loc.code" :tab="loc.name" />
      </a-tabs>
      <a-form-item label="标题"><a-input v-model:value="form.title[localeTab]" /></a-form-item>
      <a-form-item label="简述"><a-textarea v-model:value="form.desc[localeTab]" :rows="2" /></a-form-item>
      <a-form-item label="详情"><a-textarea v-model:value="form.detail[localeTab]" :rows="4" /></a-form-item>
      <a-divider />
      <a-form-item label="排序"><a-input-number v-model:value="form.sortOrder" style="width: 180px" /></a-form-item>
      <a-form-item label="启用"><a-switch v-model:checked="form.enabled" /></a-form-item>
    </a-form>
    <a-button type="primary" :loading="saving" @click="save">保存</a-button>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { supportedLocales, makeEmptyI18n } from '../../i18n'
import { getAdminHistory, updateAdminHistory } from '../../api/admin'

const route = useRoute()
const loading = ref(true)
const saving = ref(false)
const form = ref(null)
const localeTab = ref('zh')

function normalize(data) {
  return {
    ...data,
    title: { ...makeEmptyI18n(), ...(data.title || {}) },
    desc: { ...makeEmptyI18n(), ...(data.desc || {}) },
    detail: { ...makeEmptyI18n(), ...(data.detail || {}) },
    year: data.year ?? 2025,
    sortOrder: data.sortOrder ?? 0,
    enabled: data.enabled !== false,
  }
}

async function load() {
  loading.value = true
  try {
    form.value = normalize(await getAdminHistory(route.params.id))
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    form.value = normalize(await updateAdminHistory(route.params.id, form.value))
    message.success('已保存')
  } catch (e) {
    message.error(e.response?.data?.error || '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.form-grid { max-width: 720px; margin-top: 16px; }
</style>
