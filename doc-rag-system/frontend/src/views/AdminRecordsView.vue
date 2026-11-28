<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">记录与反馈</h2>
        <p class="page-sub">查看全部问答记录，复核学生反馈（复核留痕写入审计日志）</p>
      </div>
      <el-button :icon="Refresh" @click="reloadActive">刷新</el-button>
    </div>

    <el-tabs v-model="activeTab" class="main-tabs">
      <!-- Tab 1：全部问答记录（API-17） -->
      <el-tab-pane label="问答记录" name="records">
        <!-- 筛选栏：关键词搜索 + 胶囊分段（类型 / 时间范围） -->
        <div class="filter-bar">
          <el-input
            v-model="filters.keyword"
            class="search-input"
            placeholder="搜索问题或答案关键词"
            clearable
            @keyup.enter="loadRecords"
          />
          <div class="seg">
            <span :class="{ on: filters.type === '' }" @click="setType('')">全部</span>
            <span
              v-for="opt in ANSWER_TYPE_OPTIONS"
              :key="opt.value"
              :class="{ on: filters.type === opt.value }"
              @click="setType(opt.value)"
            >{{ opt.label }}</span>
          </div>
          <div class="seg">
            <span :class="{ on: timeRange === '' }" @click="setRange('')">全部时间</span>
            <span :class="{ on: timeRange === 'today' }" @click="setRange('today')">今天</span>
            <span :class="{ on: timeRange === '7d' }" @click="setRange('7d')">近 7 天</span>
            <span :class="{ on: timeRange === '30d' }" @click="setRange('30d')">近 30 天</span>
          </div>
          <el-button text @click="resetRecords">重置</el-button>
        </div>

        <!-- 记录卡片流（管理员视角：卡片带提问人徽章与反馈信息） -->
        <div v-loading="recordsLoading" class="feed">
          <div v-for="row in records" :key="row.id" class="rec" @click="openRecord(row)">
            <div class="rec-icon" :class="typeMeta(row).cls">
              <el-icon><component :is="typeMeta(row).icon" /></el-icon>
            </div>
            <div class="rec-main">
              <div class="rec-q">{{ row.question }}</div>
              <div class="rec-a">{{ previewText(row) }}</div>
              <div v-if="row.feedback && row.feedback.comment" class="rec-fb-comment">
                反馈备注：{{ row.feedback.comment }}
              </div>
              <div class="rec-meta">
                <span class="stu-chip"><el-icon><User /></el-icon>{{ row.studentName }}</span>
                <span class="tag" :class="typeMeta(row).cls">{{ typeMeta(row).label }}</span>
                <span
                  v-if="row.feedback"
                  class="tag"
                  :class="row.feedback.type === 'useful' ? 'ok' : 'err'"
                >{{ feedbackMeta(row.feedback.type).label }}</span>
                <span v-else class="tag plain">未反馈</span>
                <span
                  v-for="(s, i) in previewSources(row)"
                  :key="i"
                  class="src-chip"
                >《{{ s.docTitle }}》{{ s.location ? ' · ' + s.location : '' }}</span>
                <span v-if="extraSourceCount(row) > 0" class="src-chip">+{{ extraSourceCount(row) }}</span>
                <span class="tag plain">{{ qaNo(row.id) }}</span>
              </div>
            </div>
            <div class="rec-side">
              <span class="rec-time">{{ relTime(row.createdAt) }}</span>
              <el-button link type="primary" class="view-btn" @click.stop="openRecord(row)">查看详情</el-button>
            </div>
          </div>
          <div v-if="!recordsLoading && records.length === 0" class="feed-empty">暂无问答记录</div>
        </div>
      </el-tab-pane>

      <!-- Tab 2：反馈复核（API-19 / API-20，仅管理员可复核） -->
      <el-tab-pane label="反馈复核" name="feedbacks">
        <div v-loading="fbLoading" class="fb-feed">
          <div v-for="row in feedbacks" :key="row.id" class="fb-card">
            <div class="fb-icon" :class="row.type === 'useful' ? 'ok' : 'err'">
              <el-icon>
                <component :is="row.type === 'useful' ? CircleCheck : CircleClose" />
              </el-icon>
            </div>
            <div class="fb-main">
              <div class="fb-head">
                <span class="stu-chip"><el-icon><User /></el-icon>{{ row.studentName }}</span>
                <span class="tag" :class="row.type === 'useful' ? 'ok' : 'err'">
                  {{ feedbackMeta(row.type).label }}
                </span>
                <span class="tag plain">{{ fbNo(row.id) }}</span>
              </div>
              <div class="fb-q">{{ row.question }}</div>
              <div class="fb-comment">{{ row.comment || '—' }}</div>
            </div>
            <div class="fb-side">
              <span class="tag" :class="reviewCls(row.reviewStatus)">
                {{ reviewStatusMeta(row.reviewStatus).label }}
              </span>
              <span class="rec-time">{{ relTime(row.createdAt) }}</span>
              <div v-if="row.reviewStatus === 'pending'" class="fb-actions">
                <el-button
                  type="primary"
                  size="small"
                  :loading="reviewingId === row.id"
                  @click="onReview(row, 'confirmed')"
                >
                  标记确认
                </el-button>
                <el-button size="small" @click="onReview(row, 'ignored')">忽略</el-button>
              </div>
              <span v-else-if="row.reviewerName" class="reviewer-line">
                {{ row.reviewerName }} · {{ row.reviewedAt || '' }}
              </span>
            </div>
          </div>
          <div v-if="!fbLoading && feedbacks.length === 0" class="feed-empty">暂无反馈</div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <QaDetailDialog v-model="detailVisible" :record="detailRow" title="问答详情（只读）" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, ChatLineSquare, Warning, CircleClose, CircleCheck, User } from '@element-plus/icons-vue'
import { fetchAllFeedbacks, fetchAllRecords, reviewFeedback } from '../api/qa'
import { ANSWER_TYPE_OPTIONS, answerTypeMeta, fbNo, feedbackMeta, qaNo, reviewStatusMeta } from '../utils/qaMeta'
import QaDetailDialog from '../components/QaDetailDialog.vue'

const activeTab = ref('records')

const records = ref([])
const recordsLoading = ref(false)
const filters = reactive({ keyword: '', type: '', from: '', to: '' })

const feedbacks = ref([])
const fbLoading = ref(false)
const reviewingId = ref(null)

const detailVisible = ref(false)
const detailRow = ref(null)

// 当前时间范围快捷筛选（today / 7d / 30d / ''），仍走原有 from/to 请求参数
const timeRange = ref('')

// 记录类型 → 图标 / 配色（ok 绿 / warn 琥珀 / err 红）
const TYPE_ICON = { normal: ChatLineSquare, no_evidence: Warning, model_unavailable: CircleClose }
const TYPE_CLS = { normal: 'ok', no_evidence: 'warn', model_unavailable: 'err' }
function typeMeta(row) {
  const m = answerTypeMeta(row.answerType)
  return {
    label: m.label,
    icon: TYPE_ICON[row.answerType] || ChatLineSquare,
    cls: TYPE_CLS[row.answerType] || 'plain'
  }
}

// 反馈复核状态 → 配色（待复核琥珀 / 已确认绿 / 已忽略灰）
const REVIEW_CLS = { pending: 'warn', confirmed: 'ok', ignored: 'plain' }
function reviewCls(status) {
  return REVIEW_CLS[status] || 'plain'
}

// 卡片上的答案摘要行（降级类型展示固定提示语）
function previewText(row) {
  if (row.answerType === 'normal') return row.answer || '（无回答内容）'
  if (row.answerType === 'no_evidence') return '知识库中没有找到相关依据，建议换一种问法或等待资料补充'
  return '回答服务暂时不可用，请稍后重试'
}

// 来源文档胶囊：最多展示 2 个，其余折叠为 +N
function previewSources(row) {
  return (row.sources || []).slice(0, 2)
}
function extraSourceCount(row) {
  return Math.max((row.sources || []).length - 2, 0)
}

// 相对时间：今天 HH:mm / 昨天 HH:mm / M月d日
function relTime(s) {
  if (!s) return '—'
  const d = new Date(String(s).replace(' ', 'T'))
  if (isNaN(d.getTime())) return s
  const pad = (n) => String(n).padStart(2, '0')
  const hm = pad(d.getHours()) + ':' + pad(d.getMinutes())
  const dayStart = (x) => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime()
  const diffDays = (dayStart(new Date()) - dayStart(d)) / 86400000
  if (diffDays === 0) return '今天 ' + hm
  if (diffDays === 1) return '昨天 ' + hm
  return (d.getMonth() + 1) + '月' + d.getDate() + '日'
}

function setType(v) {
  filters.type = v
  loadRecords()
}

function setRange(key) {
  timeRange.value = key
  const fmt = (d) =>
    d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
  const to = new Date()
  const from = new Date()
  if (key === 'today') {
    filters.from = fmt(to)
    filters.to = fmt(to)
  } else if (key === '7d') {
    from.setDate(from.getDate() - 6)
    filters.from = fmt(from)
    filters.to = fmt(to)
  } else if (key === '30d') {
    from.setDate(from.getDate() - 29)
    filters.from = fmt(from)
    filters.to = fmt(to)
  } else {
    filters.from = ''
    filters.to = ''
  }
  loadRecords()
}

async function loadRecords() {
  recordsLoading.value = true
  try {
    records.value = await fetchAllRecords({
      keyword: filters.keyword || undefined,
      type: filters.type || undefined,
      from: filters.from || undefined,
      to: filters.to || undefined
    })
  } finally {
    recordsLoading.value = false
  }
}

function resetRecords() {
  filters.keyword = ''
  filters.type = ''
  filters.from = ''
  filters.to = ''
  timeRange.value = ''
  loadRecords()
}

function openRecord(row) {
  detailRow.value = row
  detailVisible.value = true
}

async function loadFeedbacks() {
  fbLoading.value = true
  try {
    feedbacks.value = await fetchAllFeedbacks()
  } finally {
    fbLoading.value = false
  }
}

async function onReview(row, result) {
  reviewingId.value = row.id
  try {
    await reviewFeedback(row.id, result)
    ElMessage.success(result === 'confirmed' ? '已标记确认' : '已忽略该反馈')
    await loadFeedbacks()
  } finally {
    reviewingId.value = null
  }
}

function reloadActive() {
  if (activeTab.value === 'records') loadRecords()
  else loadFeedbacks()
}

onMounted(() => {
  loadRecords()
  loadFeedbacks()
})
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

/* ===== 主 Tab 美化 ===== */
.main-tabs :deep(.el-tabs__item) {
  font-size: 14px;
  color: #5f6f85;
  transition: color 0.15s ease;
}
.main-tabs :deep(.el-tabs__item.is-active) {
  color: var(--brand);
  font-weight: 600;
}
.main-tabs :deep(.el-tabs__active-bar) {
  background: var(--brand);
  height: 3px;
  border-radius: 3px;
}
.main-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background: #e8eef8;
}

/* ===== 筛选栏 ===== */
.filter-bar {
  background: #ffffff;
  border: 1px solid #e8eef8;
  border-radius: 14px;
  padding: 12px 16px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 16px;
  box-shadow: 0 2px 10px rgba(37, 99, 235, 0.05);
}
.search-input {
  width: 230px;
}
.search-input :deep(.el-input__wrapper) {
  border-radius: 999px;
}
.seg {
  display: flex;
  background: #f2f6fc;
  border-radius: 999px;
  padding: 3px;
}
.seg span {
  padding: 5px 14px;
  border-radius: 999px;
  font-size: 12.5px;
  color: #5f6f85;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.15s ease;
}
.seg span:hover:not(.on) {
  color: var(--brand);
}
.seg span.on {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(37, 99, 235, 0.15);
}

/* ===== 记录卡片流 ===== */
.feed {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 60px;
}
.rec {
  background: #ffffff;
  border: 1px solid #e8eef8;
  border-radius: 14px;
  padding: 14px 18px;
  display: flex;
  gap: 14px;
  align-items: flex-start;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.04);
  transition: all 0.15s ease;
}
.rec:hover {
  border-color: #bcd3fb;
  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.1);
  transform: translateY(-1px);
}
.rec-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}
.rec-icon.ok {
  background: #e8f8ee;
  color: #16a34a;
}
.rec-icon.warn {
  background: #fdf3e3;
  color: #d97706;
}
.rec-icon.err {
  background: #fdecec;
  color: #dc2626;
}
.rec-icon.plain {
  background: #f2f6fc;
  color: #5f6f85;
}
.rec-main {
  flex: 1;
  min-width: 0;
}
.rec-q {
  font-size: 14.5px;
  font-weight: 600;
  color: #1f2b3e;
  line-height: 1.5;
}
.rec-a {
  font-size: 12.5px;
  color: #5f6f85;
  margin-top: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rec-fb-comment {
  font-size: 12px;
  color: #8a93a6;
  margin-top: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rec-meta {
  display: flex;
  gap: 8px;
  margin-top: 9px;
  flex-wrap: wrap;
  align-items: center;
}
.tag {
  font-size: 11.5px;
  border-radius: 999px;
  padding: 2px 10px;
  line-height: 1.6;
  white-space: nowrap;
}
.tag.ok {
  background: #e8f8ee;
  color: #16a34a;
}
.tag.warn {
  background: #fdf3e3;
  color: #d97706;
}
.tag.err {
  background: #fdecec;
  color: #dc2626;
}
.tag.plain {
  background: #f2f6fc;
  color: #5f6f85;
}
.src-chip {
  font-size: 11.5px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 999px;
  padding: 2px 10px;
  max-width: 280px;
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
.rec-side {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}
.rec-time {
  font-size: 12px;
  color: #9aa7bd;
}
.view-btn {
  padding: 0;
  height: auto;
  font-weight: 500;
}
.feed-empty {
  text-align: center;
  color: #9aa7bd;
  font-size: 13px;
  padding: 32px 0;
}

/* ===== 反馈复核卡片流 ===== */
.fb-feed {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 60px;
}
.fb-card {
  background: #ffffff;
  border: 1px solid #e8eef8;
  border-radius: 14px;
  padding: 14px 18px;
  display: flex;
  gap: 14px;
  align-items: flex-start;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.04);
  transition: all 0.15s ease;
}
.fb-card:hover {
  border-color: #bcd3fb;
  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.1);
}
.fb-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}
.fb-icon.ok {
  background: #e8f8ee;
  color: #16a34a;
}
.fb-icon.err {
  background: #fdecec;
  color: #dc2626;
}
.fb-main {
  flex: 1;
  min-width: 0;
}
.fb-head {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}
.fb-q {
  font-size: 14px;
  font-weight: 600;
  color: #1f2b3e;
  margin-top: 7px;
  line-height: 1.5;
}
.fb-comment {
  font-size: 12.5px;
  color: #5f6f85;
  margin-top: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.fb-side {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}
.fb-actions {
  display: flex;
  gap: 6px;
}
.reviewer-line {
  font-size: 12px;
  color: #9aa7bd;
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
