import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react()],
  // Em desenvolvimento a API roda no Docker: o Vite repassa /api e tudo fica na mesma origem, sem CORS
  server: { proxy: { '/api': 'http://localhost:8093' } },
  build: {
    // A interface sai de dentro do Spring: uma imagem só, com as rotas de web/Paginas.java
    outDir: '../src/main/resources/static',
    emptyOutDir: true,
    // A CSP (seguranca/Seguranca.java) só aceita arquivos do próprio Patrimo: nenhuma fonte embutida em data:
    assetsInlineLimit: 0,
  },
  test: { environment: 'jsdom', setupFiles: ['./src/teste/setup.ts'] },
})
