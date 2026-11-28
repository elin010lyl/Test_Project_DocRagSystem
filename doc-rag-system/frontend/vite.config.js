import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发期代理 /api → 后端 8080，避免跨域；Session Cookie 同源直传
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: false//保持原样转发（Cookie 原封不动带过去）
      }
    }
  }
})
