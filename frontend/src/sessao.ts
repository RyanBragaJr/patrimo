import { useQuery } from '@tanstack/react-query'
import { api, ErroDaApi, type Eu } from './api.ts'

/** Quem está logado, ou null sem sessão. O GET também entrega o cookie XSRF-TOKEN, que o login precisa. */
export function useEu() {
  return useQuery({
    queryKey: ['eu'],
    queryFn: () =>
      api<Eu>('/api/eu').catch((erro: unknown) => {
        if (erro instanceof ErroDaApi && erro.status === 401) return null
        throw erro
      }),
    staleTime: Infinity,
  })
}

/** Dentro das rotas protegidas (Moldura.tsx, Protegida) o usuário já foi carregado. */
export function useEuLogado(): Eu {
  return useEu().data as Eu
}

/** Só uma rota do próprio Patrimo volta depois do login: o ?volta= não leva ninguém para outro site. */
export function rotaDeVolta(volta: string | null): string {
  return volta && volta.startsWith('/') && !volta.startsWith('//') && !volta.startsWith('/\\') ? volta : '/'
}
