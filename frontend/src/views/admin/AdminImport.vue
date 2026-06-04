<template>
  <div>
    <a-typography-title :level="4">导入 / 导出</a-typography-title>
    <a-typography-paragraph type="secondary">
      首次部署时系统会自动从 classpath JSON 导入。此处可手动重新导入或导出备份。
    </a-typography-paragraph>
    <a-space direction="vertical" size="large" style="margin-top: 24px">
      <a-card title="景点">
        <a-space>
          <a-button :loading="loadingLandmarks" @click="doImportLandmarks">从 JSON 导入景点</a-button>
          <a-button :loading="exportingLandmarks" @click="doExportLandmarks">导出 JSON</a-button>
        </a-space>
      </a-card>
      <a-card title="题目">
        <a-space>
          <a-button :loading="loadingQuiz" @click="doImportQuiz">从 JSON 导入题目</a-button>
          <a-button :loading="exportingQuiz" @click="doExportQuiz">导出 JSON</a-button>
        </a-space>
      </a-card>
    </a-space>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { message } from 'ant-design-vue'
import { importLandmarks, importQuiz, exportLandmarks, exportQuiz } from '../../api/admin'

const loadingLandmarks = ref(false)
const loadingQuiz = ref(false)
const exportingLandmarks = ref(false)
const exportingQuiz = ref(false)

function downloadJson(filename, data) {
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = filename
  a.click()
  URL.revokeObjectURL(a.href)
}

async function doImportLandmarks() {
  loadingLandmarks.value = true
  try {
    const res = await importLandmarks()
    message.success(`导入 ${res.imported} 条，共 ${res.total} 条`)
  } catch {
    message.error('导入失败')
  } finally {
    loadingLandmarks.value = false
  }
}

async function doImportQuiz() {
  loadingQuiz.value = true
  try {
    const res = await importQuiz()
    message.success(`导入 ${res.imported} 条，共 ${res.total} 条`)
  } catch {
    message.error('导入失败')
  } finally {
    loadingQuiz.value = false
  }
}

async function doExportLandmarks() {
  exportingLandmarks.value = true
  try {
    const data = await exportLandmarks()
    downloadJson('landmarks-export.json', data)
  } finally {
    exportingLandmarks.value = false
  }
}

async function doExportQuiz() {
  exportingQuiz.value = true
  try {
    const data = await exportQuiz()
    downloadJson('quiz-export.json', data)
  } finally {
    exportingQuiz.value = false
  }
}
</script>
