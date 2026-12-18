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
    expect(within(menu).getAllByRole('link').map((link) => link.textContent)).toEqual(['Acervo', 'Minhas reservas'])
    await waitFor(() => expect(roteador.state.location.pathname).toBe('/minhas-reservas'))
    expect(pedidos.some((p) => p.caminho.startsWith('/api/pessoas'))).toBe(false)
  })
})
