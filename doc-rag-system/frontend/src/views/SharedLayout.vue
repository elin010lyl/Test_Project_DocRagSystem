<template>
  <el-container class="layout">
    <el-aside width="256px" class="aside">
      <div class="logo">
        <div class="logo-mark">知</div>
        <div class="logo-text">
          <div class="logo-name">课程知识库问答</div>
          <div class="logo-sub">Course KB · Q&amp;A</div>
        </div>
      </div>
      <div class="menu-label">功能导航</div>
      <el-menu
        :default-active="active"
        router
        class="menu"
        background-color="transparent"
        text-color="rgba(255,255,255,0.85)"
        active-text-color="#1d4ed8"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-tip">
        <div class="tip-title">{{ roleTip.title }}</div>
        <div class="tip-body">{{ roleTip.body }}</div>
      </div>
      <div class="user-box">
        <div class="user-avatar">{{ user ? user.name.charAt(0) : '' }}</div>
        <div class="user-info">
          <div class="user-name">{{ user ? user.name : '' }}</div>
          <div class="user-role">{{ roleLabel }}</div>
        </div>
      </div>
      <el-button class="logout-btn" :icon="SwitchButton" @click="onLogout">退出登录</el-button>
      <div class="aside-foot">软件开发综合项目实训 · v1.0</div>
    </el-aside>
    <el-main class="main">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  SwitchButton,
  ChatDotRound,
  Notebook,
  UploadFilled,
  ChatLineSquare,
  Stamp,
  FolderOpened,
  DataAnalysis
} from '@element-plus/icons-vue'
import { session, clearSession } from '../stores/session'

const route = useRoute()
const router = useRouter()

const role = computed(() => (session.user ? session.user.role : ''))

const menusByRole = {
  student: [
    { path: '/student/ask', title: '提问求助', icon: ChatDotRound },
    { path: '/student/records', title: '问答记录', icon: Notebook }
  ],
  teacher: [
    { path: '/teacher/docs', title: '我的文档', icon: UploadFilled },
    { path: '/teacher/records', title: '问答与反馈', icon: ChatLineSquare }
  ],
  admin: [
    { path: '/admin/review', title: '文档审核', icon: Stamp },
    { path: '/admin/docs', title: '全部文档', icon: FolderOpened },
    { path: '/admin/records', title: '记录与反馈', icon: DataAnalysis }
  ]
}

const menus = computed(() => menusByRole[role.value] || [])
const active = computed(() => route.path)
const roleLabel = computed(() => ({ student: '学生', teacher: '教师', admin: '管理员' }[role.value] || ''))
const user = computed(() => session.user)

// 侧边栏角色提示（静态说明文案，描述真实功能）
const roleTip = computed(() => ({
  student: { title: '提问小贴士', body: '问题越具体越容易命中资料依据，回答后记得查看来源引用。' },
  teacher: { title: '教师工作台', body: '上传课程资料并提交审核，审核通过后即可被学生问答引用。' },
  admin: { title: '管理员工作台', body: '审核资料、管理文档状态与反馈复核，关键操作全程留痕。' }
}[role.value] || { title: '', body: '' }))

async function onLogout() {
  await clearSession()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
}
/* ===== 深蓝色侧边栏（与 docs/截图 一致） ===== */
.aside {
  background:
    radial-gradient(700px 300px at -20% -5%, rgba(255, 255, 255, 0.10), transparent 60%),
    linear-gradient(180deg, #2b66ee 0%, #2349d6 55%, #1e3ab8 100%);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow-y: auto;
}
.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 18px 18px;
}
.logo-mark {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: #ffffff;
  color: #1d4ed8;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(10, 25, 70, 0.35);
  flex: none;
}
.logo-name {
  font-size: 15.5px;
  font-weight: 700;
  color: #ffffff;
  line-height: 1.3;
  letter-spacing: 0.3px;
}
.logo-sub {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.65);
  letter-spacing: 1.2px;
  margin-top: 2px;
}
.menu-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
  padding: 6px 22px 8px;
  letter-spacing: 2px;
  font-weight: 600;
}
.menu {
  border-right: none !important;
  border-bottom: none !important;
  flex: none;
  padding: 0 12px;
  background: transparent !important;
  --el-menu-bg-color: transparent;
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.12);
}
.menu :deep(.el-menu-item) {
  background: transparent !important;
  border-radius: 11px;
  margin: 5px 0;
  height: 46px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.82);
  transition: all 0.2s ease;
}
.menu :deep(.el-menu-item .menu-icon) {
  margin-right: 10px;
  font-size: 17px;
  color: rgba(255, 255, 255, 0.6);
  transition: color 0.2s ease;
}
.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
}
.menu :deep(.el-menu-item:hover .menu-icon) {
  color: #ffffff;
}
.menu :deep(.el-menu-item.is-active) {
  background: #ffffff !important;
  color: #1d4ed8;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(10, 25, 70, 0.28);
}
.menu :deep(.el-menu-item.is-active .menu-icon) {
  color: #1d4ed8;
}
.aside-tip {
  margin: 18px 14px 0;
  margin-top: auto;
  background: rgba(255, 255, 255, 0.10);
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 14px;
  padding: 14px 16px;
  position: relative;
  overflow: hidden;
  backdrop-filter: blur(2px);
}
.tip-title {
  font-size: 13px;
  font-weight: 700;
  color: #ffffff;
  margin-bottom: 6px;
  position: relative;
}
.tip-body {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.75);
  line-height: 1.75;
  position: relative;
}
.aside-foot {
  text-align: center;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.55);
  padding: 12px 0 16px;
}
.user-box {
  margin: 18px 14px 0;
  padding: 12px 14px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.12);
  display: flex;
  align-items: center;
  gap: 10px;
  backdrop-filter: blur(2px);
}
.user-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #1d4ed8;
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.user-info {
  min-width: 0;
}
.user-name {
  font-weight: 600;
  font-size: 14px;
  color: #ffffff;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.logout-btn {
  width: calc(100% - 28px);
  margin: 10px 14px 0;
  border-radius: 11px;
  border-color: rgba(255, 255, 255, 0.45);
  color: #ffffff;
  background: transparent;
  transition: all 0.2s ease;
}
.logout-btn:hover {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.7);
  color: #ffffff;
  transform: translateY(-1px);
}
.user-role {
  display: inline-block;
  font-size: 11.5px;
  color: #1d4ed8;
  background: #ffffff;
  border-radius: 999px;
  padding: 1px 9px;
  margin-top: 3px;
  font-weight: 600;
}
.main {
  background: linear-gradient(180deg, #eef3fa 0%, #f8fbff 120px);
  padding: 28px 36px 40px;
}
</style>
