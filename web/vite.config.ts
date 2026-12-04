import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// The dev server mirrors the nginx routing in nginx.conf so that `npm run dev`
// works against a stack started with `docker compose up`.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/test/**/*.test.{ts,tsx}'],
    css: false,
  },
});
