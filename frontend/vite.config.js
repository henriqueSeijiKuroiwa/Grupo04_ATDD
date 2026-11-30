import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  // Em desenvolvimento (`npm run dev`), /api vai para o gateway local,
  // igual ao que o Nginx faz no container.
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
