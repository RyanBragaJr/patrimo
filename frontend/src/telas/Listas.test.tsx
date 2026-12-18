import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import type { Emprestimo } from '../api.ts'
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

  it('Meus itens: o que está com a pessoa, o atraso e a reserva que ela pode cancelar', async () => {
    const ativo = { id: 5, codigo: 'PAT-000005', nome: 'Notebook Dell Latitude' }
    const pessoa = { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' }
    const emprestimo = (id: number, codigo: string, resto: Partial<Emprestimo>) => ({
      id,
      ativo: { ...ativo, id, codigo },
      pessoa,
      devolucaoPrevista: null,
      devolvidoEm: null,
      atrasado: false,
      ...resto,
    })
    const reserva = {
      id: 3,
      ativo,
      pessoa,
      inicio: '2026-12-18T17:00:00Z',
      fim: '2026-12-18T19:00:00Z',
      status: 'ATIVA',
      retiradaEm: null,
      atrasada: false,
    }
    apiFalsa({
      'GET /api/eu': { corpo: COLABORADOR },
      'GET /api/eu/reservas?size=50': { corpo: { content: [reserva], page: UMA_PAGINA } },
      'GET /api/eu/emprestimos?page=0&size=100': {
        corpo: {
          content: [
            emprestimo(11, 'PAT-000011', { devolucaoPrevista: '2020-03-10', atrasado: true }),
            emprestimo(12, 'PAT-000012', {}),
            emprestimo(13, 'PAT-000013', { devolvidoEm: '2026-12-01T12:00:00Z' }),
          ],
          page: UMA_PAGINA,
        },
      },
    })
    abrir('/minhas-reservas')

    expect(await screen.findByRole('button', { name: 'Cancelar a reserva do PAT-000005' })).toBeInTheDocument()
    const emprestados = await screen.findByRole('region', { name: 'Emprestados a você' })
    const linhas = (await within(emprestados).findAllByRole('listitem')).map((linha) => linha.textContent)
    expect(linhas).toHaveLength(2) // o que já voltou não está com ela
    expect(linhas[0]).toMatch(/PAT-000011.*Devolver até 10\/03\/2020.*Atrasado/)
    expect(linhas[1]).toMatch(/PAT-000012.*Sem data para devolver.*Com você/)
    await semViolacoes()
  })
})
