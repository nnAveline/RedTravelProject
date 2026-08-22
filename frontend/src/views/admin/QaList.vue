<template>
  <div>
    <div class="toolbar">
      <a-typography-title :level="4">问答管理</a-typography-title>
      <a-button type="primary" @click="showCreate = true">新增问答</a-button>
    </div>
    <a-table :columns="columns" :data-source="rows" :loading="loading" row-key="id" :pagination="{ pageSize: 20 }">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'question'">{{ record.question?.zh || record.id }}</template>
        <template v-else-if="column.key === 'answer'">{{ record.answer?.zh || '' }}</template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '启用' : '停用' }}</a-tag>
        </template>
        <template v-else-if="column.key === 'actions'">
          <a-space>
            <a-button size="small" @click="$router.push(`/admin/qa/${record.id}`)">编辑</a-button>
            <a-popconfirm title="确认停用？" @confirm="disable(record.id)">
              <a-button size="small" danger>停用</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreate" title="新增问答" @ok="create">
      <a-form layout="vertical">
        <a-form-item label="ID（如 qa236）" required><a-input v-model:value="newId" /></a-form-item>
        <a-form-item label="问题（中文）" required><a-input v-model:value="newQuestionZh" /></a-form-item>
        <a-form-item label="答案（中文）"><a-textarea v-model:value="newAnswerZh" :rows="3" /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { makeEmptyI18n } from '../../i18n'
import { listAdminQa, createAdminQa, disableAdminQa } from '../../api/admin'

const router = useRouter()
const rows = ref([])
const loading = ref(false)
const showCreate = ref(false)
const newId = ref('')
const newQuestionZh = ref('')
const newAnswerZh = ref('')

const columns = [
  { title: '问题', key: 'question', ellipsis: true },
  { title: '答案', key: 'answer', ellipsis: true },
  { title: '状态', key: 'enabled', width: 100 },
  { title: '操作', key: 'actions', width: 160 },
]

async function load() {
  loading.value = true
  try {
    const res = await listAdminQa(0, 500)
    rows.value = res.content || []
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function create() {
  if (!newId.value.trim() || !newQuestionZh.value.trim()) {
    message.warning('请填写 ID 和问题')
    return
  }
  try {
    await createAdminQa({
      id: newId.value.trim(),
      question: { ...makeEmptyI18n(), zh: newQuestionZh.value.trim() },
      answer: { ...makeEmptyI18n(), zh: newAnswerZh.value.trim() },
      category: makeEmptyI18n(),
    })
    message.success('已创建')
    showCreate.value = false
    const id = newId.value.trim()
    newId.value = ''
    newQuestionZh.value = ''
    newAnswerZh.value = ''
    router.push(`/admin/qa/${id}`)
  } catch (e) {
    message.error(e.response?.data?.error || '创建失败')
  }
}

async function disable(id) {
  try {
    await disableAdminQa(id)
    message.success('已停用')
    load()
  } catch (e) {
    message.error(e.response?.data?.error || '操作失败')
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
</style>
