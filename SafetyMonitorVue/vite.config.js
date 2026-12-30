import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'node:path'

const target = process.env.VITE_API_TARGET || 'http://127.0.0.1:8080'

// 前端路由（如 /login、/equipmentType）与后端接口同名时，浏览器直接访问页面应回退到 index.html；
// 只有 XHR/fetch 接口请求才转发给真实后端，避免刷新页面被代理到 8080。
function bypassHtmlNavigation(req) {
  const accept = String(req.headers.accept || '')
  if (req.method === 'GET' && accept.includes('text/html')) {
    return '/index.html'
  }
  return undefined
}

const apiProxy = {
  target,
  changeOrigin: true,
  bypass: bypassHtmlNavigation
}

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src')
    }
  },
  server: {
    host: '127.0.0.1',
    port: 5180,
    proxy: {
      // 仅当 VITE_USE_MOCK=false 时请求才会走这里；默认走 src/mock 内置 Mock 服务
      '/login': apiProxy,
      '/dashboard': apiProxy,
      '/equipmentType': apiProxy,
      '/equipmentLocation': apiProxy,
      '/equipmentAssets': apiProxy
    }
  }
})