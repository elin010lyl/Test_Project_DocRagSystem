<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">全部文档</h2>
        <p class="page-sub">管理所有课程资料：下架、重新上架、重试解析、逻辑删除（删除后不再被检索召回，记录保留）</p>
      </div>
      <div class="head-tools">
        <el-select v-model="statusFilter" clearable placeholder="按状态筛选" style="width: 140px">
          <el-option v-for="opt in STATUS_FILTER_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
      </div>
    </div>

    <!-- 表格外包圆角面板 -->
    <div class="table-panel">
      <el-table :data="filtered" v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />        <el-table-column prop="title" label="标题" min-width="170" show-overflow-tooltip />
        <el-table-column prop="uploaderName" label="上传人" width="100" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <span class="st-pill" :class="statusClass(row)">
              <i
                class="st-dot"
                :class="{ pulse: !row.deleted && row.status === 'parsing' }"
              ></i>
              {{ statusMeta(row).label }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="格式" width="80">
          <template #default="{ row }">
            <span class="fmt-chip">.{{ row.fileFormat }}</span>
          </template>
        </el-table-column>
        <el-table-column label="大小" width="90">
          <template #default="{ row }">{{ fmtSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="驳回/失败原因" min-width="140">
          <template #default="{ row }">
            <span v-if="row.rejectReason" class="reason-text">{{ row.rejectReason }}</span>
            <span v-else-if="row.failReason" class="reason-text">{{ row.failReason }}</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="140" />
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <template v-if="!row.deleted">
              <el-button link type="primary" :icon="View" @click="openPreview(row)">查看</el-button>
              <el-button
                v-if="row.status === 'published'"
                link
                type="warning"
                :icon="Download"
                @click="onOffline(row)"
              >
                下架
              </el-button>
              <el-button
                v-if="row.status === 'offline'"
                link
                type="success"
                :icon="Upload"
                @click="onRepublish(row)"
              >
                重新上架
              </el-button>
              <el-button
                v-if="row.status === 'parse_failed'"
                link
                type="primary"
                :icon="RefreshRight"
                @click="onRetryParse(row)"
              >
                重试解析
              </el-button>
              <el-button link type="danger" :icon="Delete" @click="onDelete(row)">删除</el-button>
            </template>
            <span v-else class="muted">已删除，仅保留记录</span>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :image-size="80" description="没有符合条件的文档" />
        </template>
      </el-table>
    </div>

    <!-- 文档原文预览（md 内联展示；docx/pptx 走浏览器下载） -->
    <el-dialog
      v-model="previewVisible"
      :title="previewDoc ? `文档预览：${previewDoc.title}` : '文档预览'"
      width="680px"
      @closed="previewDoc = null; previewText = ''"
    >
      <div v-loading="previewLoading" class="preview-body">
        <pre class="preview-text">{{ previewText }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Download, Upload, RefreshRight, Delete, View } from '@element-plus/icons-vue'
import {
  fetchAllDocuments,
  offlineDocument,
  republishDocument,
  retryParse,
  deleteDocument,
  documentFileUrl,
  fetchDocumentText
} from '../api/docs'
import { statusMeta, STATUS_FILTER_OPTIONS, fmtSize } from '../utils/docMeta'

const docs = ref([])
const loading = ref(false)
const statusFilter = ref('')

const previewVisible = ref(false)
const previewDoc = ref(null)
const previewText = ref('')
const previewLoading = ref(false)

/** 查看文档：md 拉取文本弹窗预览；docx/pptx 由浏览器下载打开 */
async function openPreview(row) {
  previewDoc.value = row
  if (row.fileFormat === 'md') {
    previewVisible.value = true
    previewLoading.value = true
    previewText.value = ''
    try {
      previewText.value = await fetchDocumentText(row.id)
    } catch (err) {
      previewVisible.value = false
    } finally {
      previewLoading.value = false
    }
  } else {
    window.open(documentFileUrl(row.id), '_blank')
  }
}

const filtered = computed(() => {
  if (!statusFilter.value) return docs.value
  if (statusFilter.value === 'deleted') return docs.value.filter((d) => d.deleted)
  return docs.value.filter((d) => !d.deleted && d.status === statusFilter.value)
})

// 状态 → 彩色胶囊样式类（草稿灰 / 待审核琥珀 / 解析中蓝 / 已发布绿 / 驳回红 / 下架灰）
const STATUS_CLS = {
  draft: 'st-draft',
  pending: 'st-pending',
  parsing: 'st-parsing',
  published: 'st-published',
  rejected: 'st-rejected',
  parse_failed: 'st-parse_failed',
  offline: 'st-offline'
}
function statusClass(doc) {
  if (doc.deleted) return 'st-deleted'
  return STATUS_CLS[doc.status] || 'st-draft'
}

async function load() {
  loading.value = true
  try {
    docs.value = await fetchAllDocuments()
  } finally {
    loading.value = false
  }
}

function replaceRow(updated) {
  const idx = docs.value.findIndex((d) => d.id === updated.id)
  if (idx >= 0) docs.value.splice(idx, 1, updated)
}

async function onOffline(row) {
  await ElMessageBox.confirm(
    `确认下架「${row.title}」？下架后学生提问将无法引用该文档。`,
    '下架文档',
    { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' }
  )
  replaceRow(await offlineDocument(row.id))
  ElMessage.success('已下架')
}

async function onRepublish(row) {
  await ElMessageBox.confirm(
    `确认重新上架「${row.title}」？上架后将重新解析，成功即恢复发布。`,
    '重新上架',
    { confirmButtonText: '上架', cancelButtonText: '取消', type: 'info' }
  )
  replaceRow(await republishDocument(row.id))
  ElMessage.success('已重新上架，文档进入解析中')
}

async function onRetryParse(row) {
  await ElMessageBox.confirm(
    `确认重试解析「${row.title}」？`,
    '重试解析',
    { confirmButtonText: '重试', cancelButtonText: '取消', type: 'info' }
  )
  replaceRow(await retryParse(row.id))
  ElMessage.success('已重新进入解析中')
}

async function onDelete(row) {
  await ElMessageBox.confirm(
    `确认逻辑删除「${row.title}」？删除后不再被检索召回，记录与历史问答保留可查。`,
    '逻辑删除',
    { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
  )
  replaceRow(await deleteDocument(row.id))
  ElMessage.success('已删除（逻辑删除，记录保留）')
}

onMounted(load)
</script>

<style scoped>
/* ===== 页头（对齐 StudentAskView 高级化风格） ===== */
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 18px;
}
.page-title {
  margin: 0 0 5px;
  font-size: 20px;
  font-weight: 700;
  color: #1f2b3e;
}
.page-sub {
  margin: 0;
  font-size: 12.5px;
  color: #9aa7bd;
}
.head-tools {
  display: flex;
  gap: 8px;
  align-items: center;
}

/* ===== 表格圆角面板 ===== */
.table-panel {
  background: #ffffff;
  border: 1px solid #e8eef8;
  border-radius: 16px;
  padding: 6px 12px 10px;
  box-shadow: 0 4px 16px rgba(37, 99, 235, 0.06);
  overflow: hidden;
}
.table-panel :deep(.el-table) {
  --el-table-border-color: #eef3fb;
  --el-table-header-bg-color: #f6f9ff;
  background: transparent;
}
.table-panel :deep(.el-table th.el-table__cell) {
  color: #4a5a75;
  font-weight: 600;
}
.table-panel :deep(.el-table__row:hover > td.el-table__cell) {
  background: #f3f8ff !important;
}
.table-panel :deep(.el-table__inner-wrapper::before) {
  height: 0;
}

/* ===== 状态彩色胶囊 ===== */
.st-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 500;
  border-radius: 999px;
  padding: 3px 11px;
  white-space: nowrap;
}
.st-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  flex: none;
}
.st-draft {
  background: #f2f6fc;
  color: #5f6f85;
}
.st-pending {
  background: #fdf3e3;
  color: #d97706;
}
.st-parsing {
  background: #eaf1ff;
  color: var(--brand);
}
.st-published {
  background: #e8f8ee;
  color: #16a34a;
}
.st-rejected,
.st-parse_failed,
.st-deleted {
  background: #fdecec;
  color: #dc2626;
}
.st-offline {
  background: #f2f6fc;
  color: #9aa7bd;
}
.fmt-chip {
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 999px;
  padding: 1px 8px;
}
.reason-text {
  color: #f56c6c;
  font-size: 12px;
  max-width: 130px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: inline-block;
}
.muted {
  color: #b0b4bc;
  font-size: 12px;
}

/* 文档预览弹窗 */
.preview-body {
  min-height: 120px;
  max-height: 55vh;
  overflow: auto;
}
.preview-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13.5px;
  line-height: 1.8;
  color: #33445e;
  font-family: 'PingFang SC', 'Microsoft YaHei', monospace;
}

/* 解析中呼吸动画 */
.pulse {
  animation: pulse 1.6s ease-in-out infinite;
}
@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.45;
  }
}
</style>
