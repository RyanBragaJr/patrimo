import { describe, expect, it, vi } from 'vitest'
import { api, ErroDaApi } from './api.ts'
import { apiFalsa } from './teste/apoio.tsx'

describe('api', () => {
  it('devolve o token de CSRF no cabeçalho só em quem escreve', async () => {
    document.cookie = 'XSRF-TOKEN=abc%3D'
    const pedidos = apiFalsa({ 'POST /api/reservas': { status: 201, corpo: { id: 1 } }, 'GET /api/eu': { corpo: {} } })

    await api('/api/reservas', { method: 'POST', json: { ativoId: 5 } })
    await api('/api/eu')

    expect(pedidos[0].cabecalhos.get('X-XSRF-TOKEN')).toBe('abc=')
    expect(pedidos[0].cabecalhos.get('Content-Type')).toBe('application/json')
    expect(pedidos[0].corpo).toBe('{"ativoId":5}')
    expect(pedidos[1].cabecalhos.has('X-XSRF-TOKEN')).toBe(false)
  })

  it('traz a mensagem e o erro de cada campo do ProblemDetail', async () => {
    apiFalsa({
      'POST /api/ativos': {
        status: 400,
        corpo: { detail: 'Há campos inválidos na requisição.', campos: { nome: 'não deve estar em branco' } },
      },
    })

    const erro = await api('/api/ativos', { method: 'POST', json: {} }).catch((e: unknown) => e)

    expect(erro).toBeInstanceOf(ErroDaApi)
    expect(erro).toMatchObject({ status: 400, message: 'Há campos inválidos na requisição.', campos: { nome: 'não deve estar em branco' } })
  })

  it('sem rede, diz o que fazer', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    await expect(api('/api/hoje')).rejects.toMatchObject({ status: 0, message: 'Sem conexão com o Patrimo. Confira a rede e tente de novo.' })
  })
})
