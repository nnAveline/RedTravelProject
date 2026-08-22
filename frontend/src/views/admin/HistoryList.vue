<template>
  <div>
    <div class="toolbar">
      <a-typography-title :level="4">历史管理</a-typography-title>
      <a-button type="primary" @click="showCreate = true">新增事件</a-button>
    </div>
    <a-table :columns="columns" :data-source="rows" :loading="loading" row-key="id" :pagination="{ pageSize: 20 }">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'year'">{{ record.year }}</template>
        <template v-else-if="column.key === 'title'">{{ record.title?.zh || record.id }}</template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '启用' : '停用' }}</a-tag>
        </template>
        <template v-else-if="column.key === 'actions'">
          <a-space>
            <a-button size="small" @click="$router.push(`/admin/history/${record.id}`)">编辑</a-button>
            <a-popconfirm title="确认停用？" @confirm="disable(record.id)">
              <a-button size="small" danger>停用</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreate" title="新增历史事件" @ok="create">
      <a-form layout="vertical">
        <a-form-item label="ID（如 h24）" required><a-input v-model:value="newId" /></a-form-item>
        <a-form-item label="年份" required><a-input-number v-model:value="newYear" style="width: 100%" /></a-form-item>
        <a-form-item label="标题（中文）" required><a-input v-model:value="newTitleZh" /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { makeEmptyI18n } from '../../i18n'
import { listAdminHistory, createAdminHistory, disableAdminHistory } from '../../api/admin'

const router = useRouter()
const rows = ref([])
const loading = ref(false)
const showCreate = ref(false)
const newId = ref('')
const newYear = ref(2025)
const newTitleZh = ref('')

const columns = [
  { title: '年份', key: 'year', width: 100 },
  { title: '标题', key: 'title' },
  { title: '状态', key: 'enabled', width: 100 },
  { title: '操作', key: 'actions', width: 160 },
]

async function load() {
  loading.value = true
  try {
    const res = await listAdminHistory(0, 100)
    rows.value = res.content || []
  } catch {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function create() {
  if (!newId.value.trim() || !newTitleZh.value.trim()) {
    message.warning('请填写 ID 和标题')
    return
  }
  try {
    await createAdminHistory({
      id: newId.value.trim(),
      year: newYear.value,
      title: { ...makeEmptyI18n(), zh: newTitleZh.value.trim() },
      desc: makeEmptyI18n(),
      detail: makeEmptyI18n(),
      images: [],
    })
    message.success('已创建')
    showCreate.value = false
    const id = newId.value.trim()
    newId.value = ''
    newTitleZh.value = ''
    router.push(`/admin/history/${id}`)
  } catch (e) {
    message.error(e.response?.data?.error || '创建失败')
  }
}

async function disable(id) {
  try {
    await disableAdminHistory(id)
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
