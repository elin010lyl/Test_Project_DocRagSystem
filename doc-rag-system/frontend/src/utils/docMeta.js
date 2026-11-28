/**
 * 文档状态元数据与展示工具（对齐原型 app.js STATUS_META 与设计书 7.3 状态机）。
 */
export const STATUS_META = {
  draft: { label: '草稿', tag: 'info' },
  pending: { label: '待审核', tag: 'warning' },
  parsing: { label: '解析中', tag: 'primary' },
  published: { label: '已发布', tag: 'success' },
  rejected: { label: '已驳回', tag: 'danger' },
  parse_failed: { label: '解析失败', tag: 'danger' },
  offline: { label: '已下架', tag: 'info' }
}

export function statusMeta(doc) {
  if (doc.deleted) return { label: '已删除', tag: 'danger' }
  return STATUS_META[doc.status] || { label: doc.status, tag: 'info' }
}

export const STATUS_FILTER_OPTIONS = [
  { value: 'draft', label: '草稿' },
  { value: 'pending', label: '待审核' },
  { value: 'parsing', label: '解析中' },
  { value: 'published', label: '已发布' },
  { value: 'rejected', label: '已驳回' },
  { value: 'parse_failed', label: '解析失败' },
  { value: 'offline', label: '已下架' },
  { value: 'deleted', label: '已删除' }
]

export function fmtSize(bytes) {
  if (bytes == null) return '-'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(0) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}
