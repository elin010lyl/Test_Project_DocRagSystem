<template>
  <div class="login-wrap">
    <!-- 左侧品牌区 -->
    <section class="login-hero">
      <div class="brand-head">
        <span class="brand-mark">
          <el-icon :size="22"><Notebook /></el-icon>
        </span>
        <h1 class="brand-title">课程知识库问答系统</h1>
        <p class="brand-sub">让每一次回答，都有课程资料作为依据</p>
      </div>

      <!-- 演示学生问答示例卡 -->
      <div class="demo-card">
        <div class="demo-card-head">
          <span class="demo-avatar">学</span>
          <div class="demo-who">
            <div class="demo-name">演示学生</div>
            <div class="demo-id">student1</div>
          </div>
          <span class="demo-badge">✓ 已验证来源</span>
        </div>
        <div class="demo-question">什么是栈的后进先出特性？</div>
        <div class="demo-answer">
          栈是一种只能在一端进行插入或删除操作的线性表，特性是后进先出（LIFO）——最后入栈的元素最先被弹出……
        </div>
        <div class="demo-source">
          <el-icon :size="12"><Document /></el-icon>
          第3章 栈与队列 · 3.1 栈的定义与特性
        </div>
      </div>
    </section>

    <!-- 右侧表单区 -->
    <section class="login-panel">
      <el-card class="login-card" shadow="always">
        <div class="card-mark">
          <el-icon :size="24"><Notebook /></el-icon>
        </div>
        <h2 class="card-title">欢迎回来</h2>
        <p class="card-sub">登录以继续使用课程知识库问答系统</p>

        <div class="seg-tabs">
          <button
            type="button"
            class="seg-tab"
            :class="{ active: tab === 'login' }"
            @click="tab = 'login'"
          >登 录</button>
          <button
            type="button"
            class="seg-tab"
            :class="{ active: tab === 'register' }"
            @click="tab = 'register'"
          >学生注册</button>
        </div>

        <!-- 登录表单 -->
        <el-form v-if="tab === 'login'" :model="loginForm" label-position="left" label-width="60px" @keyup.enter="onLogin">
          <el-form-item label="用户名">
            <el-input v-model="loginForm.username" size="large" placeholder="请输入用户名" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="loginForm.password"
              type="password"
              size="large"
              placeholder="请输入密码"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>
          <el-button type="primary" class="submit" :loading="loading" @click="onLogin">登 录</el-button>
        </el-form>

        <!-- 学生注册表单 -->
        <el-form v-else :model="regForm" label-position="left" label-width="60px" @keyup.enter="onRegister">
          <el-form-item label="用户名">
            <el-input v-model="regForm.username" size="large" placeholder="登录用户名" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="regForm.password" type="password" size="large" show-password placeholder="密码（至少 6 位）" />
          </el-form-item>
          <el-button type="primary" class="submit" :loading="loading" @click="onRegister">注 册</el-button>
          <p class="reg-hint">注册角色固定为学生；教师与管理员账号由系统预置。</p>
        </el-form>

        <div class="demo-row">
          <span class="demo-label">演示账号</span>
          <span class="demo-tip">点击自动填入，密码均为 123456</span>
        </div>
        <div class="demo-chips">
          <button type="button" class="chip" @click="fill('student1')">
            <b>学生</b><i>student1</i>
          </button>
          <button type="button" class="chip" @click="fill('teacher1')">
            <b>教师</b><i>teacher1</i>
          </button>
          <button type="button" class="chip" @click="fill('admin1')">
            <b>管理员</b><i>admin1</i>
          </button>
        </div>
      </el-card>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Notebook, Document } from '@element-plus/icons-vue'
import { loginApi, registerApi } from '../api/auth'
import { setSessionUser } from '../stores/session'
import { homeOf } from '../router'

const router = useRouter()
const route = useRoute()
const tab = ref('login')
const loading = ref(false)

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', name: '', password: '' })

function fill(username) {
  tab.value = 'login'
  loginForm.username = username
  loginForm.password = '123456'
}

async function onLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const user = await loginApi(loginForm)
    setSessionUser(user)
    ElMessage.success(`欢迎，${user.name}`)
    const redirect = route.query.redirect
    router.push(redirect || homeOf(user.role))
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  if (!regForm.username || !regForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  if (regForm.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  loading.value = true
  try {
    await registerApi(regForm)
    ElMessage.success('注册成功，请登录')
    loginForm.username = regForm.username
    loginForm.password = ''
    tab.value = 'login'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: flex;
}

/* ===== 左侧品牌区（深蓝，上深下亮渐变，占 48% —— 用户校准：左窄右宽突出登录） ===== */
.login-hero {
  flex: 0 0 48%;
  box-sizing: border-box;
  background:
    radial-gradient(1200px 500px at -10% -10%, rgba(255, 255, 255, 0.10), transparent 55%),
    radial-gradient(900px 600px at 110% 115%, rgba(76, 129, 244, 0.55), transparent 60%),
    linear-gradient(180deg, #163580 0%, #2447b8 55%, #2c61dc 100%);
  color: #fff;
  padding: 11vh 60px 8vh;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}
.login-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.05) 1px, transparent 1px);
  background-size: 44px 44px;
  pointer-events: none;
}
.brand-head {
  position: relative;
  margin-bottom: clamp(40px, 8vh, 90px);
}
.brand-mark {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.35);
  backdrop-filter: blur(4px);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  margin-bottom: 18px;
}
.brand-title {
  font-size: 30px;
  font-weight: 800;
  letter-spacing: 1px;
  margin: 0 0 10px;
}
.brand-sub {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.78);
  margin: 0;
  letter-spacing: 0.5px;
}

/* 演示学生问答示例卡（收窄并水平居中，两侧留出渐变背景） */
.demo-card {
  position: relative;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 18px;
  box-shadow: 0 24px 60px rgba(10, 25, 70, 0.35);
  padding: 22px 26px;
  width: min(560px, 100%);
  margin: 0 auto;
  color: #1f2b3e;
}
.demo-card-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}
.demo-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2563eb, #60a5fa);
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.demo-name {
  font-weight: 700;
  font-size: 14.5px;
}
.demo-id {
  font-size: 12px;
  color: #8a97a0;
}
.demo-badge {
  margin-left: auto;
  font-size: 12px;
  color: #16a34a;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 999px;
  padding: 3px 10px;
  white-space: nowrap;
}
.demo-question {
  font-size: 13.5px;
  color: #1d4ed8;
  background: #eff6ff;
  border-radius: 10px;
  padding: 9px 14px;
  margin-bottom: 10px;
}
.demo-answer {
  font-size: 13px;
  line-height: 1.8;
  color: #33445e;
  background: #f8fafc;
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 12px;
}
.demo-source {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #64748b;
}

/* ===== 右侧表单区（蓝→白→紫 对角线渐变，取样自图5-1 四角） ===== */
.login-panel {
  flex: 1;
  box-sizing: border-box;
  background: linear-gradient(135deg, #dfeafc 0%, #f6f9fd 35%, #fdfeff 55%, #d7daf8 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  position: relative;
}
/* 卡片背后的柔光：把视觉重心聚到登录表单 */
.login-panel::before {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 560px;
  height: 560px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background: radial-gradient(closest-side, rgba(255, 255, 255, 0.95), rgba(255, 255, 255, 0));
  pointer-events: none;
}
.login-card {
  position: relative;
  width: min(88%, 540px);
  max-width: 100%;
  border-radius: 20px;
  padding: 8px 6px;
  box-shadow:
    0 28px 70px rgba(37, 99, 235, 0.22),
    0 6px 18px rgba(30, 64, 132, 0.12) !important;
}
.login-card :deep(.el-card__body) {
  padding: 28px 30px 24px;
}
.card-mark {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.35);
  margin-bottom: 16px;
}
.card-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 800;
  color: #16336b;
}
.card-sub {
  margin: 0 0 18px;
  font-size: 13px;
  color: #8a97a0;
}

/* 分段式 Tab（登录 / 学生注册） */
.seg-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  background: #eef2f8;
  border-radius: 12px;
  padding: 4px;
  margin-bottom: 18px;
}
.seg-tab {
  border: none;
  background: transparent;
  border-radius: 9px;
  padding: 9px 0;
  font-size: 14px;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s ease;
}
.seg-tab.active {
  background: #ffffff;
  color: #1d4ed8;
  font-weight: 700;
  box-shadow: 0 2px 8px rgba(30, 64, 132, 0.12);
}

.submit {
  width: 100%;
  height: 44px;
  font-size: 15px;
  letter-spacing: 6px;
  border-radius: 10px;
}
.reg-hint {
  margin: 10px 0 0;
  font-size: 12px;
  color: #8a97a0;
}

/* 演示账号 */
.demo-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin: 22px 0 10px;
  padding-top: 18px;
  border-top: 1px dashed #dbe6f5;
}
.demo-label {
  font-size: 13px;
  font-weight: 700;
  color: #33445e;
}
.demo-tip {
  font-size: 11.5px;
  color: #9aa7bd;
}
.demo-chips {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
.chip {
  border: 1px solid #dbe6f5;
  background: #f8faff;
  border-radius: 12px;
  padding: 10px 0 8px;
  cursor: pointer;
  text-align: center;
  transition: all 0.2s ease;
}
.chip b {
  display: block;
  font-size: 13.5px;
  color: #16336b;
}
.chip i {
  display: block;
  font-style: normal;
  font-size: 11px;
  color: #8a97a0;
  margin-top: 2px;
}
.chip:hover {
  border-color: #93b6fb;
  background: #eff6ff;
  transform: translateY(-1px);
  box-shadow: 0 6px 14px rgba(37, 99, 235, 0.12);
}

/* 窄屏回退为单栏 */
@media (max-width: 900px) {
  .login-wrap {
    flex-direction: column;
  }
  .login-hero {
    padding: 40px 28px;
  }
}
</style>
