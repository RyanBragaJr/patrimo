import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { abrir, apiFalsa, COLABORADOR, GESTOR, NOTEBOOK } from './teste/apoio.tsx'

const ACERVO = { corpo: { content: [NOTEBOOK], page: { number: 0, totalPages: 1, totalElements: 1 } } }

describe('Moldura', () => {
  it('o leitor de código de barras abre o item e encontra o campo vazio para a próxima etiqueta', async () => {
    apiFalsa({ 'GET /api/eu': { corpo: GESTOR }, 'GET /api/ativos?page=0&size=20': ACERVO, 'GET /api/ativos/codigo/PAT-000005': { corpo: NOTEBOOK } })
    const roteador = abrir('/acervo')
    const busca = await screen.findByRole('searchbox', { name: 'Buscar item por nome, código, placa ou número de série' })

    await userEvent.setup().type(busca, 'PAT-000005{Enter}') // o leitor digita o código e aperta Enter

    expect(await screen.findByRole('heading', { level: 1, name: /PAT-000005/ })).toBeInTheDocument()
    expect(roteador.state.location.pathname).toBe('/a/PAT-000005')
    expect(busca).toHaveValue('')
  })

  it('o colaborador não vê o menu do gestor, e a rota do gestor o leva para as reservas dele', async () => {
    const pedidos = apiFalsa({ 'GET /api/eu': { corpo: COLABORADOR } })
    const roteador = abrir('/pessoas')

    const menu = await screen.findByRole('navigation', { name: 'Principal' })
    expect(within(menu).getAllByRole('link').map((link) => link.textContent)).toEqual(['Acervo', 'Meus itens'])
    await waitFor(() => expect(roteador.state.location.pathname).toBe('/minhas-reservas'))
    expect(pedidos.some((p) => p.caminho.startsWith('/api/pessoas'))).toBe(false)
  })
  it('a sessão cai no clique do menu: vai para o login, sem quebrar a tela', async () => {
    const caiu = { status: 401, corpo: { detail: 'Entre no Patrimo para continuar.' } }
    const vazia = { corpo: { content: [], page: { number: 0, totalPages: 0, totalElements: 0 } } }
    apiFalsa({
      'GET /api/eu': { corpo: COLABORADOR },
      'GET /api/eu/emprestimos?page=0&size=100': vazia,
      'GET /api/eu/reservas?size=50': vazia,
      'GET /api/ativos?page=0&size=20': async () => (await new Promise((pronto) => setTimeout(pronto, 20)), caiu),
      'GET /api/categorias': async () => (await new Promise((pronto) => setTimeout(pronto, 40)), caiu),
    })
    abrir('/minhas-reservas')
    const menu = await screen.findByRole('navigation', { name: 'Principal' })
    await userEvent.setup().click(within(menu).getByRole('link', { name: 'Acervo' }))
    expect(await screen.findByRole('button', { name: 'Entrar' })).toBeInTheDocument()
  })
})
