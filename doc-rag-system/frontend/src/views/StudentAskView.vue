
<!-- 拿文字、发请求、把回来的答案摆上屏幕。 -->
<template>
  <div class="ask-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">提问求助</h2>
        <p class="page-sub">基于课程资料提问，答案附带来源引用，可自行核实</p>
      </div>
      <el-button @click="$router.push('/student/records')">查看问答记录</el-button>
    </div>

    <el-card shadow="never" class="ask-card">
      <div class="field-label">你的问题 <span class="req">*</span></div>
      <el-input
        ref="askInputRef"
        v-model="question"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="例如：什么是栈的后进先出？"
        @keydown.enter.exact.prevent="ask"
      />
      <div class="ex-row">
        <span class="ex-label">试试这些问题：</span>
        <el-tag
          v-for="ex in EXAMPLES"
          :key="ex"
          class="ex-tag"
          effect="plain"
          @click="fillExample(ex)"
        >{{ ex }}</el-tag>
      </div>
      <div class="ask-actions">
        <el-button type="primary" :loading="asking" @click="ask">
          {{ asking ? '正在检索课程资料…' : '提问' }}
        </el-button>
        <span class="dim hint">回答基于管理员已发布的课程资料生成</span>
      </div>
    </el-card>

    <!-- 特性说明卡（描述真实功能，提问前展示） -->
    <div v-if="!result" class="feature-row">
      <div class="feature-card">
        <el-icon class="f-icon"><Link /></el-icon>
        <div>
          <div class="f-title">带来源引用</div>
          <div class="f-body">答案标注文档名与位置，可展开摘录核实</div>
        </div>
      </div>
      <div class="feature-card">
        <el-icon class="f-icon"><CircleCheck /></el-icon>
        <div>
          <div class="f-title">无依据不编造</div>
          <div class="f-body">资料中没有依据时明确提示，不生成编造内容</div>
        </div>
      </div>
      <div class="feature-card">
        <el-icon class="f-icon"><Clock /></el-icon>
        <div>
          <div class="f-title">记录可追溯</div>
          <div class="f-body">每次提问自动保存，可随时回看并提交反馈</div>
        </div>
      </div>
    </div>

    <div v-if="result" class="answer-stack">
      <div class="qa-question">问：{{ result.question }}</div>

      <!-- 正常回答：答案 + 来源引用 + 反馈 -->
      <template v-if="result.answerType === 'normal'">
        <el-card shadow="never">
          <template #header>
            <span class="answer-head">基于课程资料的回答</span>
          </template>
          <div class="answer-body">{{ result.answer }}</div>
          <el-alert
            v-if="!result.recordSaved"
            type="warning"
            :closable="false"
            show-icon
            title="回答已返回，但问答记录保存失败，本次回答不会出现在记录中"
            class="save-warn"
          />
        </el-card>

        <div v-if="result.sources && result.sources.length">
          <div class="src-title">来源引用</div>
          <el-card
            v-for="src in result.sources"
            :key="src.seq"
            shadow="never"
            class="source-card"
          >
            <div class="source-head">
              <span class="source-name">[{{ src.seq }}] {{ src.docTitle }}</span>
              <el-tag size="small" type="info">{{ src.location }}</el-tag>
              <el-button link type="primary" size="small" @click="src._open = !src._open">
                {{ src._open ? '收起摘录' : '展开摘录' }}
              </el-button>
            </div>
            <p v-show="src._open" class="source-snippet">{{ src.snippet }}</p>
          </el-card>
        </div>

        <el-card shadow="never">
          <template v-if="!feedbackDone">
            <div class="fb-title">这个回答对你有帮助吗？</div>
            <div class="fb-row">
              <el-button
                :type="fbType === 'useful' ? 'success' : 'default'"
                @click="fbType = 'useful'"
              >👍 有用</el-button>
              <el-button
                :type="fbType === 'useless' ? 'danger' : 'default'"
                @click="fbType = 'useless'"
              >👎 没用</el-button>
            </div>
            <el-input
              v-model="fbComment"
              type="textarea"
              :rows="2"
              maxlength="500"
              placeholder="选填：哪里有用或哪里不对"
            />
            <div class="fb-actions">
              <el-button
                type="primary"
                size="small"
                :disabled="!fbType"
                :loading="fbSubmitting"
                @click="submitFb"
              >提交反馈</el-button>
            </div>
          </template>
          <template v-else>
            <div class="fb-title">你的反馈</div>
            <el-tag :type="feedbackMeta(feedbackDone.type).tag">
              {{ feedbackMeta(feedbackDone.type).label }}
            </el-tag>
            <span v-if="feedbackDone.comment" class="dim fb-done-comment">
              {{ feedbackDone.comment }}
            </span>
          </template>
        </el-card>
      </template>

      <!-- 两类降级：HTTP 200 + answer_type 标记（BR-降级-01，无依据不编造） -->
      <el-alert
        v-else-if="result.answerType === 'no_evidence'"
        type="warning"
        :closable="false"
        show-icon
        title="知识库中没有找到相关依据"
        :description="result.message + '（本提示已保存到问答记录，可在问答记录中查看）'"
      />
      <el-alert
        v-else
        type="error"
        :closable="false"
        show-icon
        title="回答服务暂不可用"
        :description="result.message + '（本提示已保存到问答记录，可在问答记录中查看）'"
      />
    </div>
  </div>
</template>

<script setup>
import { nextTick, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Link, CircleCheck, Clock } from '@element-plus/icons-vue'
import { askQuestion, submitFeedback } from '../api/qa'
import { feedbackMeta } from '../utils/qaMeta'

const question = ref('')
const asking = ref(false)
const askInputRef = ref()
const result = ref(null)

// 示例问题（点击填入，《数据结构》课程常见知识点）
const EXAMPLES = ['什么是栈的后进先出？', '顺序表和链表的区别', '快速排序的时间复杂度', '二叉树有哪些遍历方式？']

function fillExample(q) {
  question.value = q
  nextTick(() => askInputRef.value?.focus())
}

const fbType = ref(null)
const fbComment = ref('')
const fbSubmitting = ref(false)
const feedbackDone = ref(null)

async function ask() {
  const q = question.value.trim()
  if (!q) {
    ElMessage.warning('问题不能为空，请输入问题内容')
    //把光标移回输入框
    nextTick(() => askInputRef.value?.focus())
    return
  }
  asking.value = true
  feedbackDone.value = null
  fbType.value = null
  fbComment.value = ''
  try {
    //核心：把问题交给 api 层发请求，在这里等后端回话
    const data = await askQuestion(q)
    // sources 逐项加 _open 折叠标记（展开摘录交互）
    //把答案+来源存进页面状态 → 界面立刻显示
    const sources = (data.sources || []).map((s) => reactive({ ...s, _open: false }))
    result.value = { ...data, sources, question: q }
    if (!data.recordSaved) {
      ElMessage.warning('回答已返回，但记录保存失败')
    }
  } finally {
    //不管成功失败，解除转圈状态
    asking.value = false
  }
}

async function submitFb() {
  if (!result.value?.recordId || !fbType.value) return
  fbSubmitting.value = true
  try {
    const data = await submitFeedback(result.value.recordId, fbType.value, fbComment.value.trim())
    ElMessage.success('反馈已提交，感谢你的反馈')
    feedbackDone.value = data
  } finally {
    fbSubmitting.value = false
  }
}
</script>

<style scoped>
/* 页头：与其他页面统一（此前缺失导致标题与卡片贴住） */
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 22px;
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
  color: #8a97a0;
}
/* 居中窄栏构图：宽屏下避免输入区横跨全屏显得空旷 */
.ask-page {
  max-width: 860px;
  margin: 0 auto;
}
.ask-card {
  margin-bottom: 30px;
  border-radius: 16px;
}
.ex-row {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.ex-label {
  font-size: 12.5px;
  color: #8a93a6;
}
.ex-tag {
  cursor: pointer;
  border-radius: 999px;
}
.ex-tag:hover {
  color: var(--brand);
  border-color: var(--brand);
}
.feature-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 30px;
}
.feature-card {
  background: #ffffff;
  border: 1px solid #e9f0fb;
  border-radius: 14px;
  box-shadow: 0 4px 16px rgba(37, 99, 235, 0.06);
  padding: 20px 20px;
  display: flex;
  gap: 12px;
  align-items: flex-start;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.feature-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 24px rgba(37, 99, 235, 0.12);
}
.f-icon {
  font-size: 22px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 10px;
  padding: 8px;
  flex: none;
}
.f-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 4px;
}
.f-body {
  font-size: 12.5px;
  color: #7c8aa0;
  line-height: 1.6;
}
.field-label {
  font-weight: 600;
  margin-bottom: 8px;
  font-size: 14px;
}
.req {
  color: #f56c6c;
}
.ask-actions {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.hint {
  font-size: 12.5px;
}
.answer-stack {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.qa-question {
  font-size: 15px;
  font-weight: 600;
  color: #2f4550;
}
.answer-head {
  font-weight: 600;
}
.answer-body {
  white-space: pre-wrap;
  line-height: 1.8;
}
.save-warn {
  margin-top: 10px;
}
.src-title {
  font-size: 13px;
  font-weight: 600;
  margin: 4px 0 10px;
}
.source-card {
  margin-bottom: 10px;
}
.source-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.source-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.source-name {
  font-weight: 600;
  font-size: 13.5px;
}
.source-snippet {
  margin: 8px 0 0;
  font-size: 13px;
  color: #5a6a75;
  line-height: 1.7;
  white-space: pre-wrap;
  background: #f7f9fa;
  padding: 10px 12px;
  border-radius: 6px;
}
.fb-title {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 10px;
}
.fb-row {
  margin-bottom: 10px;
}
.fb-actions {
  margin-top: 10px;
}
.fb-done-comment {
  margin-left: 10px;
  font-size: 13px;
}
.dim {
  color: #8a97a0;
}
</style>
