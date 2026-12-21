import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    proxy: {
      '/dispatcher': 'http://localhost:8080',
      '/bank': 'http://localhost:8080',
      '/dispatch-rule': 'http://localhost:8080',
      '/product': 'http://localhost:8080',
      '/dispatch-order': 'http://localhost:8080'
    }
  }
})
