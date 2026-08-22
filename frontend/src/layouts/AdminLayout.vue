<template>
  <a-layout class="admin-layout">
    <a-layout-sider v-model:collapsed="collapsed" theme="light" width="220">
      <div class="logo" @click="showEditName = true" title="点击修改项目名称">
        {{ projectName || '疆红数创' }}管理
        <EditOutlined class="logo-edit-icon" />
      </div>
      <a-menu v-model:selectedKeys="selectedKeys" mode="inline" @click="onMenu">
        <a-menu-item key="/admin/landmarks">景点管理</a-menu-item>
        <a-menu-item key="/admin/quiz">题目管理</a-menu-item>
        <a-menu-item key="/admin/history">历史管理</a-menu-item>
        <a-menu-item key="/admin/qa">问答管理</a-menu-item>
        <a-menu-item key="/admin/import">导入导出</a-menu-item>
        <a-menu-item key="/admin/stats">数据统计</a-menu-item>
      </a-menu>
    </a-layout-sider>
    <a-layout>
      <a-layout-header class="header">
        <a-space>
          <a-typography-text>{{ adminPhone }}</a-typography-text>
          <a-button type="link" @click="showEditName = true">修改项目名称</a-button>
          <a-button type="link" @click="$router.push('/')">返回前台</a-button>
          <a-button type="link" danger @click="logout">退出</a-button>
        </a-space>
      </a-layout-header>
      <a-layout-content class="content">
        <router-view v-slot="{ Component, route: childRoute }">
          <component :is="Component" :key="childRoute.name || childRoute.path" />
        </router-view>
      </a-layout-content>
    </a-layout>
  </a-layout>

  <a-modal v-model:open="showEditName" title="修改项目名称" :maskClosable="false" @ok="saveProjectName" @cancel="cancelEditName" :confirmLoading="savingName">
    <a-form layout="vertical">
      <a-tabs v-model:activeKey="localeTab">
        <a-tab-pane v-for="loc in supportedLocales" :key="loc.code" :tab="loc.name" />
      </a-tabs>
      <a-form-item :label="`项目名称（${localeTab}）`">
        <a-input v-model:value="editNames[localeTab]" :placeholder="`请输入${localeTab}项目名称`" @pressEnter="saveProjectName" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { EditOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { supportedLocales, makeEmptyI18n } from '../i18n'
import api from '../api/client'
import { getAuthMe, getProjectName, updateProjectName } from '../api/admin'
import { clearAuthCache } from '../router'

const route = useRoute()
const router = useRouter()
const collapsed = ref(false)
function resolveMenuKey(p) {
  if (p.startsWith('/admin/landmarks')) return '/admin/landmarks'
  if (p.startsWith('/admin/quiz')) return '/admin/quiz'
  if (p.startsWith('/admin/history')) return '/admin/history'
  if (p.startsWith('/admin/qa')) return '/admin/qa'
  if (p.startsWith('/admin/import')) return '/admin/import'
  if (p.startsWith('/admin/stats')) return '/admin/stats'
  return '/admin/landmarks'
}
const selectedKeys = ref([resolveMenuKey(route.path)])
const adminPhone = ref('')
const projectName = ref('')
const projectNameMap = ref(makeEmptyI18n())
const showEditName = ref(false)
const editNames = ref(makeEmptyI18n())
const localeTab = ref('zh')
const savingName = ref(false)

watch(() => route.path, (p) => {
  selectedKeys.value = [resolveMenuKey(p)]
})

onMounted(async () => {
  try {
    const me = await getAuthMe()
    adminPhone.value = me.phone || ''
  } catch {
    adminPhone.value = ''
  }
  try {
    const res = await getProjectName()
    if (res.projectName) {
      const map = typeof res.projectName === 'object' ? res.projectName : { zh: res.projectName }
      projectNameMap.value = { ...makeEmptyI18n(), ...map }
      editNames.value = { ...projectNameMap.value }
      const zhName = map.zh || Object.values(map)[0] || ''
      projectName.value = zhName
      window.__projectName = zhName
      document.title = document.title.replace('疆红数创', zhName)
    }
  } catch { /* ignore */ }
})

function onMenu({ key }) {
  router.push(key)
}

async function logout() {
  await api.post('/api/logout')
  localStorage.removeItem('xjred_user')
  clearAuthCache()
  window.dispatchEvent(new Event('storage'))
  router.push('/login')
}

function cancelEditName() {
  showEditName.value = false
  editNames.value = { ...projectNameMap.value }
}

async function saveProjectName() {
  const zhName = (editNames.value.zh || '').trim()
  if (!zhName) {
    message.warning('项目名称不能为空')
    return
  }
  savingName.value = true
  try {
    await updateProjectName(editNames.value)
    projectNameMap.value = { ...editNames.value }
    projectName.value = zhName
    window.__projectName = zhName
    document.title = document.title.replace(/疆红数创/g, zhName)
    message.success('项目名称已更新')
    showEditName.value = false
  } catch {
    message.error('修改失败')
  } finally {
    savingName.value = false
  }
}

watch(showEditName, (val) => {
  if (val) {
    editNames.value = { ...projectNameMap.value }
    localeTab.value = 'zh'
  }
})
</script>

<style scoped>
.admin-layout { min-height: 100vh; }
.logo { padding: 16px; font-weight: 700; color: #7f1d1d; text-align: center; cursor: pointer; user-select: none; transition: background 0.2s; }
.logo:hover { background: #f5f5f5; }
.logo-edit-icon { font-size: 12px; margin-left: 4px; opacity: 0.5; }
.header { background: #fff; padding: 0 24px; display: flex; justify-content: flex-end; align-items: center; border-bottom: 1px solid #f0f0f0; }
.content { margin: 24px; padding: 24px; background: #fff; min-height: 360px; border-radius: 8px; }
</style>
