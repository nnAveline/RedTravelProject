import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'
import fs from 'fs'

export default defineConfig({
  plugins: [
    vue(),
    // 开发时 /travel/models、images、videos 直接读 public，走本地不绕后端，加快模型加载
    {
      name: 'serve-public-under-travel',
      configureServer(server) {
        const publicDir = path.resolve(process.cwd(), 'public')
        server.middlewares.use((req, res, next) => {
          const url = req.url?.split('?')[0] || ''
          const m = /^\/travel\/(models|images|videos)\/(.+)$/.exec(url)
          if (!m) return next()
          const subPath = m[1] + '/' + decodeURIComponent(m[2])
          const filePath = path.join(publicDir, subPath)
          fs.stat(filePath, (err, stat) => {
            if (err || !stat.isFile()) return next()
            const ext = path.extname(filePath)
            const mimes = { '.js': 'application/javascript', '.json': 'application/json', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.gif': 'image/gif', '.fbx': 'application/octet-stream', '.glb': 'model/gltf-binary', '.gltf': 'model/gltf+json', '.mp4': 'video/mp4' }
            res.setHeader('Content-Type', mimes[ext] || 'application/octet-stream')
            res.setHeader('Cache-Control', 'public, max-age=2592000')
            fs.createReadStream(filePath).pipe(res)
          })
        })
      },
    },
    // 使 vite preview 在 base 为 /travel/ 时能正确提供 /travel/ 和 /travel/assets/*（直接响应，避免 404）
    {
      name: 'preview-serve-under-travel',
      configurePreviewServer(server) {
        const outDir = path.resolve(process.cwd(), 'dist')
        const mimes = { '.js': 'application/javascript', '.css': 'text/css', '.json': 'application/json', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.gif': 'image/gif', '.svg': 'image/svg+xml', '.ico': 'image/x-icon', '.woff': 'font/woff', '.woff2': 'font/woff2' }
        const handler = (req, res, next) => {
          const url = req.url?.split('?')[0] || ''
          if (url === '/travel' || url === '/travel/') {
            const indexFile = path.join(outDir, 'index.html')
            if (fs.existsSync(indexFile)) {
              res.setHeader('Content-Type', 'text/html')
              res.end(fs.readFileSync(indexFile, 'utf-8'))
              return
            }
          }
          if (url.startsWith('/travel/assets/')) {
            const filePath = path.join(outDir, url.replace(/^\/travel/, ''))
            if (fs.existsSync(filePath) && fs.statSync(filePath).isFile()) {
              const ext = path.extname(filePath)
              res.setHeader('Content-Type', mimes[ext] || 'application/octet-stream')
              res.end(fs.readFileSync(filePath))
              return
            }
          }
          next()
        }
        server.middlewares.use(handler)
      },
    },
  ],
  base: '/travel/',
  server: {
    port: 5173,
    proxy: {
      '/travel/api': {
        target: 'http://localhost:8080',  // 与 application.yml 中 server.port 一致
        changeOrigin: true,
      },
      // 开发模式下代理上传文件目录到后端，否则图片预览不了
      '/travel/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  preview: {
    port: 4173,
    open: '/travel/',
  },
})
