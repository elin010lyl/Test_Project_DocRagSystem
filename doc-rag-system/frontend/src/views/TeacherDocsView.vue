<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">我的文档</h2>
        <p class="page-sub">上传课程资料并提交审核，审核通过后学生提问即可引用（仅支持 .docx/.md/.pptx，≤ 20MB）</p>
      </div>
      <el-button type="primary" class="primary-btn" :icon="Upload" @click="openUpload">上传文档</el-button>
    </div>

    <!-- 表格外包圆角面板 -->
    <div class="table-panel">
      <el-table :data="docs" v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="文件" min-width="200">
          <template #default="{ row }">
            <div class="file-cell">
              <span class="file-name">{{ row.fileName }}</span>
              <span class="fmt-chip">.{{ row.fileFormat }}</span>
              <span class="file-size">{{ fmtSize(row.fileSize) }}</span>
            </div>
          </template>
        </el-table-column>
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
        <el-table-column label="驳回原因" min-width="150">
          <template #default="{ row }">
            <el-tooltip v-if="row.rejectReason" :content="row.rejectReason" placement="top">
              <span class="reject-text">{{ row.rejectReason }}</span>
            </el-tooltip>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="submittedAt" label="提交时间" width="140">
          <template #default="{ row }">{{ row.submittedAt || '—' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="140" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="!row.deleted">
              <el-button
                v-if="row.status === 'draft'"
                link
                type="primary"
                :icon="Promotion"
                @click="onSubmit(row)"
              >
                提交审核
              </el-button>
              <el-button
                v-if="row.status === 'rejected'"
                link
                type="warning"
                :icon="EditPen"
                @click="openResubmit(row)"
              >
                修改重传
              </el-button>
              <span v-if="row.status === 'pending'" class="muted">等待审核</span>
              <span v-if="row.status === 'parsing'" class="muted">解析中</span>
              <span v-if="row.status === 'published'" class="muted">已生效</span>
            </template>
            <span v-else class="muted">已删除</span>
          </template>
        </el-table-column>
        <template #empty>暂无文档，点击右上角「上传文档」开始</template>
      </el-table>
    </div>

    <!-- 上传弹窗（API-05） -->
    <el-dialog v-model="uploadVisible" title="上传文档" width="480px" @closed="resetForm('upload')">
      <el-form label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="uploadTitle" placeholder="文档标题（必填）" maxlength="200" />
        </el-form-item>
        <el-form-item label="文件" required>
          <el-upload
            :auto-upload="false"
            :limit="1"
            :on-change="(f) => (uploadFile = f.raw)"
            :on-remove="() => (uploadFile = null)"
            accept=".docx,.md,.pptx"
            drag
          >
            <div class="upload-hint">点击或拖拽文件到此处</div>
            <template #tip>
              <div class="upload-tip">仅支持 .docx / .md / .pptx，单份不超过 20MB（.pdf 本期不支持）</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="onUpload">保存为草稿</el-button>
      </template>
    </el-dialog>

    <!-- 修改重传弹窗（API-07，新版本覆盖旧版本） -->
    <el-dialog v-model="resubmitVisible" title="修改重传" width="480px" @closed="resetForm('resubmit')">
      <el-alert type="warning" :closable="false" show-icon class="resubmit-alert">
        <template #title>驳回原因：{{ resubmitRow ? resubmitRow.rejectReason : '' }}</template>
        修改后重新提交，新版本将覆盖旧版本；通过审核后学生即可检索到该文档。
      </el-alert>
      <el-form label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="resubmitTitle" maxlength="200" />
        </el-form-item>
        <el-form-item label="新文件" required>
          <el-upload
            :auto-upload="false"
            :limit="1"
            :on-change="(f) => (resubmitFile = f.raw)"
            :on-remove="() => (resubmitFile = null)"
            accept=".docx,.md,.pptx"
            drag
          >
            <div class="upload-hint">点击或拖拽修改后的文件到此处</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resubmitVisible = false">取消</el-button>
        <el-button type="primary" :loading="resubmitting" @click="onResubmit">重新提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Upload, Promotion, EditPen } from '@element-plus/icons-vue'
import { fetchMyDocuments, uploadDocument, submitForReview, resubmitDocument } from '../api/docs'
import { statusMeta, fmtSize } from '../utils/docMeta'

const docs = ref([])
const loading = ref(false)

const uploadVisible = ref(false)
const uploadTitle = ref('')
const uploadFile = ref(null)
const uploading = ref(false)

const resubmitVisible = ref(false)
const resubmitRow = ref(null)
const resubmitTitle = ref('')
const resubmitFile = ref(null)
const resubmitting = ref(false)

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
    docs.value = await fetchMyDocuments()
  } finally {
    loading.value = false
  }
}

function openUpload() {
  uploadVisible.value = true
}

function openResubmit(row) {
  resubmitRow.value = row
  resubmitTitle.value = row.title
  resubmitVisible.value = true
}

function resetForm(kind) {
  if (kind === 'upload') {
    uploadTitle.value = ''
    uploadFile.value = null
  } else {
    resubmitRow.value = null
    resubmitTitle.value = ''
    resubmitFile.value = null
  }
}

/** 前端先行校验格式与大小（服务端二次校验，B0101/B0102/B0103） */
function validateLocal(title, file) {
  if (!title || !title.trim()) {
    ElMessage.warning('文档标题为必填项')
    return false
  }
  if (!file) {
    ElMessage.warning('请选择要上传的文件')
    return false
  }
  const ext = file.name.split('.').pop().toLowerCase()
  if (!['docx', 'md', 'pptx'].includes(ext)) {
    ElMessage.error('不支持的文件格式 .' + ext + '：仅支持 .docx/.md/.pptx')
    return false
  }
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.error('文件超过大小上限：单份不能超过 20MB')
    return false
  }
  return true
}

async function onUpload() {
  if (!validateLocal(uploadTitle.value, uploadFile.value)) return
  uploading.value = true
  try {
    await uploadDocument(uploadTitle.value.trim(), uploadFile.value)
    ElMessage.success('上传成功，已保存为草稿')
    uploadVisible.value = false
    await load()
  } finally {
    uploading.value = false
  }
}

async function onSubmit(row) {
  await ElMessageBox.confirm(`确认提交「${row.title}」进入审核？`, '提交审核', {
    confirmButtonText: '提交',
    cancelButtonText: '再想想',
    type: 'info'
  })
  const updated = await submitForReview(row.id)
  ElMessage.success('已提交审核（当前状态：待审核）')
  Object.assign(row, updated)
}

async function onResubmit() {
  if (!validateLocal(resubmitTitle.value, resubmitFile.value)) return
  resubmitting.value = true
  try {
    await resubmitDocument(resubmitRow.value.id, resubmitTitle.value.trim(), resubmitFile.value)
    ElMessage.success('已重新提交审核，等待管理员处理')
    resubmitVisible.value = false
    await load()
  } finally {
    resubmitting.value = false
  }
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
/* 渐变主色上传按钮 */
.primary-btn {
  --el-button-bg-color: var(--brand);
  --el-button-border-color: var(--brand);
  --el-button-hover-bg-color: var(--brand-deep);
  --el-button-hover-border-color: var(--brand-deep);
  --el-button-active-bg-color: var(--brand-deep);
  --el-button-active-border-color: var(--brand-deep);
  border-radius: 10px;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.28);
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.primary-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.35);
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

/* ===== 文件单元格 ===== */
.file-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.file-name {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.fmt-chip {
  flex-shrink: 0;
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 999px;
  padding: 1px 8px;
}
.file-size {
  color: #9aa7bd;
  font-size: 12px;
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
.reject-text {
  color: #f56c6c;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: inline-block;
  cursor: default;
}
.muted {
  color: #b0b4bc;
  font-size: 12px;
}
.upload-hint {
  padding: 18px 0;
  color: #8a8f99;
  font-size: 13px;
}
.upload-tip {
  color: #b0b4bc;
  font-size: 12px;
  margin-top: 6px;
}
.resubmit-alert {
  margin-bottom: 14px;
  border-radius: 10px;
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
