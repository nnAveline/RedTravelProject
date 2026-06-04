<template>
  <div>
    <div class="toolbar">
      <a-typography-title :level="4">景点管理</a-typography-title>
      <a-button type="primary" @click="showCreate = true">新增景点</a-button>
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
        <template v-if="column.key === 'cover'">
          <img v-if="coverUrl(record)" :src="coverUrl(record)" class="thumb" alt="" />
          <span v-else>-</span>
        </template>
        <template v-else-if="column.key === 'title'">
          {{ record.title?.zh || record.id }}
        </template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '上架' : '下架' }}</a-tag>
        </template>
        <template v-else-if="column.key === 'actions'">
          <a-space>
            <a-button size="small" @click="$router.push(`/admin/landmarks/${record.id}`)">编辑</a-button>
            <a-popconfirm title="确认下架？" @confirm="disable(record.id)">
              <a-button size="small" danger>下架</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreate" title="新增景点" @ok="create">
      <a-form layout="vertical">
        <a-form-item label="ID（如 site_99）" required>
          <a-input v-model:value="newId" />
        </a-form-item>
        <a-form-item label="中文名称" required>
          <a-input v-model:value="newTitleZh" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { listAdminLandmarks, createAdminLandmark, disableAdminLandmark } from '../../api/admin'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const pagination = ref({ current: 1, pageSize: 20, total: 0 })
const showCreate = ref(false)
const newId = ref('')
const newTitleZh = ref('')

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 100 },
  { title: '封面', key: 'cover', width: 96 },
  { title: '名称', key: 'title' },
  { title: '分类', dataIndex: 'category', key: 'category', width: 100 },
  { title: '状态', key: 'enabled', width: 80 },
  { title: '操作', key: 'actions', width: 160 },
]

function coverUrl(record) {
  const path = record.coverImage || record.mainImage || record.images?.find?.((img) => img.cover)?.url || record.images?.[0]?.url
  if (!path) return ''
  const normalized = String(path).replace(/\\/g, '/')
  if (normalized.startsWith('http')) return normalized
  if (normalized.startsWith('/travel')) return normalized
  return '/travel' + (normalized.startsWith('/') ? normalized : '/' + normalized)
}

async function fetchList(page = 0) {
  loading.value = true
  try {
    const data = await listAdminLandmarks(page, pagination.value.pageSize)
    rows.value = data.content || []
    pagination.value.total = data.totalElements || 0
    pagination.value.current = (data.page || 0) + 1
  } catch (e) {
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

function onTableChange(pag) {
  fetchList(pag.current - 1)
}

async function create() {
  if (!newId.value.trim() || !newTitleZh.value.trim()) {
    message.warning('请填写 ID 和名称')
    return
  }
  try {
    await createAdminLandmark({
      id: newId.value.trim(),
      folder: newTitleZh.value.trim(),
      title: { zh: newTitleZh.value.trim(), en: '', ug: '' },
      location: { zh: '新疆', en: 'Xinjiang', ug: 'شىنجاڭ' },
      type: { zh: '红色地标', en: 'Red landmark', ug: 'قىزىل بەلگە' },
      level: { zh: '', en: '', ug: '' },
      tags: { zh: ['红色记忆'], en: ['Red memory'], ug: ['قىزىل ئەسىر'] },
      intro: { zh: '', en: '', ug: '' },
      category: 'heritage',
      enabled: true,
    })
    message.success('已创建')
    showCreate.value = false
    const id = newId.value.trim()
    newId.value = ''
    newTitleZh.value = ''
    router.push(`/admin/landmarks/${id}`)
  } catch (e) {
    message.error(e.response?.data?.error || '创建失败')
  }
}

async function disable(id) {
  try {
    await disableAdminLandmark(id)
    message.success('已下架')
    fetchList(pagination.value.current - 1)
  } catch (e) {
    message.error(e.response?.data?.error || '下架失败')
  }
}

onMounted(() => fetchList(0))
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.thumb { width: 64px; height: 44px; object-fit: cover; border-radius: 4px; background: #f5f5f5; }
</style>
