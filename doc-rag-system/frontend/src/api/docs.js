import { get, post, postForm } from './http'

/**
 * 文档与审核接口（API-04~14），与设计书 6.2 接口清单一一对应。
 */
export function fetchMyDocuments() {
  return get('/documents/my')
}

export function uploadDocument(title, file) {
  const fd = new FormData()
  fd.append('title', title)
  fd.append('file', file)
  return postForm('/documents', fd)
}

export function submitForReview(id) {
  return post(`/documents/${id}/submit`)
}

export function resubmitDocument(id, title, file) {
  const fd = new FormData()
  fd.append('title', title)
  fd.append('file', file)
  return postForm(`/documents/${id}/resubmit`, fd)
}

export function fetchPendingReviews() {
  return get('/reviews/pending')
}

export function reviewDocument(id, approve, reason) {
  return post(`/reviews/${id}`, { approve, reason })
}

export function fetchAllDocuments() {
  return get('/documents/all')
}

export function offlineDocument(id) {
  return post(`/documents/${id}/offline`)
}

export function republishDocument(id) {
  return post(`/documents/${id}/republish`)
}

export function retryParse(id) {
  return post(`/documents/${id}/retry-parse`)
}

export function deleteDocument(id) {
  return post(`/documents/${id}/delete`)
}

/** 文档原文地址（md 内联预览；docx/pptx 由浏览器下载） */
export function documentFileUrl(id) {
  return `/api/documents/${id}/file`
}

/** 拉取 md 文档原文文本（审核预览用） */
export async function fetchDocumentText(id) {
  const res = await fetch(documentFileUrl(id), { credentials: 'include' })
  if (!res.ok) {
    const body = await res.json().catch(() => null)
    throw new Error((body && body.message) || '文档获取失败')
  }
  return res.text()
}
