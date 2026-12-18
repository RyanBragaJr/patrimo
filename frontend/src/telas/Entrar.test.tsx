import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { rotaDeVolta } from '../sessao.ts'
import { abrir, apiFalsa, COLABORADOR, NOTEBOOK, semViolacoes } from '../teste/apoio.tsx'

const SEM_SESSAO = { status: 401, corpo: { detail: 'Entre no Patrimo para continuar.' } }

describe('Entrar', () => {
  it('com a senha errada mostra a mensagem da API, e passa no axe', async () => {
    apiFalsa({ 'GET /api/eu': SEM_SESSAO, 'POST /api/login': { status: 401, corpo: { detail: 'E-mail ou senha incorretos.' } } })
    abrir('/entrar')
    const usuario = userEvent.setup()

    await usuario.type(await screen.findByLabelText('E-mail'), 'bruno@empresa.com')
    await usuario.type(screen.getByLabelText('Senha'), 'errada')
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha incorretos.')
    await semViolacoes()
  })

  it('quem abre o QR sem sessão entra e volta direto para o item', async () => {
    let logado = false
    const pedidos = apiFalsa({
      'GET /api/eu': () => (logado ? { corpo: COLABORADOR } : SEM_SESSAO),
      'POST /api/login': () => {
        logado = true
        return { status: 204 }
      },
      'GET /api/ativos/codigo/PAT-000005': { corpo: NOTEBOOK },
      'GET /api/ativos/5/agenda': { corpo: [] },
    })
    const roteador = abrir('/a/PAT-000005')
    const usuario = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Entre para ver o PAT-000005' })).toBeInTheDocument()
    expect(roteador.state.location.search).toBe('?volta=%2Fa%2FPAT-000005')
    await usuario.type(screen.getByLabelText('E-mail'), 'bruno@empresa.com')
    await usuario.type(screen.getByLabelText('Senha'), 'certa')
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('heading', { level: 1, name: /PAT-000005/ })).toBeInTheDocument()
    expect(roteador.state.location.pathname).toBe('/a/PAT-000005')
    expect(pedidos.find((p) => p.caminho === '/api/login')?.corpo).toBe('email=bruno%40empresa.com&senha=certa')
  })

  it('depois de Sair, busca /api/eu de novo: o 401 traz o cookie de CSRF que o logout apagou', async () => {
    let logado = true
    const pedidos = apiFalsa({
      'GET /api/eu': () => (logado ? { corpo: COLABORADOR } : SEM_SESSAO),
      'POST /api/logout': () => {
        logado = false
        return { status: 204 }
      },
      'GET /api/eu/reservas?size=50': { corpo: { content: [], page: { number: 0, totalPages: 0, totalElements: 0 } } },
    })
    abrir('/minhas-reservas')

    await userEvent.setup().click(await screen.findByRole('button', { name: 'Sair' }))

    expect(await screen.findByRole('heading', { name: 'Entrar no Patrimo' })).toBeInTheDocument()
    const ordem = pedidos.map((p) => `${p.metodo} ${p.caminho}`)
    expect(ordem.lastIndexOf('GET /api/eu')).toBeGreaterThan(ordem.indexOf('POST /api/logout'))
  })

  it('a sessão que cai no meio do uso leva ao login, com a volta para a mesma tela', async () => {
    apiFalsa({ 'GET /api/eu': { corpo: COLABORADOR }, 'GET /api/eu/reservas?size=50': SEM_SESSAO })
    const roteador = abrir('/minhas-reservas')

    expect(await screen.findByRole('heading', { name: 'Entrar no Patrimo' })).toBeInTheDocument()
    expect(roteador.state.location.search).toBe('?volta=%2Fminhas-reservas')
  })

  it('um ?volta= montado à mão não quebra a tela de login', async () => {
    apiFalsa({ 'GET /api/eu': SEM_SESSAO })
    abrir('/entrar?volta=/a/%25')

    expect(await screen.findByRole('heading', { name: 'Entrar no Patrimo' })).toBeInTheDocument()
  })

  it('o ?volta= só leva a uma rota do próprio Patrimo', () => {
    expect(rotaDeVolta('/a/PAT-000005')).toBe('/a/PAT-000005')
    expect(rotaDeVolta('//mal.exemplo')).toBe('/')
    expect(rotaDeVolta('/\\mal.exemplo')).toBe('/')
    expect(rotaDeVolta('https://mal.exemplo')).toBe('/')
    expect(rotaDeVolta(null)).toBe('/')
  })
})
