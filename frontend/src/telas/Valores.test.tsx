import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { abrir, apiFalsa, GESTOR, semViolacoes } from '../teste/apoio.tsx'

// O jsdom não navega: o envio de verdade do formulário vira um espião
const enviar = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => undefined)
beforeEach(() => enviar.mockClear())

describe('Valores', () => {
  it('baixa o CSV da data escolhida', async () => {
    apiFalsa({ 'GET /api/eu': { corpo: GESTOR } })
    abrir('/valores')

    await userEvent.setup().click(await screen.findByRole('button', { name: 'Baixar a planilha (CSV)' }))

    await waitFor(() => expect(enviar).toHaveBeenCalledOnce())
    const formulario = enviar.mock.contexts[0] as HTMLFormElement
    expect(formulario).toHaveAttribute('action', '/api/relatorios/patrimonio.csv')
    expect([...new FormData(formulario).keys()]).toEqual(['em'])
    await semViolacoes()
  })

  it('com a sessão vencida, leva ao login em vez de abrir o erro em JSON', async () => {
    let vezes = 0
    apiFalsa({ 'GET /api/eu': () => (++vezes === 1 ? { corpo: GESTOR } : { status: 401, corpo: { detail: 'Entre para continuar.' } }) })
    const roteador = abrir('/valores')

    await userEvent.setup().click(await screen.findByRole('button', { name: 'Baixar a planilha (CSV)' }))

    await waitFor(() => expect(roteador.state.location.pathname + roteador.state.location.search).toBe('/entrar?volta=%2Fvalores'))
    expect(enviar).not.toHaveBeenCalled()
  })
})
