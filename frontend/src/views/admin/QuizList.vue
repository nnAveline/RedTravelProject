<template>
  <div>
    <div class="toolbar">
      <a-typography-title :level="4">题目管理</a-typography-title>
      <a-button type="primary" @click="showCreate = true">新增题目</a-button>
    </div>
    <a-table
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      @change="onTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'question'">
          {{ record.question?.zh || record.id }}
        </template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '启用' : '停用' }}</a-tag>
        </template>
        <template v-else-if="column.key === 'actions'">
          <a-space>
            <a-button size="small" @click="$router.push(`/admin/quiz/${record.id}`)">编辑</a-button>
            <a-popconfirm title="确认停用？" @confirm="disable(record.id)">
              <a-button size="small" danger>停用</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreate" title="新增题目" @ok="create">
      <a-form layout="vertical">
        <a-form-item label="ID（如 q99）" required><a-input v-model:value="newId" /></a-form-item>
        <a-form-item label="题型">
          <a-select v-model:value="newType" style="width: 100%">
            <a-select-option value="single">单选</a-select-option>
            <a-select-option value="multiple">多选</a-select-option>
            <a-select-option value="fill">填字</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="题目（中文）" required><a-input v-model:value="newQuestionZh" /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { makeEmptyI18n } from '../../i18n'
import { listAdminQuiz, createAdminQuiz, disableAdminQuiz } from '../../api/admin'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const pagination = ref({ current: 1, pageSize: 20, total: 0 })
const showCreate = ref(false)
const newId = ref('')
const newType = ref('single')
const newQuestionZh = ref('')

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '题型', dataIndex: 'type', key: 'type', width: 80 },
  { title: '题目', key: 'question' },
  { title: '状态', key: 'enabled', width: 80 },
  { title: '操作', key: 'actions', width: 160 },
]

async function fetchList(page = 0) {
  loading.value = true
  try {
    const data = await listAdminQuiz(page, pagination.value.pageSize)
    rows.value = data.content || []
    pagination.value.total = data.totalElements || 0
    pagination.value.current = (data.page || 0) + 1
  } finally {
    loading.value = false
  }
}

function onTableChange(pag) {
  fetchList(pag.current - 1)
}

async function create() {
  if (!newId.value.trim() || !newQuestionZh.value.trim()) {
    message.warning('请填写 ID 和题目')
    return
  }
  const body = {
    id: newId.value.trim(),
    type: newType.value,
    question: { ...makeEmptyI18n(), zh: newQuestionZh.value.trim() },
    options: { ...makeEmptyI18n([]), zh: ['选项A', '选项B', '选项C', '选项D'] },
    category: { ...makeEmptyI18n(), zh: '历史' },
    explanation: makeEmptyI18n(),
    correctIndex: 0,
    enabled: true,
  }
  if (newType.value === 'fill') {
    body.correctText = makeEmptyI18n()
    delete body.correctIndex
  }
  try {
    await createAdminQuiz(body)
    message.success('已创建')
    showCreate.value = false
    const id = newId.value.trim()
    newId.value = ''
    newQuestionZh.value = ''
    newType.value = 'single'
    router.push(`/admin/quiz/${id}`)
  } catch (e) {
    message.error(e.response?.data?.error || '创建失败')
  }
}

async function disable(id) {
  try {
    await disableAdminQuiz(id)
    message.success('已停用')
    fetchList(pagination.value.current - 1)
  } catch (e) {
    message.error(e.response?.data?.error || '停用失败')
  }
}

onMounted(() => fetchList(0))
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
</style>
