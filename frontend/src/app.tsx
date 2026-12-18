import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query'
import type { RouteObject } from 'react-router'
import { ErroDaApi } from './api.ts'
import { Inicio, Protegida, SoGestor } from './Moldura.tsx'
import Acervo from './telas/Acervo.tsx'
import Entrar from './telas/Entrar.tsx'
import Hoje from './telas/Hoje.tsx'
import Item from './telas/Item.tsx'
import MinhaConta from './telas/MinhaConta.tsx'
import MinhasReservas from './telas/MinhasReservas.tsx'
import Movimentos from './telas/Movimentos.tsx'
import Pessoas from './telas/Pessoas.tsx'
import Valores from './telas/Valores.tsx'

/** As rotas da interface: as mesmas de web/Paginas.java, que entrega o index.html em cada uma delas. */
export const rotas: RouteObject[] = [
  { path: '/entrar', element: <Entrar /> },
  {
    element: <Protegida />,
    children: [
      { path: '/', element: <Inicio /> },
      { path: '/hoje', element: <SoGestor><Hoje /></SoGestor> },
      { path: '/acervo', element: <Acervo /> },
      { path: '/acervo/:id', element: <Item /> },
      { path: '/a/:codigo', element: <Item /> },
      { path: '/movimentos', element: <SoGestor><Movimentos /></SoGestor> },
      { path: '/pessoas', element: <SoGestor><Pessoas /></SoGestor> },
      { path: '/valores', element: <SoGestor><Valores /></SoGestor> },
      { path: '/minhas-reservas', element: <MinhasReservas /> },
      { path: '/minha-conta', element: <MinhaConta /> },
    ],
  },
]

export function criarCliente(): QueryClient {
  // A sessão caiu (401) em qualquer pedido: esquece quem estava logado, e a Protegida leva ao login com a volta
  const sessaoCaiu = (erro: Error) => {
    if (erro instanceof ErroDaApi && erro.status === 401) cliente.setQueryData(['eu'], null)
  }
  const cliente: QueryClient = new QueryClient({
    queryCache: new QueryCache({ onError: sessaoCaiu }),
    mutationCache: new MutationCache({ onError: sessaoCaiu }),
    defaultOptions: {
      // Tenta de novo só quando pode passar: sem rede ou erro do servidor, nunca um 403 ou 404
      queries: { retry: (falhas, erro) => falhas < 2 && (!(erro instanceof ErroDaApi) || erro.status === 0 || erro.status >= 500) },
    },
  })
  return cliente
}
