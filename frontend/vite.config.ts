import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: {
      // Browser calls /api/... on :5173, Vite forwards it to Spring Boot.
      // One origin for the browser, so no CORS and the refresh cookie is sent.
      '/api': 'http://localhost:8080',
    },
  },
})