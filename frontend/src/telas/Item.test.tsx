import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { abrir, apiFalsa, COLABORADOR, NOTEBOOK, semViolacoes } from '../teste/apoio.tsx'

const PELO_QR = {
  'GET /api/eu': { corpo: COLABORADOR },
  'GET /api/ativos/codigo/PAT-000005': { corpo: NOTEBOOK },
  'GET /api/ativos/5/agenda': { corpo: [] },
}

describe('Item', () => {
  it('pelo QR, o colaborador vê o cartão e uma ação só: Reservar para mim', async () => {
    const pedidos = apiFalsa(PELO_QR)
    abrir('/a/PAT-000005')

    expect(await screen.findByRole('heading', { level: 1, name: /PAT-000005/ })).toBeInTheDocument()
    expect(screen.getAllByRole('button').map((botao) => botao.textContent)).toEqual(['Sair', 'Reservar para mim'])
    expect(screen.queryByRole('img', { name: /Etiqueta/ })).not.toBeInTheDocument()
    expect(pedidos.map((p) => p.caminho)).not.toContain('/api/ativos/5/historico')
    await semViolacoes()
  })

  it('se a agenda falhar, diz o erro em vez de "Nenhuma reserva marcada"', async () => {
    apiFalsa({ ...PELO_QR, 'GET /api/ativos/5/agenda': { status: 403, corpo: { detail: 'A agenda não abriu.' } } })
    abrir('/a/PAT-000005')

    expect(await screen.findByText('A agenda não abriu.')).toBeInTheDocument()
    expect(screen.queryByText('Nenhuma reserva marcada.')).not.toBeInTheDocument()
  })

  it('a recusa do banco aparece logo abaixo do período', async () => {
    apiFalsa({
      ...PELO_QR,
      'POST /api/reservas': { status: 409, corpo: { detail: 'O item já está reservado de 18/12 14:00 a 16:00.' } },
    })
    abrir('/a/PAT-000005')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Reservar para mim' }))
    await usuario.click(screen.getByRole('button', { name: 'Confirmar reserva' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('O item já está reservado de 18/12 14:00 a 16:00.')
    await semViolacoes()
  })
})
