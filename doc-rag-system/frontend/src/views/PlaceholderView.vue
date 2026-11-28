<template>
  <el-empty :description="`${title} 页面将在 ${milestone} 里程碑实现`">
    <template #image>
      <div class="ph-icon">🚧</div>
    </template>
    <p class="ph-text">
      当前已交付：登录/注册/登出、会话恢复、按角色路由与访问控制（M1）。<br />
      可对照离线原型查看该页面的完整交互设计。
    </p>
  </el-empty>
</template>

<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()
const title = route.meta.title || '页面'
const milestone = route.meta.milestone || '后续'
</script>

<style scoped>
.ph-icon {
  font-size: 48px;
}
.ph-text {
  color: #8a8f99;
  font-size: 13px;
  line-height: 1.8;
}
</style>
