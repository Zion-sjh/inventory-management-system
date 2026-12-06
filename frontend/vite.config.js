import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  build: {
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: 'vue', test: /node_modules\/(?:vue|@vue)\//, priority: 30 },
            { name: 'element-plus', test: /node_modules\/element-plus\//, priority: 20 },
            { name: 'chart-renderer', test: /node_modules\/zrender\//, priority: 20 },
          ],
        },
      },
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': process.env.INVENTORY_API_TARGET || 'http://127.0.0.1:8080' },
  },
})
