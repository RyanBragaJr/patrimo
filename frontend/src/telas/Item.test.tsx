import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Ativo, Reserva } from '../api.ts'
import { abrir, apiFalsa, COLABORADOR, GESTOR, NOTEBOOK, semViolacoes } from '../teste/apoio.tsx'

// Só a data é falsa: os timers do React Query continuam de verdade
beforeEach(() => vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-12-18T14:20:00-03:00') }))

const BRUNO = { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' }
const pagina = <T,>(...content: T[]) => ({ corpo: { content, page: { number: 0, totalPages: 1, totalElements: content.length } } })

/** O que a página pede para o gestor, com o item como ele está agora. */
const paraOGestor = (ativo: () => Ativo) => ({
  'GET /api/eu': { corpo: GESTOR },
  'GET /api/ativos/5': () => ({ corpo: ativo() }),
  'GET /api/ativos/5/agenda': { corpo: [] },
  'GET /api/ativos/5/historico': { corpo: { custoTotalConsertos: 0, eventos: [] } },
  'GET /api/ativos/5/depreciacao': { corpo: { em: '2026-12-18', valorContabil: 3000, acumulada: 1500, mesesDepreciados: 20, vidaUtilMeses: 60 } },
  'GET /api/pessoas?page=0&size=100': pagina(BRUNO),
})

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

  it('a recusa do banco aparece logo acima dos botões', async () => {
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

  it('o gestor empresta: o item muda na tela, e o foco vai para o que aconteceu', async () => {
    let ativo: Ativo = { ...NOTEBOOK, reservavel: false }
    const pedidos = apiFalsa({
      ...paraOGestor(() => ativo),
      'GET /api/emprestimos?abertos=true&ativoId=5': pagina({ id: 2, ativo, pessoa: BRUNO, devolucaoPrevista: null, atrasado: false }),
      'POST /api/emprestimos': () => {
        ativo = { ...ativo, status: 'EM_USO' }
        return { status: 201, corpo: { id: 2, pessoa: BRUNO } }
      },
    })
    abrir('/acervo/5')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Emprestar' }))
    await screen.findByRole('option', { name: 'Bruno Lima (Vendas)' })
    await usuario.selectOptions(screen.getByLabelText('Pessoa'), 'Bruno Lima (Vendas)')
    await semViolacoes()
    await usuario.click(screen.getByRole('button', { name: 'Confirmar empréstimo' }))

    expect(await screen.findByText('Emprestado para Bruno Lima.')).toHaveFocus()
    expect(await screen.findByText('Sem data marcada')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Registrar devolução' })).toBeInTheDocument()
    expect(JSON.parse(pedidos.find((p) => p.metodo === 'POST')?.corpo ?? '')).toEqual({
      ativoId: 5,
      pessoaId: 7,
      devolucaoPrevista: null,
      observacao: null,
    })
  })

  it('a devolução entra na reserva que está com o item, não na marcada para depois', async () => {
    const reserva = (id: number, retiradaEm: string | null): Partial<Reserva> => ({
      id,
      pessoa: BRUNO,
      fim: '2026-12-18T19:00:00Z',
      retiradaEm,
      atrasada: retiradaEm !== null,
    })
    const pedidos = apiFalsa({
      ...paraOGestor(() => ({ ...NOTEBOOK, status: 'EM_USO' })),
      'GET /api/emprestimos?abertos=true&ativoId=5': pagina(),
      // A retirada está na segunda página: um item muito reservado acumula as que ninguém foi buscar
      'GET /api/reservas?ativas=true&ativoId=5&page=0&size=100': {
        corpo: { content: [reserva(3, null)], page: { number: 0, totalPages: 2, totalElements: 101 } },
      },
      'GET /api/reservas?ativas=true&ativoId=5&page=1&size=100': {
        corpo: { content: [reserva(4, '2026-12-18T17:00:00Z')], page: { number: 1, totalPages: 2, totalElements: 101 } },
      },
      'POST /api/reservas/4/devolucao': { corpo: {} },
    })
    abrir('/acervo/5')
    const usuario = userEvent.setup()

    expect(await screen.findByText('18/12, 16:00 (atrasado)')).toBeInTheDocument()
    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução' }))
    await usuario.type(screen.getByLabelText('Como ele voltou (opcional)'), 'Sem o carregador')
    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução' }))

    expect(await screen.findByText('Devolução registrada: o item está disponível.')).toHaveFocus()
    const [envio] = pedidos.filter((p) => p.metodo === 'POST')
    expect([envio.caminho, JSON.parse(envio.corpo ?? '')]).toEqual(['/api/reservas/4/devolucao', { observacao: 'Sem o carregador' }])
  })

  it('se o item trocar de mãos com o formulário aberto, a devolução não entra no empréstimo de outra pessoa', async () => {
    const ANA = { ...BRUNO, id: 8, nome: 'Ana Souza' }
    const emprestimo = (id: number, pessoa: typeof BRUNO) => pagina({ id, pessoa, devolucaoPrevista: null, atrasado: false })
    let agora = emprestimo(2, ANA)
    const pedidos = apiFalsa({
      ...paraOGestor(() => ({ ...NOTEBOOK, status: 'EM_USO' })),
      'GET /api/emprestimos?abertos=true&ativoId=5': () => agora,
      'POST /api/emprestimos/2/devolucao': { status: 409, corpo: { detail: 'O empréstimo 2 já foi encerrado.' } },
    })
    abrir('/acervo/5')
    const usuario = userEvent.setup()

    await screen.findByText('Ana Souza')
    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução' }))
    expect(screen.getByRole('heading', { name: 'Devolução do PAT-000005, com Ana Souza' })).toBeInTheDocument()
    agora = emprestimo(3, BRUNO)
    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('O empréstimo 2 já foi encerrado.')
    expect(await screen.findByText('Bruno Lima')).toBeInTheDocument() // o cartão já mostra com quem ele está agora
    await usuario.click(screen.getByRole('button', { name: 'Registrar devolução' }))
    expect(pedidos.filter((p) => p.metodo === 'POST').map((p) => p.caminho)).toEqual([
      '/api/emprestimos/2/devolucao',
      '/api/emprestimos/2/devolucao',
    ])
  })

  it('com o pedido a caminho, "Cancelar" não fecha o formulário: o que já saiu não tem volta', async () => {
    let responder = () => {}
    apiFalsa({
      ...paraOGestor(() => NOTEBOOK),
      'POST /api/manutencoes': () => new Promise((resolve) => (responder = () => resolve({ status: 201, corpo: { id: 1 } }))),
    })
    abrir('/acervo/5')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Registrar conserto' }))
    await usuario.type(screen.getByLabelText('Problema'), 'Não liga')
    await usuario.click(screen.getByRole('button', { name: 'Registrar conserto' }))
    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(screen.getByLabelText('Problema')).toBeInTheDocument()

    responder()
    expect(await screen.findByText('O item está no conserto.')).toHaveFocus()
  })

  it('excluir um cadastro errado pede dois toques e volta ao acervo, com o foco no aviso', async () => {
    const pedidos = apiFalsa({
      ...paraOGestor(() => NOTEBOOK),
      'GET /api/categorias': { corpo: [NOTEBOOK.categoria] },
      'GET /api/ativos?page=0&size=20': pagina(),
      'DELETE /api/ativos/5': { status: 204 },
    })
    const roteador = abrir('/acervo/5')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Editar' }))
    await usuario.click(screen.getByRole('button', { name: 'Excluir o PAT-000005' }))
    expect(pedidos.some((p) => p.metodo === 'DELETE')).toBe(false)
    await semViolacoes()
    const antes = pedidos.length
    await usuario.click(screen.getByRole('button', { name: 'Confirmar exclusão: o PAT-000005' }))

    expect(await screen.findByText('PAT-000005 excluído.')).toHaveFocus()
    expect(roteador.state.location.pathname).toBe('/acervo')
    await screen.findByText(/Nenhum item com esses filtros/)
    // Nenhum pedido pelo item que acabou de sumir
    expect(pedidos.slice(antes).filter((p) => p.metodo === 'GET' && p.caminho.startsWith('/api/ativos/5'))).toEqual([])
  })

  it('se o item já tem histórico, a recusa da API aparece e ele continua na tela', async () => {
    const recusa = 'O PAT-000005 tem empréstimos no histórico e não pode ser excluído. Para tirá-lo do patrimônio, dê baixa.'
    apiFalsa({
      ...paraOGestor(() => NOTEBOOK),
      'GET /api/categorias': { corpo: [NOTEBOOK.categoria] },
      'DELETE /api/ativos/5': { status: 409, corpo: { detail: recusa } },
    })
    const roteador = abrir('/acervo/5')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Editar' }))
    await usuario.click(screen.getByRole('button', { name: 'Excluir o PAT-000005' }))
    await usuario.click(screen.getByRole('button', { name: 'Confirmar exclusão: o PAT-000005' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(recusa)
    expect(roteador.state.location.pathname).toBe('/acervo/5')
  })

  it('depois de "Cancelar", o foco volta para o botão que abriu o formulário', async () => {
    apiFalsa(paraOGestor(() => NOTEBOOK))
    abrir('/acervo/5')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Dar baixa' }))
    await semViolacoes()
    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(screen.getByRole('button', { name: 'Dar baixa' })).toHaveFocus()
  })
})
