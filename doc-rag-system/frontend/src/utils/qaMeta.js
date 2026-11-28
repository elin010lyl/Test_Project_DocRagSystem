/**
 * 问答记录/反馈展示元数据（对齐原型 app.js TYPE_META/FEEDBACK_META/REVIEW_META 与设计书数据字典枚举）。
 */
export const ANSWER_TYPE_META = {
  normal: { label: '正常回答', tag: 'success' },
  no_evidence: { label: '无依据提示', tag: 'warning' },
  model_unavailable: { label: '服务不可用', tag: 'danger' }
}

export const FEEDBACK_META = {
  useful: { label: '有用', tag: 'success' },
  useless: { label: '没用', tag: 'danger' }
}

export const REVIEW_STATUS_META = {
  pending: { label: '待复核', tag: 'warning' },
  confirmed: { label: '已确认', tag: 'success' },
  ignored: { label: '已忽略', tag: 'info' }
}

export const ANSWER_TYPE_OPTIONS = [
  { value: 'normal', label: '正常回答' },
  { value: 'no_evidence', label: '无依据提示' },
  { value: 'model_unavailable', label: '服务不可用' }
]

export function answerTypeMeta(type) {
  return ANSWER_TYPE_META[type] || { label: type || '—', tag: 'info' }
}

export function feedbackMeta(type) {
  return FEEDBACK_META[type] || null
}

export function reviewStatusMeta(status) {
  return REVIEW_STATUS_META[status] || { label: status || '—', tag: 'info' }
}

export function qaNo(id) {
  return 'QR-' + id
}

export function fbNo(id) {
  return 'FB-' + id
}
