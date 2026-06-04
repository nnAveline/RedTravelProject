<template>
  <div v-if="loading"><a-spin tip="加载中…" /></div>
  <div v-else-if="form">
    <a-page-header :title="form.id" @back="$router.push('/admin/quiz')" />
    <a-form layout="vertical" class="form-grid">
      <a-form-item label="题型">
        <a-select v-model:value="form.type" style="width: 200px" @change="onTypeChange">
          <a-select-option value="single">单选</a-select-option>
          <a-select-option value="multiple">多选</a-select-option>
          <a-select-option value="fill">填字</a-select-option>
        </a-select>
      </a-form-item>
      <a-tabs v-model:activeKey="localeTab">
        <a-tab-pane key="zh" tab="中文" />
        <a-tab-pane key="en" tab="English" />
        <a-tab-pane key="ug" tab="维吾尔语" />
      </a-tabs>
      <a-form-item label="题目">
        <a-textarea v-model:value="form.question[localeTab]" :rows="2" />
      </a-form-item>
      <template v-if="form.type !== 'fill'">
        <a-form-item v-for="(_, idx) in optionList" :key="idx" :label="`选项 ${String.fromCharCode(65 + idx)}`">
          <a-input v-model:value="form.options[localeTab][idx]" />
        </a-form-item>
        <a-button size="small" @click="addOption">添加选项</a-button>
        <a-form-item v-if="form.type === 'single'" label="正确选项索引（0 起）">
          <a-input-number v-model:value="form.correctIndex" :min="0" />
        </a-form-item>
        <a-form-item v-else label="正确选项索引（逗号分隔）">
          <a-input :value="correctIndicesStr" @update:value="setCorrectIndices" />
        </a-form-item>
      </template>
      <template v-else>
        <a-form-item label="正确答案">
          <a-input v-model:value="form.correctText[localeTab]" />
        </a-form-item>
      </template>
      <a-form-item label="分类">
        <a-input v-model:value="form.category[localeTab]" />
      </a-form-item>
      <a-form-item label="解析">
        <a-textarea v-model:value="form.explanation[localeTab]" :rows="3" />
      </a-form-item>
      <a-form-item label="排序"><a-input-number v-model:value="form.sortOrder" style="width: 180px" /></a-form-item>
      <a-form-item label="启用"><a-switch v-model:checked="form.enabled" /></a-form-item>
    </a-form>
    <a-button type="primary" :loading="saving" @click="save">保存</a-button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { getAdminQuiz, updateAdminQuiz } from '../../api/admin'

const route = useRoute()
const loading = ref(true)
const saving = ref(false)
const form = ref(null)
const localeTab = ref('zh')

const optionList = computed(() => form.value?.options?.[localeTab.value] || [])

const correctIndicesStr = computed(() => (form.value?.correctIndices || []).join(','))

function setCorrectIndices(val) {
  form.value.correctIndices = val.split(/[,，]/).map((s) => parseInt(s.trim(), 10)).filter((n) => !Number.isNaN(n))
}

function emptyI18n() {
  return { zh: '', en: '', ug: '' }
}

function emptyOptions() {
  return { zh: ['', '', '', ''], en: [], ug: [] }
}

function normalize(data) {
  return {
    ...data,
    question: { ...emptyI18n(), ...(data.question || {}) },
    options: { ...emptyOptions(), ...(data.options || {}) },
    category: { ...emptyI18n(), ...(data.category || {}) },
    explanation: { ...emptyI18n(), ...(data.explanation || {}) },
    correctText: { ...emptyI18n(), ...(data.correctText || {}) },
    correctIndices: data.correctIndices || [],
    sortOrder: data.sortOrder ?? 0,
    enabled: data.enabled !== false,
  }
}

function addOption() {
  ;['zh', 'en', 'ug'].forEach((loc) => {
    if (!form.value.options[loc]) form.value.options[loc] = []
    form.value.options[loc].push('')
  })
}

function onTypeChange(type) {
  if (type === 'single') {
    form.value.correctIndex = form.value.correctIndex ?? 0
    delete form.value.correctIndices
    delete form.value.correctText
  } else if (type === 'multiple') {
    form.value.correctIndices = form.value.correctIndices || []
    delete form.value.correctIndex
    delete form.value.correctText
  } else if (type === 'fill') {
    form.value.correctText = { ...emptyI18n(), ...(form.value.correctText || {}) }
    delete form.value.correctIndex
    delete form.value.correctIndices
  }
}

function payloadForSave() {
  const body = { ...form.value }
  if (body.type === 'single') {
    delete body.correctIndices
    delete body.correctText
  } else if (body.type === 'multiple') {
    delete body.correctIndex
    delete body.correctText
  } else if (body.type === 'fill') {
    delete body.correctIndex
    delete body.correctIndices
  }
  return body
}

async function load() {
  loading.value = true
  try {
    form.value = normalize(await getAdminQuiz(route.params.id))
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    form.value = normalize(await updateAdminQuiz(route.params.id, payloadForSave()))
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
