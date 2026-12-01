import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    // Em desenvolvimento, o Vite repassa toda chamada /api para o Tomcat.
    // Para o navegador, front e API estão na mesma origem (localhost:5173): sem CORS.
    proxy: { '/api': 'http://localhost:8080' },
  },
})
