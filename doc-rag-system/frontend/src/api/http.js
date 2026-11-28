import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'
import { session } from '../stores/session'

/**
 * axios 封装：统一响应 {code,message,data} 与错误码处理。
 * - OK        → 直接返回 data 字段
 * - A0001     → 清会话并跳转登录页（UI-01）
 * - A0002 等  → Toast 提示（不跳转）
 * 设计依据：《系统设计说明书》6.3 接口约定、6.4 错误码表。
 */
const http = axios.create({
  //所有请求自动加 /api 前缀，所以代码里只写 '/qa/ask'
  baseURL: '/api',
  timeout: 30000,
  withCredentials: true//请求时自动带上登录 Cookie
})

async function unwrap(promise) {
  try {
    const res = await promise
    const body = res.data
    if (body.code === 'OK') {
      return body.data
    }
    //没登录
    if (body.code === 'A0001') {
      session.user = null//清空本地登录状态
      router.push('/login')
      return Promise.reject(new Error(body.message))
    }
    ElMessage.error(body.message || '操作失败')
    return Promise.reject(new Error(body.message || body.code))
  } catch (err) {
    // HTTP 非 200（401/403/400/500）→ 响应体仍是统一 Result 结构
    const body = err.response && err.response.data
    if (body && body.code) {
      if (body.code === 'A0001') {
        session.user = null
        router.push('/login')
        return Promise.reject(new Error(body.message))
      }
      ElMessage.error(body.message || '操作失败')
      return Promise.reject(new Error(body.message))
    }
    ElMessage.error('网络异常，请稍后重试')
    return Promise.reject(err)
  }
}

export function post(url, data, config) {
  return unwrap(http.post(url, data, config))
}

/** multipart 表单上传（文档上传/重传，API-05/07） */
export function postForm(url, formData) {
  return unwrap(http.post(url, formData, { headers: { 'Content-Type': 'multipart/form-data' } }))
}

export function get(url, params) {
  return unwrap(http.get(url, { params }))
}
