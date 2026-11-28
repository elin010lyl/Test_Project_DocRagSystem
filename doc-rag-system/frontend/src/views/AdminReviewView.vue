<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">文档审核</h2>
        <p class="page-sub">待审核队列：通过后文档进入解析（M4 接入），驳回需填写原因；不能审核本人上传的文档</p>
      </div>
      <div class="head-tools">
        <span v-if="pending.length > 0" class="count-pill">待审核 {{ pending.length }} 份</span>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
      </div>
    </div>

    <div v-loading="loading" class="card-list">
      <el-empty v-if="!loading && pending.length === 0" description="暂无待审核文档" />
      <div v-for="doc in pending" :key="doc.id" class="review-card">
        <div class="doc-icon">
          <el-icon><Document /></el-icon>
        </div>
        <div class="card-main">
          <div class="card-title-row">
            <span class="doc-title">{{ doc.title }}</span>
            <span class="fmt-chip">.{{ doc.fileFormat }}</span>
            <span class="file-size">{{ fmtSize(doc.fileSize) }}</span>
          </div>
          <div class="card-meta">
            <span class="stu-chip"><el-icon><User /></el-icon>{{ doc.uploaderName }}</span>
            <span class="meta-item">文件：{{ doc.fileName }}</span>
            <span class="meta-item">提交时间：{{ doc.submittedAt || '—' }}</span>
          </div>
        </div>
        <div class="card-actions">
          <el-button :icon="View" @click="openPreview(doc)">查看文档</el-button>
          <el-button
            type="success"
            :icon="Select"
            :disabled="doc.uploaderId === me.id"
            @click="onApprove(doc)"
          >
            通过
          </el-button>
          <el-button
            type="danger"
            plain
            :icon="CloseBold"
            :disabled="doc.uploaderId === me.id"
            @click="openReject(doc)"
          >
            驳回
          </el-button>
          <div v-if="doc.uploaderId === me.id" class="self-hint">本人上传，不可自审</div>
        </div>
      </div>
    </div>

    <!-- 驳回原因弹窗（API-09，reason 必填 → B0107） -->
    <el-dialog v-model="rejectVisible" title="驳回文档" width="440px" @closed="rejectReason = ''">
      <p class="reject-doc">驳回「{{ rejectRow ? rejectRow.title : '' }}」，教师修改后可重新提交。</p>
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="请填写驳回原因（必填，将展示给上传教师）"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="reviewing" @click="onReject">确认驳回</el-button>
      </template>
    </el-dialog>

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
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Document, User, Select, CloseBold, View } from '@element-plus/icons-vue'
import { fetchPendingReviews, reviewDocument, documentFileUrl, fetchDocumentText } from '../api/docs'
import { fmtSize } from '../utils/docMeta'
import { session } from '../stores/session'

const me = ref(session.user || {})
const pending = ref([])
const loading = ref(false)

const rejectVisible = ref(false)
const rejectRow = ref(null)
const rejectReason = ref('')
const reviewing = ref(false)

const previewVisible = ref(false)
const previewDoc = ref(null)
const previewText = ref('')
const previewLoading = ref(false)

/** 查看文档：md 拉取文本弹窗预览；docx/pptx 由浏览器下载打开 */
async function openPreview(doc) {
  previewDoc.value = doc
  if (doc.fileFormat === 'md') {
    previewVisible.value = true
    previewLoading.value = true
    previewText.value = ''
    try {
      previewText.value = await fetchDocumentText(doc.id)
    } catch (err) {
      previewVisible.value = false
    } finally {
      previewLoading.value = false
    }
  } else {
    window.open(documentFileUrl(doc.id), '_blank')
  }
}

async function load() {
  loading.value = true
  try {
    pending.value = await fetchPendingReviews()
  } finally {
    loading.value = false
  }
}

async function onApprove(doc) {
  await ElMessageBox.confirm(
    `确认通过「${doc.title}」？通过后进入解析阶段（解析完成即发布，学生提问可引用）。`,
    '审核通过',
    { confirmButtonText: '通过', cancelButtonText: '取消', type: 'success' }
  )
  const updated = await reviewDocument(doc.id, true, null)
  ElMessage.success('审核通过，文档进入解析中（M2 阶段解析为终态）')
  pending.value = pending.value.filter((d) => d.id !== updated.id)
}

function openReject(doc) {
  rejectRow.value = doc
  rejectVisible.value = true
}

async function onReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('驳回原因必填，请填写原因')
    return
  }
  reviewing.value = true
  try {
    const updated = await reviewDocument(rejectRow.value.id, false, rejectReason.value.trim())
    ElMessage.success('已驳回，教师可修改后重新提交')
    rejectVisible.value = false
    pending.value = pending.value.filter((d) => d.id !== updated.id)
  } finally {
    reviewing.value = false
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
.head-tools {
  display: flex;
  gap: 10px;
  align-items: center;
}
.count-pill {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 999px;
  padding: 4px 14px;
  white-space: nowrap;
}

/* ===== 审核卡片流 ===== */
.card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 60px;
}
.review-card {
  background: #ffffff;
  border: 1px solid #e8eef8;
  border-radius: 14px;
  padding: 16px 20px;
  display: flex;
  gap: 14px;
  align-items: flex-start;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.04);
  transition: all 0.15s ease;
}
.review-card:hover {
  border-color: #bcd3fb;
  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.1);
  transform: translateY(-1px);
}
.doc-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  background: var(--brand-soft);
  color: var(--brand);
}
.card-main {
  flex: 1;
  min-width: 0;
}
.card-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.doc-title {
  font-weight: 600;
  font-size: 15px;
  color: #1f2b3e;
}
.fmt-chip {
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
.card-meta {
  display: flex;
  gap: 16px;
  color: #8a93a6;
  font-size: 12px;
  margin-top: 9px;
  flex-wrap: wrap;
  align-items: center;
}
.meta-item {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.stu-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11.5px;
  color: var(--brand-deep);
  background: #ffffff;
  border: 1px solid #dfe9fb;
  border-radius: 999px;
  padding: 1px 10px;
  white-space: nowrap;
}
.stu-chip .el-icon {
  font-size: 12px;
}
.card-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.self-hint {
  color: #d97706;
  font-size: 12px;
  max-width: 90px;
}
.reject-doc {
  margin: 0 0 10px;
  color: #4e5460;
}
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
</style>
