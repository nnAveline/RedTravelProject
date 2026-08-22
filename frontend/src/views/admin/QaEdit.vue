<template>
  <div v-if="loading"><a-spin tip="加载中…" /></div>
  <div v-else-if="form">
    <a-page-header :title="form.question?.zh || form.id" @back="$router.push('/admin/qa')" />
    <a-form layout="vertical" class="form-grid">
      <a-tabs v-model:activeKey="localeTab">
        <a-tab-pane v-for="loc in supportedLocales" :key="loc.code" :tab="loc.name" />
      </a-tabs>
      <a-form-item label="问题"><a-textarea v-model:value="form.question[localeTab]" :rows="2" /></a-form-item>
      <a-form-item label="答案"><a-textarea v-model:value="form.answer[localeTab]" :rows="4" /></a-form-item>
      <a-form-item label="分类"><a-input v-model:value="form.category[localeTab]" /></a-form-item>
      <a-divider />
      <a-form-item label="来源事实"><a-textarea v-model:value="form.sourceFact" :rows="2" /></a-form-item>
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
import { getAdminQa, updateAdminQa } from '../../api/admin'

const route = useRoute()
const loading = ref(true)
const saving = ref(false)
const form = ref(null)
const localeTab = ref('zh')

function normalize(data) {
  return {
    ...data,
    question: { ...makeEmptyI18n(), ...(data.question || {}) },
    answer: { ...makeEmptyI18n(), ...(data.answer || {}) },
    category: { ...makeEmptyI18n(), ...(data.category || {}) },
    sourceFact: data.sourceFact || '',
    sortOrder: data.sortOrder ?? 0,
    enabled: data.enabled !== false,
  }
}

async function load() {
  loading.value = true
  try {
    form.value = normalize(await getAdminQa(route.params.id))
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    form.value = normalize(await updateAdminQa(route.params.id, form.value))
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
