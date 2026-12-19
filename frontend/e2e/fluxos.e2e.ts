import { expect, test, type Page } from '@playwright/test'
import { CELULAR, entrar } from './apoio.ts'

// Itens da demonstração que ninguém reservou: cada teste usa o seu
const TABLET = 'PAT-000010'
const MOTO = 'PAT-000022'

async function cancelarEmMeusItens(page: Page, codigo: string) {
  await page.getByRole('link', { name: 'Ver em Meus itens' }).click()
  const reserva = page.getByRole('region', { name: 'Suas reservas' }).getByRole('listitem').filter({ hasText: codigo }).filter({ hasText: 'Marcada' })
  await reserva.getByRole('button', { name: 'Cancelar' }).click()
  await reserva.getByRole('button', { name: 'Confirmar cancelamento' }).click()
  await expect(page.getByText(`Reserva do ${codigo} cancelada.`)).toBeVisible()
  await expect(reserva).toHaveCount(0)
}

test('o gestor vê um atraso no Hoje e registra a devolução', async ({ page }) => {
  await entrar(page, 'helena')
  const atraso = page.getByRole('row').filter({ hasText: 'Atrasado há' }).first()
  const codigo = await atraso.getByText(/^PAT-\d{6}$/).innerText()
  await atraso.getByRole('button').first().click()

  const cartao = page.getByRole('complementary', { name: 'Item escolhido' })
  await expect(cartao).toContainText(codigo)
  await cartao.getByRole('button', { name: 'Registrar devolução' }).click()

  await expect(cartao.getByText(`Devolução registrada: ${codigo}.`)).toBeVisible()
  await expect(page.getByRole('row').filter({ hasText: codigo })).toContainText('Voltou às')
})

test.describe('no celular', () => {
  test.use(CELULAR)

  test('o colaborador abre o QR, entra, reserva, vê em Meus itens e cancela', async ({ page }) => {
    await page.goto(`/a/${TABLET}`)
    await expect(page.getByRole('heading', { name: `Entre para ver o ${TABLET}` })).toBeVisible()
    await entrar(page, 'bruno', `/a/${TABLET}`)

    await page.getByRole('button', { name: 'Reservar para mim' }).click()
    await page.getByRole('button', { name: 'Confirmar reserva' }).click()
    await expect(page.getByText('Reservado para você')).toBeVisible()
    await cancelarEmMeusItens(page, TABLET)
  })
})

test('duas pessoas pedem o mesmo horário, e a segunda vê o conflito', async ({ page, browser }) => {
  const outra = await (await browser.newContext()).newPage()
  // As duas abrem o formulário antes de qualquer uma confirmar: para a segunda, o item ainda parecia livre
  await entrar(page, 'bruno', `/a/${MOTO}`)
  await page.getByRole('button', { name: 'Reservar para mim' }).click()
  await entrar(outra, 'carla', `/a/${MOTO}`)
  await outra.getByRole('button', { name: 'Reservar para mim' }).click()

  await page.getByRole('button', { name: 'Confirmar reserva' }).click()
  await expect(page.getByText('Reservado para você')).toBeVisible()
  await outra.getByRole('button', { name: 'Confirmar reserva' }).click()
  await expect(outra.getByRole('alert')).toContainText(`O ${MOTO} já está reservado`)

  await cancelarEmMeusItens(page, MOTO)
  await outra.context().close()
})

test('quem perde o acesso cai na tela de entrar no clique seguinte', async ({ page, browser }) => {
  const diego = await (await browser.newContext()).newPage()
  await entrar(diego, 'diego')
  await entrar(page, 'helena', '/pessoas')
  const mudarAcesso = async (pode: boolean) => {
    await page.getByRole('button', { name: 'Editar a ficha de Diego Martins' }).click()
    await page.getByLabel('Pode entrar').setChecked(pode)
    await page.getByRole('button', { name: 'Salvar acesso' }).click()
    await expect(page.getByText('Acesso de Diego Martins salvo.')).toBeVisible()
  }

  await mudarAcesso(false)
  await diego.getByRole('navigation', { name: 'Principal' }).getByRole('link', { name: 'Acervo' }).click()
  await expect(diego.getByRole('heading', { name: 'Entrar no Patrimo' })).toBeVisible()

  await mudarAcesso(true)
  await diego.context().close()
})

test('depois de 5 senhas erradas, a tela pede para esperar', async ({ page }) => {
  await page.goto('/entrar')
  await page.getByLabel('E-mail').fill(`ninguem-${Date.now()}@empresa.example`) // a conta é por e-mail, exista ele ou não
  await page.getByLabel('Senha').fill('senha errada de teste')
  for (const status of [401, 401, 401, 401, 401, 429]) {
    const resposta = page.waitForResponse('**/api/login')
    await page.getByRole('button', { name: 'Entrar', exact: true }).click()
    expect((await resposta).status()).toBe(status)
  }
  await expect(page.getByRole('alert')).toHaveText('Muitas tentativas. Espere 1 minuto e tente de novo.')
})

test('o gestor cadastra um item por engano e o exclui', async ({ page }) => {
  await entrar(page, 'helena', '/acervo')
  await page.getByRole('button', { name: 'Cadastrar item' }).click()
  const formulario = page.locator('form').filter({ has: page.getByRole('heading', { name: 'Cadastrar item' }) })
  await formulario.getByLabel('Nome').fill('Cadastrado por engano')
  await formulario.getByLabel('Categoria').selectOption('Monitor')
  await formulario.getByLabel('Data da compra').fill('2026-01-10')
  await formulario.getByLabel('Valor pago (R$)').fill('100')
  await formulario.getByRole('button', { name: 'Cadastrar' }).click()

  await expect(page.getByRole('heading', { name: 'Cadastrado por engano' })).toBeVisible()
  await page.getByRole('button', { name: 'Editar' }).click()
  await page.getByRole('button', { name: /^Excluir o PAT-/ }).click()
  await page.getByRole('button', { name: 'Confirmar exclusão' }).click()
  await expect(page.getByText(/^PAT-\d{6} excluído\.$/)).toBeFocused()
  await expect(page).toHaveURL('/acervo')
})
