<template>
  <a-tooltip v-if="isAdmin" placement="left" title="编辑此内容">
    <a-button
      class="admin-float-btn"
      type="primary"
      shape="circle"
      size="large"
      @click="goAdmin"
    >
      ✎
    </a-button>
  </a-tooltip>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAuthMe } from '../api/admin'

const props = defineProps({
  to: { type: String, required: true },
})

const router = useRouter()
const isAdmin = ref(false)

onMounted(async () => {
  try {
    const me = await getAuthMe()
    if (me && me.role === 'ADMIN') {
      isAdmin.value = true
    }
  } catch { /* 未登录，不显示 */ }
})

function goAdmin() {
  router.push(props.to)
}
</script>

<style scoped>
.admin-float-btn {
  position: fixed;
  bottom: 32px;
  right: 32px;
  z-index: 999;
  width: 52px;
  height: 52px;
  font-size: 22px;
  box-shadow: 0 4px 14px rgba(127, 29, 29, 0.35);
  transition: transform 0.2s, box-shadow 0.2s;
}
.admin-float-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 20px rgba(127, 29, 29, 0.5);
}
</style>
