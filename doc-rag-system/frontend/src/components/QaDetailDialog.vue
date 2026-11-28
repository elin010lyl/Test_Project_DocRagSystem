<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="640px"
    @update:model-value="(v) => emit('update:modelValue', v)"
    @closed="resetForm"
  >
    <template v-if="record">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="编号">{{ qaNo(record.id) }}</el-descriptions-item>
        <el-descriptions-item label="提问时间">{{ record.createdAt || '—' }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag size="small" :type="answerTypeMeta(record.answerType).tag">
            {{ answerTypeMeta(record.answerType).label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="反馈">
          <el-tag v-if="record.feedback" size="small" :type="feedbackMeta(record.feedback.type).tag">
            {{ feedbackMeta(record.feedback.type).label }}
          </el-tag>
          <span v-else class="dim">未反馈</span>
        </el-descriptions-item>
        <template v-if="record.feedback">
          <el-descriptions-item label="反馈备注">{{ record.feedback.comment || '无' }}</el-descriptions-item>
          <el-descriptions-item label="反馈时间">{{ record.feedback.createdAt || '—' }}</el-descriptions-item>
        </template>
      </el-descriptions>

      <div class="qa-question">问：{{ record.question }}</div>

      <!-- 正常回答：答案 + 来源引用（M4 起有来源，快照展示） -->
      <template v-if="record.answerType === 'normal'">
        <div class="qa-answer">
          <div class="qa-answer-head">基于课程资料的回答</div>
          <div>{{ record.answer || '—' }}</div>
        </div>
        <div v-if="record.sources && record.sources.length" class="source-list">
          <div class="source-title">来源引用</div>
          <div v-for="(s, i) in record.sources" :key="i" class="source-card">
            <div class="source-head">
              <span class="source-doc">{{ s.docTitle }}</span>
              <span class="source-loc">{{ s.location }}</span>
            </div>
            <div class="source-snippet">{{ s.snippet }}</div>
          </div>
        </div>
      </template>

      <!-- 两类降级（FR-降级-01：无依据不编造） -->
      <el-alert
        v-else-if="record.answerType === 'no_evidence'"
        type="warning"
        :closable="false"
        title="知识库中没有找到相关依据"
        description="本次提问未生成回答：系统已明确提示无依据，不作编造。请尝试换一种问法，或等待教师补充相关资料。"
      />
      <el-alert
        v-else
        type="error"
        :closable="false"
        title="回答服务暂不可用"
        description="本次提问未生成回答：回答服务暂不可用，请稍后重试。文档管理、问答记录、反馈等功能不受影响。"
      />

      <!-- 学生补反馈（ADR-04：同一问答限一条，提交后入口锁定） -->
      <div v-if="canFeedback && !record.feedback" class="fb-block">
        <div class="fb-title">这个回答对你有帮助吗？</div>
        <el-radio-group v-model="fbType">
          <el-radio-button value="useful">有用</el-radio-button>
          <el-radio-button value="useless">没用</el-radio-button>
        </el-radio-group>
        <el-input
          v-model="fbComment"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="选填：哪里有用或哪里不对"
          class="fb-comment"
        />
        <el-button
          type="primary"
          size="small"
          :disabled="!fbType"
          :loading="submitting"
          @click="onSubmitFeedback"
        >
          提交反馈
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { submitFeedback } from '../api/qa'
import { answerTypeMeta, feedbackMeta, qaNo } from '../utils/qaMeta'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  record: { type: Object, default: null },
  // 学生本人记录可补反馈；教师/管理员只读（FR-反馈-02）
  canFeedback: { type: Boolean, default: false },
  title: { type: String, default: '问答详情' }
})

const emit = defineEmits(['update:modelValue', 'feedback-submitted'])

const fbType = ref(null)
const fbComment = ref('')
const submitting = ref(false)

function resetForm() {
  fbType.value = null
  fbComment.value = ''
}

async function onSubmitFeedback() {
  submitting.value = true
  try {
    await submitFeedback(props.record.id, fbType.value, fbComment.value.trim() || null)
    ElMessage.success('反馈已提交，感谢你的反馈')
    resetForm()
    emit('feedback-submitted')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.dim {
  color: #8a8f99;
  font-size: 12px;
}
.qa-question {
  margin: 14px 0 10px;
  padding: 10px 12px;
  background: #f7f5f0;
  border-radius: 6px;
  font-weight: 600;
}
.qa-answer {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 12px;
}
.qa-answer-head {
  font-size: 12px;
  color: #8a8f99;
  margin-bottom: 6px;
}
.source-title {
  font-size: 13px;
  font-weight: 600;
  margin: 4px 0 8px;
}
.source-card {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
}
.source-head {
  display: flex;
  gap: 10px;
  align-items: center;
}
.source-doc {
  font-weight: 600;
  font-size: 13px;
}
.source-loc {
  color: #8a8f99;
  font-size: 12px;
}
.source-snippet {
  color: #6b7078;
  font-size: 12px;
  margin-top: 6px;
  white-space: pre-wrap;
}
.fb-block {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed #e4e7ed;
}
.fb-title {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 8px;
}
.fb-comment {
  margin: 10px 0;
}
</style>
