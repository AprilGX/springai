import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      // knowledge-base 模块（8081），路径以 /api/v1 开头
      '/api/v1': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
      // demo1 模块（8080），其余 /api 请求走这里
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      }
    }
  }
})
