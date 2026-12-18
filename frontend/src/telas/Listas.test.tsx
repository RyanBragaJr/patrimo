import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { abrir, apiFalsa, COLABORADOR, GESTOR, NOTEBOOK, semViolacoes } from '../teste/apoio.tsx'

const UMA_PAGINA = { number: 0, totalPages: 1, totalElements: 1 }

describe('as listas passam no axe', () => {
  it('o Acervo, com o cadastro aberto', async () => {
    apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/categorias': { corpo: [NOTEBOOK.categoria] },
      'GET /api/ativos?page=0&size=20': { corpo: { content: [NOTEBOOK], page: UMA_PAGINA } },
    })
    abrir('/acervo')

    await userEvent.setup().click(await screen.findByRole('button', { name: 'Cadastrar item' }))

    expect(await screen.findByRole('link', { name: 'PAT-000005' })).toBeInTheDocument()
    await semViolacoes()
  })

  it('as Minhas reservas, com o cancelamento', async () => {
    const reserva = {
      id: 3,
      ativo: { id: 5, codigo: 'PAT-000005', nome: 'Notebook Dell Latitude' },
      pessoa: { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' },
      inicio: '2026-12-18T17:00:00Z',
      fim: '2026-12-18T19:00:00Z',
      status: 'ATIVA',
      retiradaEm: null,
      atrasada: false,
    }
    apiFalsa({
      'GET /api/eu': { corpo: COLABORADOR },
      'GET /api/eu/reservas?size=50': { corpo: { content: [reserva], page: UMA_PAGINA } },
    })
    abrir('/minhas-reservas')

    expect(await screen.findByRole('button', { name: 'Cancelar a reserva do PAT-000005' })).toBeInTheDocument()
    await semViolacoes()
  })
})
