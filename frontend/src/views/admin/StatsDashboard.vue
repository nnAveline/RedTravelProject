<template>
  <div>
    <a-typography-title :level="4">数据统计</a-typography-title>

    <a-row :gutter="16" class="summary-cards">
      <a-col :span="8">
        <a-card>
          <a-statistic title="总浏览点击量" :value="data.totalClicks || 0" />
        </a-card>
      </a-col>
      <a-col :span="8">
        <a-card>
          <a-statistic title="评价总数" :value="data.totalReviews || 0" />
        </a-card>
      </a-col>
      <a-col :span="8">
        <a-card>
          <a-statistic title="总体平均评分" :value="data.overallAvgRating || 0" :precision="1" />
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="16" style="margin-top:24px">
      <a-col :span="12">
        <a-card title="地标点击量排行">
          <a-table
            :columns="clickColumns"
            :data-source="data.clickRank || []"
            row-key="landmarkId"
            size="small"
            :pagination="false"
          />
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card title="地标评分排行">
          <a-table
            :columns="ratingColumns"
            :data-source="data.ratingRank || []"
            row-key="landmarkId"
            size="small"
            :pagination="false"
          />
        </a-card>
      </a-col>
    </a-row>

    <a-card title="最新评价" style="margin-top:24px">
      <a-table
        :columns="reviewColumns"
        :data-source="data.recentReviews || []"
        row-key="id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'rating'">
            {{ '★'.repeat(record.rating) }}{{ '☆'.repeat(5 - record.rating) }}
          </template>
          <template v-if="column.key === 'actions'">
            <a-popconfirm title="确认删除此评价？" @confirm="deleteReview(record.id)">
              <a-button size="small" danger>删除</a-button>
            </a-popconfirm>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { getAdminStats, deleteAdminReview } from '../../api/admin'

const data = ref({})

const clickColumns = [
  { title: '地标ID', dataIndex: 'landmarkId', key: 'landmarkId' },
  { title: '点击量', dataIndex: 'count', key: 'count' },
]

const ratingColumns = [
  { title: '地标ID', dataIndex: 'landmarkId', key: 'landmarkId' },
  { title: '平均分', dataIndex: 'avgRating', key: 'avgRating' },
  { title: '评价数', dataIndex: 'reviewCount', key: 'reviewCount' },
]

const reviewColumns = [
  { title: '评价人', dataIndex: 'username', key: 'username', width: 120 },
  { title: '地标', dataIndex: 'landmarkId', key: 'landmarkId', width: 100 },
  { title: '评分', key: 'rating', width: 120 },
  { title: '内容', dataIndex: 'content', key: 'content' },
  { title: '操作', key: 'actions', width: 80 },
]

async function fetchStats() {
  try {
    data.value = await getAdminStats()
  } catch (e) {
    message.error('加载统计数据失败')
  }
}

async function deleteReview(id) {
  try {
    await deleteAdminReview(id)
    message.success('已删除')
    await fetchStats()
  } catch (e) {
    message.error('删除失败')
  }
}

onMounted(fetchStats)
</script>

<style scoped>
.summary-cards {
  margin-bottom: 8px;
}
</style>
