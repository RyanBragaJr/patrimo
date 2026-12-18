import { QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import axe from 'axe-core'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { expect, vi } from 'vitest'
import type { Ativo, Eu, Movimento } from '../api.ts'
import { criarCliente, rotas } from '../app.tsx'

type Resposta = { status?: number; corpo?: unknown }
export type Pedido = { metodo: string; caminho: string; cabecalhos: Headers; corpo: string | undefined }

/** Uma API de mentira: cada "MÉTODO /caminho" tem a sua resposta. Devolve a lista dos pedidos, para conferir. */
export function apiFalsa(respostas: Record<string, Resposta | ((pedido: Pedido) => Resposta | Promise<Resposta>)>): Pedido[] {
  const pedidos: Pedido[] = []
  vi.stubGlobal(
    'fetch',
    vi.fn(async (caminho: string, opcoes: RequestInit = {}) => {
      const pedido: Pedido = { metodo: opcoes.method ?? 'GET', caminho, cabecalhos: new Headers(opcoes.headers), corpo: opcoes.body?.toString() }
      pedidos.push(pedido)
      const resposta = respostas[`${pedido.metodo} ${caminho}`] ?? { status: 404, corpo: { detail: `Sem resposta de teste para ${pedido.metodo} ${caminho}` } }
      const { status = 200, corpo } = typeof resposta === 'function' ? await resposta(pedido) : resposta
      return new Response(status === 204 ? null : JSON.stringify(corpo ?? {}), { status, headers: { 'Content-Type': 'application/json' } })
    }),
  )
  return pedidos
}

/** Abre o app inteiro numa rota, com as mesmas rotas e o mesmo cliente do main.tsx. */
export function abrir(rota: string) {
  const cliente = criarCliente()
  cliente.setDefaultOptions({ queries: { retry: false } })
  const roteador = createMemoryRouter(rotas, { initialEntries: [rota] })
  render(
    <QueryClientProvider client={cliente}>
      <RouterProvider router={roteador} />
    </QueryClientProvider>,
  )
  return roteador
}

// O jsdom não calcula cores: o contraste é conferido no navegador de verdade, com o Lighthouse
export async function semViolacoes() {
  const resultado = await axe.run(document.body, { rules: { 'color-contrast': { enabled: false } } })
  expect(resultado.violations.map((violacao) => `${violacao.id}: ${violacao.help}`)).toEqual([])
}

export const GESTOR: Eu = { pessoaId: 1, nome: 'Ana Gestora', email: 'ana@empresa.com', papel: 'GESTOR', ativo: true }
export const COLABORADOR: Eu = { pessoaId: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', papel: 'COLABORADOR', ativo: true }

export const NOTEBOOK: Ativo = {
  id: 5,
  codigo: 'PAT-000005',
  nome: 'Notebook Dell Latitude',
  categoria: { id: 1, nome: 'Notebook', exigePlaca: false, vidaUtilMeses: 60, valorResidualPct: 10 },
  marca: 'Dell',
  modelo: 'Latitude 5440',
  numeroSerie: 'SN-123',
  placa: null,
  dataAquisicao: '2025-03-10',
  valorAquisicao: 4500,
  status: 'DISPONIVEL',
  reservavel: true,
  localizacao: 'Sala 2',
}

export function movimento(dados: Partial<Movimento> & { id: string; codigo?: string; nome?: string }): Movimento {
  const { codigo = 'PAT-000005', nome = 'Notebook Dell Latitude', ...resto } = dados
  return {
    origem: 'RESERVA',
    origemId: 1,
    tipo: 'SAIDA',
    previsto: null,
    prazo: null,
    feitoEm: null,
    item: { id: Number(codigo.slice(4)), codigo, nome, categoria: 'Notebook', placa: null },
    pessoa: { id: 7, nome: 'Bruno Lima', email: 'bruno@empresa.com', setor: 'Vendas' },
    ...resto,
  }
}
