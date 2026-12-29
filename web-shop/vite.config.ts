import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The bundle is served from the root of shop.xinxi.space, so asset URLs are absolute.
export default defineConfig({
  plugins: [react()],
  base: '/',
  build: {
    outDir: 'dist',
    assetsDir: 'assets',
    sourcemap: false
  }
});
