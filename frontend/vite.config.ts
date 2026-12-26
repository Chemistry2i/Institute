import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ isSsrBuild }) => ({
  plugins: [react()],
  ssr: {
    resolve: {
      conditions: ['module-sync', 'module', 'node', 'development|production'],
    },
    noExternal: ['react-router-dom', 'react-router'],
  },
  build: {
    target: 'es2020',
    sourcemap: false,
    chunkSizeWarningLimit: 1000,
    rollupOptions: {
      output: {
        manualChunks: isSsrBuild ? undefined : {
          charts: ['recharts'],
          documents: ['jspdf', 'xlsx'],
          motion: ['framer-motion'],
          icons: ['lucide-react'],
          dialogs: ['sweetalert2', 'react-hot-toast'],
          react: ['react', 'react-dom', 'react-router-dom'],
        },
      },
    },
  },
  server: {
    proxy: {
      '/api/v1': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
}))
