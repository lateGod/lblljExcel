<template>
  <div class="excel-upload">
    <div class="header">
      <h1>Excel文件处理</h1>
      <div class="nav">
        <router-link to="/">返回首页</router-link>
        <!-- 登录功能已取消 <button @click="logout">退出登录</button> -->
      </div>
    </div>

    <div class="upload-section">
      <div class="upload-area" @dragover.prevent @drop.prevent="handleDrop">
        <input
          type="file"
          ref="fileInput"
          accept=".xlsx,.xls"
          @change="handleFileSelect"
          style="display: none"
        />
        <div v-if="!selectedFile" class="upload-placeholder" @click="triggerFileSelect">
          <p>点击选择或拖拽Excel文件到此处</p>
          <p class="hint">支持 .xlsx, .xls 格式 | Sheet1第2行为表头(序号/姓名/身份证/账号/金额/项目编号/项目/支行)</p>
        </div>
        <div v-else class="file-info">
          <p class="file-name">{{ selectedFile.name }}</p>
          <p class="file-size">{{ formatFileSize(selectedFile.size) }}</p>
          <div class="file-actions">
            <button @click="previewFile" :disabled="loading">预览数据</button>
            <button @click="processAndDownload" :disabled="loading" class="primary">
              {{ loading ? '处理中...' : '生成通知书并下载' }}
            </button>
            <button @click="clearFile" class="secondary">重新选择</button>
          </div>
        </div>
      </div>

      <p v-if="error" class="error">{{ error }}</p>
    </div>

    <div v-if="previewData.length > 0" class="preview-section">
      <h2>数据预览（原始Sheet1）</h2>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th v-for="header in previewHeaders" :key="header">{{ header }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(row, index) in previewData" :key="index">
              <td v-for="header in previewHeaders" :key="header">
                {{ row[header] !== null && row[header] !== undefined ? row[header] : '' }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="preview-note">共 {{ previewData.length }} 条数据</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
/* 登录功能已取消
import { useRouter } from 'vue-router'
*/
import { excelApi } from '../services/api'

/* 登录功能已取消
const router = useRouter()
*/
const fileInput = ref<HTMLInputElement | null>(null)
const selectedFile = ref<File | null>(null)
const loading = ref(false)
const error = ref('')
const previewHeaders = ref<string[]>([])
const previewData = ref<Record<string, any>[]>([])

const triggerFileSelect = () => {
  fileInput.value?.click()
}

const handleFileSelect = (event: Event) => {
  const target = event.target as HTMLInputElement
  if (target.files && target.files.length > 0) {
    selectFile(target.files[0])
  }
}

const handleDrop = (event: DragEvent) => {
  if (event.dataTransfer?.files.length) {
    const file = event.dataTransfer.files[0]
    if (file.name.endsWith('.xlsx') || file.name.endsWith('.xls')) {
      selectFile(file)
    } else {
      error.value = '请选择Excel文件（.xlsx 或 .xls）'
    }
  }
}

const selectFile = (file: File) => {
  selectedFile.value = file
  error.value = ''
  previewHeaders.value = []
  previewData.value = []
}

const clearFile = () => {
  selectedFile.value = null
  error.value = ''
  previewHeaders.value = []
  previewData.value = []
  if (fileInput.value) {
    fileInput.value.value = ''
  }
}

const formatFileSize = (bytes: number): string => {
  if (bytes === 0) return '0 Bytes'
  const k = 1024
  const sizes = ['Bytes', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const previewFile = async () => {
  if (!selectedFile.value) return
  loading.value = true
  error.value = ''

  try {
    const response = await excelApi.preview(selectedFile.value)
    previewHeaders.value = response.data.headers
    previewData.value = response.data.data
  } catch (err: any) {
    error.value = err.response?.data?.error || '预览失败，请检查文件格式'
  } finally {
    loading.value = false
  }
}

const processAndDownload = async () => {
  if (!selectedFile.value) return
  loading.value = true
  error.value = ''

  try {
    const response = await excelApi.uploadAndMerge(selectedFile.value)

    // 创建下载链接
    const blob = new Blob([response.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'merged.xlsx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  } catch (err: any) {
    if (err.response?.data instanceof Blob) {
      const text = await err.response.data.text()
      try {
        const json = JSON.parse(text)
        error.value = json.error || '处理失败'
      } catch {
        error.value = '处理失败'
      }
    } else {
      error.value = err.response?.data?.error || '处理失败，请检查文件格式'
    }
  } finally {
    loading.value = false
  }
}

/* 登录功能已取消
const logout = () => {
  localStorage.removeItem('token')
  router.push('/login')
}
*/
</script>

<style scoped>
.excel-upload {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ddd;
}

.header h1 {
  color: #35495e;
  font-size: 24px;
}

.nav {
  display: flex;
  gap: 15px;
  align-items: center;
}

.nav a {
  color: #42b883;
  text-decoration: none;
}

.nav button {
  padding: 8px 16px;
  background-color: #ff6b6b;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}

.nav button:hover {
  background-color: #ee5a5a;
}

.upload-section {
  margin-bottom: 30px;
}

.upload-area {
  border: 2px dashed #ccc;
  border-radius: 8px;
  padding: 40px;
  text-align: center;
  background-color: #fafafa;
  transition: border-color 0.3s;
}

.upload-area:hover {
  border-color: #42b883;
}

.upload-placeholder {
  cursor: pointer;
}

.upload-placeholder p {
  color: #666;
  font-size: 16px;
  margin: 5px 0;
}

.upload-placeholder .hint {
  color: #999;
  font-size: 13px;
}

.file-info {
  text-align: center;
}

.file-name {
  font-size: 18px;
  font-weight: 600;
  color: #35495e;
  margin-bottom: 5px;
}

.file-size {
  color: #999;
  font-size: 13px;
  margin-bottom: 20px;
}

.file-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}

.file-actions button {
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: background-color 0.3s;
}

.file-actions button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.file-actions button.primary {
  background-color: #42b883;
  color: white;
}

.file-actions button.primary:hover:not(:disabled) {
  background-color: #36996f;
}

.file-actions button.secondary {
  background-color: #e0e0e0;
  color: #666;
}

.file-actions button.secondary:hover:not(:disabled) {
  background-color: #d0d0d0;
}

.file-actions button:not(.primary):not(.secondary) {
  background-color: #35495e;
  color: white;
}

.file-actions button:not(.primary):not(.secondary):hover:not(:disabled) {
  background-color: #2a3a4a;
}

.error {
  color: #ff6b6b;
  text-align: center;
  margin-top: 15px;
  font-size: 14px;
}

.preview-section {
  margin-top: 30px;
}

.preview-section h2 {
  color: #35495e;
  margin-bottom: 15px;
  font-size: 18px;
}

.table-wrapper {
  overflow-x: auto;
  border: 1px solid #ddd;
  border-radius: 4px;
}

table {
  width: 100%;
  border-collapse: collapse;
  background-color: white;
}

th, td {
  padding: 12px;
  text-align: left;
  border-bottom: 1px solid #eee;
  font-size: 14px;
}

th {
  background-color: #f8f9fa;
  font-weight: 600;
  color: #35495e;
  position: sticky;
  top: 0;
}

tr:hover {
  background-color: #f8f9fa;
}

td {
  color: #555;
}

.preview-note {
  color: #999;
  font-size: 13px;
  margin-top: 10px;
  text-align: right;
}
</style>