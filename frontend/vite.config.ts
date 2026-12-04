import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// `npm run dev` serves the UI on :5173 and proxies the API to Spring Boot on :8080.
// `npm run build` writes straight into the Spring Boot static folder so one server runs everything.
export default defineConfig({
  plugins: [react()],
  build: { outDir: '../backend/src/main/resources/static', emptyOutDir: true, chunkSizeWarningLimit: 900 },
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    proxy: { '/api': 'http://127.0.0.1:8080', '/oauth2': 'http://127.0.0.1:8080', '/login/oauth2': 'http://127.0.0.1:8080' },
  },
})
