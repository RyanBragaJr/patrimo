import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import type { Eu, Pessoa } from '../api.ts'
import { abrir, apiFalsa, COLABORADOR, GESTOR, semViolacoes } from '../teste/apoio.tsx'

const BRUNO: Pessoa = { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' }
const CARLA: Pessoa = { id: 8, nome: 'Carla Reis', email: 'carla@empresa.com', setor: null }
const pagina = <T,>(...content: T[]) => ({ corpo: { content, page: { number: 0, totalPages: 1, totalElements: content.length } } })

describe('Pessoas', () => {
  it('cadastra, dá o acesso e mostra a senha temporária uma vez só', async () => {
    const usuarios: Eu[] = [COLABORADOR]
    const pedidos = apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/pessoas?page=0&size=20': pagina(BRUNO),
      'GET /api/pessoas?page=0&size=20&busca=carla%40empresa.com': pagina(CARLA),
      'GET /api/usuarios?page=0&size=100': () => pagina(...usuarios),
      'POST /api/pessoas': { status: 201, corpo: CARLA },
      'POST /api/usuarios': () => {
        const usuario: Eu = { pessoaId: 8, nome: CARLA.nome, email: CARLA.email, papel: 'COLABORADOR', ativo: true }
        usuarios.push(usuario)
        return { status: 201, corpo: { usuario, senhaTemporaria: 'senha-de-teste-1234' } }
      },
    })
    abrir('/pessoas')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Cadastrar pessoa' }))
    await usuario.type(screen.getByLabelText('Nome'), 'Carla Reis')
    await usuario.type(screen.getByLabelText('E-mail'), 'carla@empresa.com')
    await usuario.click(screen.getByRole('button', { name: 'Cadastrar' }))

    // A lista passa a mostrar só ela, com a ficha aberta no próximo passo
    await usuario.click(await screen.findByRole('button', { name: 'Dar acesso' }))
    expect(await screen.findByText('senha-de-teste-1234')).toBeInTheDocument()
    expect(screen.getByRole('cell', { name: 'Colaborador' })).toBeInTheDocument()
    await semViolacoes()
    expect(pedidos.filter((p) => p.metodo === 'POST').map((p) => JSON.parse(p.corpo ?? ''))).toEqual([
      { nome: 'Carla Reis', email: 'carla@empresa.com', setor: null },
      { pessoaId: 8, papel: 'COLABORADOR' },
    ])

    await usuario.click(screen.getByRole('button', { name: 'Fechar a ficha de Carla Reis' }))
    await usuario.click(screen.getByRole('button', { name: 'Editar a ficha de Carla Reis' }))
    expect(screen.queryByText('senha-de-teste-1234')).not.toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: 'Pode entrar' })).toBeChecked()
  })

  it('se a lista de acessos falhar logo depois, avisa, e a senha que só aparece uma vez continua na tela', async () => {
    let caiu = false
    apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/pessoas?page=0&size=20': pagina(BRUNO),
      'GET /api/usuarios?page=0&size=100': () => (caiu ? { status: 500, corpo: { detail: 'Sem banco agora.' } } : pagina()),
      'POST /api/usuarios': () => {
        caiu = true
        return { status: 201, corpo: { usuario: COLABORADOR, senhaTemporaria: 'senha-de-teste-1234' } }
      },
    })
    abrir('/pessoas')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Editar a ficha de Bruno Lima' }))
    await usuario.click(await screen.findByRole('button', { name: 'Dar acesso' }))

    expect(await screen.findByText('senha-de-teste-1234')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Os acessos podem estar desatualizados. Sem banco agora.')
  })

  it('desativa o acesso, e a recusa da API aparece na ficha', async () => {
    const pedidos = apiFalsa({
      'GET /api/eu': { corpo: GESTOR },
      'GET /api/pessoas?page=0&size=20': pagina(BRUNO),
      'GET /api/usuarios?page=0&size=100': pagina(COLABORADOR),
      'PUT /api/usuarios/7': { status: 409, corpo: { detail: 'Precisa sobrar um gestor ativo.' } },
    })
    abrir('/pessoas')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Editar a ficha de Bruno Lima' }))
    await usuario.click(await screen.findByRole('checkbox', { name: 'Pode entrar' }))
    await usuario.click(screen.getByRole('button', { name: 'Salvar acesso' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Precisa sobrar um gestor ativo.')
    expect(JSON.parse(pedidos.find((p) => p.metodo === 'PUT')?.corpo ?? '')).toEqual({ papel: 'COLABORADOR', ativo: false })
    await semViolacoes()
  })
})
