import { defineConfig } from '@playwright/test'

// Os testes usam a demonstração inteira (compose.demo.yaml): o Chromium, o Spring e o Postgres de verdade.
// Cada rodada devolve um dos atrasos: para ter todos de volta, recomece com docker compose -f compose.demo.yaml down
export default defineConfig({
  testDir: 'e2e',
  testMatch: '*.e2e.ts', // o Vitest procura *.test.ts: um não roda os testes do outro
  forbidOnly: !!process.env.CI,
  reporter: process.env.CI ? [['github'], ['list']] : 'list',
  use: {
    baseURL: 'http://localhost:8094',
    locale: 'pt-BR',
    timezoneId: 'America/Sao_Paulo',
    trace: 'retain-on-failure',
  },
  webServer: {
    command: 'docker compose -f ../compose.demo.yaml up --build',
    url: 'http://localhost:8094/entrar',
    reuseExistingServer: !process.env.CI,
    timeout: 600_000, // na primeira vez, baixa e monta a imagem
  },
})
