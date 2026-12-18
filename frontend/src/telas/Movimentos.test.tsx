import { focusManager } from '@tanstack/react-query'
import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Emprestimo, Reserva } from '../api.ts'
import { abrir, apiFalsa, GESTOR, semViolacoes } from '../teste/apoio.tsx'

// Agora são 14:20 de 17/12/2026 em São Paulo. Só a data é falsa: os timers do React Query continuam de verdade
beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date('2026-12-17T14:20:00-03:00'))
})

afterEach(() => focusManager.setFocused(undefined))

const BRUNO = { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' }
const pagina = <T,>(...content: T[]) => ({ corpo: { content, page: { number: 0, totalPages: 1, totalElements: content.length } } })

function reserva(id: number, dados: Partial<Reserva>): Reserva {
  return {
    id,
    ativo: { id, codigo: `PAT-00000${id}`, nome: 'Projetor Epson' },
    pessoa: BRUNO,
    inicio: '2026-12-17T14:00:00-03:00',
    fim: '2026-12-17T16:00:00-03:00',
    status: 'ATIVA',
    retiradaEm: null,
    atrasada: false,
    ...dados,
  }
}

const botoesDaLinha = (linha: HTMLElement) => within(linha).queryAllByRole('button').map((botao) => botao.textContent)

describe('Movimentos', () => {
  it('a reserva só oferece o que a API aceita agora: a retirada dentro do horário, a devolução depois dela', async () => {
    apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/reservas?ativas=true&page=0&size=20': pagina(
        reserva(1, {}),
        reserva(2, { inicio: '2026-12-17T15:00:00-03:00' }),
        reserva(3, { retiradaEm: '2026-12-17T14:05:00-03:00' }),
        reserva(4, { inicio: '2026-12-17T10:00:00-03:00', fim: '2026-12-17T12:00:00-03:00' }),
      ),
    })
    abrir('/movimentos')

    const linhas = (await screen.findAllByRole('row')).slice(1)
    expect(linhas.map(botoesDaLinha)).toEqual([
      ['Registrar retirada do PAT-000001', 'Cancelar a reserva do PAT-000001 para Bruno Lima'],
      ['Cancelar a reserva do PAT-000002 para Bruno Lima'],
      ['Registrar devolução do PAT-000003'],
      ['Cancelar a reserva do PAT-000004 para Bruno Lima'],
    ])
    expect(linhas[3]).toHaveTextContent('Não foi retirada')
    await semViolacoes()
  })

  it('cancelar pede dois toques, e o foco vai para o aviso do que aconteceu', async () => {
    let cancelada = false
    const pedidos = apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/reservas?ativas=true&page=0&size=20': () => (cancelada ? pagina() : pagina(reserva(1, {}))),
      'POST /api/reservas/1/cancelamento': () => {
        cancelada = true
        return { corpo: {} }
      },
    })
    abrir('/movimentos')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: /^Cancelar/ }))
    expect(pedidos.some((p) => p.metodo === 'POST')).toBe(false)
    await usuario.click(screen.getByRole('button', { name: /^Confirmar cancelamento/ }))

    const aviso = await screen.findByText('Reserva do PAT-000001 cancelada.')
    expect(aviso).toHaveFocus()
    expect(screen.getByText('Nenhuma reserva por aqui.')).toBeInTheDocument()
  })

  it.each([
    ['com linhas', pagina(reserva(1, {}), reserva(3, { retiradaEm: '2026-12-17T14:05:00-03:00' }))],
    ['vazia', pagina()],
  ])('se a lista (%s) não atualizar, diz isso em vez de passar a antiga por atual', async (_, antes) => {
    let caiu = false
    apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/reservas?ativas=true&page=0&size=20': () =>
        caiu ? { status: 500, corpo: { detail: 'Sem banco agora.' } } : antes,
    })
    abrir('/movimentos')
    const usuario = userEvent.setup()
    await waitFor(() => expect(screen.queryByText('Carregando…')).not.toBeInTheDocument())
    await screen.findByRole('heading', { level: 1, name: 'Movimentos' })

    caiu = true
    act(() => focusManager.setFocused(false))
    act(() => focusManager.setFocused(true)) // quem volta para a aba vê a lista se atualizar
    expect(await screen.findByRole('alert')).toHaveTextContent('A lista pode estar desatualizada. Sem banco agora.')
    caiu = false
    await usuario.click(screen.getByRole('button', { name: 'Atualizar' }))
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
  })

  it('os empréstimos atrasados vêm da lista própria da API, e a devolução sai da linha', async () => {
    const emprestimo: Emprestimo = {
      id: 9,
      ativo: { id: 9, codigo: 'PAT-000009', nome: 'Furadeira Bosch' },
      pessoa: BRUNO,
      retiradoEm: '2026-12-10T09:00:00-03:00',
      devolucaoPrevista: '2026-12-15',
      devolvidoEm: null,
      atrasado: true,
    }
    const pedidos = apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/emprestimos?abertos=true&page=0&size=20': pagina(emprestimo),
      'GET /api/emprestimos/atrasados': { corpo: [emprestimo] },
      'POST /api/emprestimos/9/devolucao': { corpo: {} },
    })
    const roteador = abrir('/movimentos?aba=emprestimos')
    const usuario = userEvent.setup()

    await usuario.selectOptions(await screen.findByLabelText('Mostrar'), 'Atrasados')
    expect(await screen.findByRole('cell', { name: 'Atrasado' })).toBeInTheDocument()
    expect(roteador.state.location.search).toBe('?aba=emprestimos&mostrar=atrasados')
    await semViolacoes()

    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução do PAT-000009' }))
    expect(await screen.findByText('Devolução registrada: PAT-000009.')).toHaveFocus()
    expect(pedidos.filter((p) => p.metodo === 'POST').map((p) => p.caminho)).toEqual(['/api/emprestimos/9/devolucao'])
  })
})
