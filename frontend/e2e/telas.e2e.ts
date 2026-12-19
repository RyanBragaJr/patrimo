import { expect, test, type Page } from '@playwright/test'
import axe from 'axe-core'
import { CELULAR, entrar } from './apoio.ts'

/** Cada tela, com o contraste calculado pelo navegador (o jsdom dos outros testes não calcula cores). */
async function conferir(page: Page, rotas: string[]) {
  // Um recurso barrado pela CSP também aparece aqui. Só depois do login: antes dele, o 401 do /api/eu é esperado
  const erros: string[] = []
  page.on('console', (mensagem) => mensagem.type() === 'error' && erros.push(mensagem.text()))
  page.on('pageerror', (erro) => erros.push(erro.message))

  for (const rota of rotas)
    await test.step(rota, async () => {
      await page.goto(rota)
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
      await expect(page.getByText(/^Carregando/)).toHaveCount(0)
      expect.soft(await violacoes(page), rota).toEqual([])
      expect.soft(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth), `${rota}: rolagem lateral`).toBeLessThanOrEqual(0)
    })
  expect(erros).toEqual([])
}

async function violacoes(page: Page): Promise<string[]> {
  await page.evaluate(axe.source) // pelo protocolo do navegador, que a CSP da página não barra
  // O tamanho dos alvos de toque (WCAG 2.2 AA) vem desligado no axe
  const resultado = await page.evaluate<axe.AxeResults>(`axe.run({ rules: { 'target-size': { enabled: true } } })`)
  return resultado.violations.flatMap(({ id, nodes }) => nodes.map((no) => `${id}: ${no.target.join(' ')}`))
}

test('as telas do gestor, no computador', async ({ page }) => {
  await page.goto('/entrar')
  await expect(page.getByRole('button', { name: 'Entrar' })).toBeVisible()
  expect(await violacoes(page)).toEqual([])

  await entrar(page, 'helena')
  await conferir(page, [
    '/hoje',
    '/acervo',
    '/acervo/21', // reservável e livre
    '/acervo/12', // emprestado
    '/acervo/5', // no conserto
    '/acervo/13', // baixado
    '/movimentos',
    '/movimentos?aba=emprestimos',
    '/movimentos?aba=consertos',
    '/pessoas',
    '/valores',
    '/minha-conta',
  ])
})

test.describe('no celular', () => {
  test.use(CELULAR)

  test('as telas do colaborador', async ({ page }) => {
    await entrar(page, 'bruno')
    await conferir(page, ['/minhas-reservas', '/acervo', '/a/PAT-000021', '/a/PAT-000002', '/minha-conta'])
  })
})
