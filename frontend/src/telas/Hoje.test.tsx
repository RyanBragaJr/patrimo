import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { abrir, apiFalsa, GESTOR, movimento, semViolacoes } from '../teste/apoio.tsx'

// Agora são 14:20 de 17/12/2026 em São Paulo. Só a data é falsa: os timers do React Query continuam de verdade
beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date('2026-12-17T14:20:00-03:00'))
})

const DIA = {
  dia: '2026-12-17',
  noConserto: 2,
  movimentos: [
    // Saiu às 08:10, num empréstimo
    movimento({ id: 'E9-S', origem: 'EMPRESTIMO', origemId: 9, codigo: 'PAT-000009', nome: 'Furadeira Bosch', previsto: '2026-12-17T11:10:00Z', feitoEm: '2026-12-17T11:10:00Z' }),
    // Devia voltar às 14:00 e não voltou: 20 min de atraso
    movimento({ id: 'R1-D', origemId: 1, tipo: 'DEVOLUCAO', previsto: '2026-12-17T17:00:00Z' }),
    // Sai às 14:30: já é "Agora"
    movimento({ id: 'R3-S', origemId: 3, codigo: 'PAT-000003', nome: 'Projetor Epson', previsto: '2026-12-17T17:30:00Z' }),
  ],
}

describe('Hoje', () => {
  it('mostra o dia por horário e deixa o atraso aceso até alguém clicar em Visto', async () => {
    apiFalsa({ 'GET /api/eu': { corpo: GESTOR }, 'GET /api/hoje': { corpo: DIA } })
    abrir('/hoje')

    const linhas = (await screen.findAllByRole('row')).slice(1)
    expect(linhas.map((linha) => within(linha).getAllByRole('cell')[1].textContent)).toEqual(['PAT-000009', 'PAT-000005', 'PAT-000003'])
    expect(linhas[0]).toHaveTextContent('Saiu às 08:10')
    expect(linhas[1]).toHaveTextContent('Atrasado há 20 min')
    expect(linhas[2]).toHaveTextContent('Agora')
    expect(screen.getByRole('button', { name: /Atrasados/ })).toHaveTextContent('1')

    await userEvent.setup().click(within(linhas[1]).getByRole('button', { name: 'Visto: atraso do PAT-000005' }))

    expect(within(linhas[1]).queryByRole('button', { name: /Visto/ })).not.toBeInTheDocument()
    expect(linhas[1]).toHaveTextContent('Atrasado há 20 min')
    expect(JSON.parse(localStorage.getItem('patrimo:vistos') ?? '[]')).toEqual(['R1-D'])
  })

  it('o cartão abre na linha atrasada e registra a devolução', async () => {
    const pedidos = apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/hoje': { corpo: DIA },
      'POST /api/reservas/1/devolucao': { corpo: {} },
    })
    abrir('/hoje')

    const lado = await screen.findByRole('complementary', { name: 'Item escolhido' })
    expect(within(lado).getByRole('heading', { name: /PAT-000005/ })).toBeInTheDocument()
    await userEvent.setup().click(within(lado).getByRole('button', { name: 'Registrar devolução' }))

    expect(await within(lado).findByText('Devolução registrada: PAT-000005.')).toBeInTheDocument()
    expect(pedidos.filter((p) => p.metodo === 'POST').map((p) => p.caminho)).toEqual(['/api/reservas/1/devolucao'])
    expect(pedidos.filter((p) => p.caminho === '/api/hoje')).toHaveLength(2) // e o painel buscou o dia de novo
    await semViolacoes()
  })
})
