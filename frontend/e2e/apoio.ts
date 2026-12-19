import { expect, type Page } from '@playwright/test'

export const CELULAR = { viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true }

/** Abre a rota sem sessão, entra pela tela de login e espera voltar para ela. A senha é a do README. */
export async function entrar(page: Page, quem: 'helena' | 'bruno' | 'carla' | 'diego', rota = '/') {
  await page.goto(rota)
  await page.getByLabel('E-mail').fill(`${quem}@empresa.example`)
  await page.getByLabel('Senha').fill('patrimo-demonstracao')
  await page.getByRole('button', { name: 'Entrar' }).click()
  await expect(page.getByRole('button', { name: 'Sair' })).toBeVisible()
}
