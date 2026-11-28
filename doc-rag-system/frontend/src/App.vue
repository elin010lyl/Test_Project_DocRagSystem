<template>
  <router-view />
</template>

<script setup>
</script>

<style>
/* 全局基色：清新蓝白（浅蓝渐变底 + 明快主色） */
body {
  margin: 0;
  background: linear-gradient(180deg, #eef4fd 0%, #f6f9fe 60%, #f8fbff 100%) fixed;
  font-family: 'Helvetica Neue', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}
:root {
  --brand: #2563eb;
  --brand-deep: #1d4ed8;
  --brand-soft: #eaf1ff;
}
/* ===== Element Plus 全局视觉统一（仅外观，不改行为） ===== */
.el-card {
  border: none;
  border-radius: 14px;
  box-shadow: 0 6px 24px rgba(37, 99, 235, 0.08) !important;
}
.el-button {
  border-radius: 8px;
}
.el-button--primary {
  background: linear-gradient(135deg, var(--brand), #3b82f6);
  border: none;
}
.el-button--primary:not(.is-disabled):hover {
  background: linear-gradient(135deg, var(--brand-deep), var(--brand));
}
.el-input__wrapper,
.el-select__wrapper,
.el-textarea__inner {
  border-radius: 8px;
}
.el-table {
  border-radius: 10px;
  --el-table-header-bg-color: #f2f7ff;
  --el-table-border-color: #e8eef8;
}
.el-table th.el-table__cell {
  color: #33445e;
  font-weight: 600;
}
.el-tag {
  border-radius: 999px;
}
.el-dialog {
  border-radius: 14px;
}
.el-message {
  border-radius: 10px;
}
</style>
