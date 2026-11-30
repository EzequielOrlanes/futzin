import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      manifest: {
        name: 'futzin',
        short_name: 'futzin',
        lang: 'pt-BR',
        display: 'standalone',
        theme_color: '#0b1512',
        background_color: '#0b1512',
        icons: [
          { src: 'icon-192.png', sizes: '192x192', type: 'image/png' },
          { src: 'icon-512.png', sizes: '512x512', type: 'image/png' },
        ],
      },
      workbox: {
        // Recebimento das notificações, acrescentado ao service worker gerado.
        importScripts: ['push-sw.js'],
        navigateFallbackDenylist: [/^\/api\//],
      },
      // Service worker também em desenvolvimento, para testar as notificações.
      devOptions: { enabled: true },
    }),
  ],
  // O proxy mantém front e API no mesmo endereço, inclusive para os celulares na rede local.
  server: { port: 5173, strictPort: true, proxy: { '/api': { target: 'http://localhost:8080' } } },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test-setup.ts',
  },
})
