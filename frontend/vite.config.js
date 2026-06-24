import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

/**
 * Vite configuration.
 *
 * The proxy setting forwards all /api requests from the React dev server
 * (localhost:5173) to the Spring Boot backend (localhost:8080).
 *
 * This means the browser never makes cross-origin requests during development —
 * fetch('/api/game/create') works without CORS issues.
 * In production, configure your reverse proxy (nginx/Apache) the same way.
 */
export default defineConfig({
  plugins: [react()],
  server: {
    host: true,   // bind to 0.0.0.0 — accessible from other LAN devices
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      }
    }
  }
})
