import { post, get } from './http'

/**
 * 认证接口（API-01/02/03 + 当前用户），与原型 api.js 的 stub 签名对应。
 */
export function loginApi({ username, password }) {
  return post('/auth/login', { username, password })
}

export function registerApi({ username, password, name }) {
  return post('/auth/register', { username, password, name })
}

export function logoutApi() {
  return post('/auth/logout')
}

export function getCurrentUser() {
  return get('/auth/me')
}
