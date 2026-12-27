import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [react()],
  // The backend allows only this address, so do not silently move to another port.
  server: { port: 5174, strictPort: true },
});
