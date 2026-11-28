import { get, post } from './http'

/**
 * 问答记录与反馈接口（API-15~20），与设计书 6.2 接口清单一一对应。
 */
export function askQuestion(question) {
  // 提问链路含向量化+检索+生成（模型调用 30s 超时+1 次重试），超时上限放宽到 90s
  return post('/qa/ask', { question }, { timeout: 90000 })
}

export function fetchMyRecords(params) {
  return get('/records/my', params)
}

export function fetchAllRecords(params) {
  return get('/records/all', params)
}

export function submitFeedback(qaRecordId, type, comment) {
  return post('/feedbacks', { qaRecordId, type, comment })
}

export function fetchAllFeedbacks() {
  return get('/feedbacks/all')
}

export function reviewFeedback(id, result) {
  return post(`/feedbacks/${id}/review`, { result })
}
