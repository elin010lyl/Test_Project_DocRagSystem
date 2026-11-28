import { reactive } from 'vue'
import { getCurrentUser, logoutApi } from '../api/auth'

/**
 * 极简会话状态（M1 不引入 pinia）：登录后保存用户信息，刷新时经 /api/auth/me 恢复。
 */
export const session = reactive({
  user: null,
  ready: false // 会话是否已恢复（守卫等待该标志，避免闪烁）
})

export async function restoreSession() {
  if (session.ready) return session.user
  try {
    const user = await getCurrentUser()
    session.user = user
  } catch (e) {
    session.user = null
  } finally {
    session.ready = true
  }
  return session.user
}

export function setSessionUser(user) {
  session.user = user
  session.ready = true
}

export async function clearSession() {
  try {
    await logoutApi()
  } catch (e) {
    /* 忽略登出失败 */
  }
  session.user = null
}
