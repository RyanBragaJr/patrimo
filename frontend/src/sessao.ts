import { useQuery } from '@tanstack/react-query'
import { useOutletContext } from 'react-router'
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

/**
 * Quem está logado, nas telas dentro da Protegida (Moldura.tsx). Vem dela, e não do cache: quando a sessão cai, o cache
 * esvazia um instante antes de a Protegida levar ao login, e a tela ainda aberta quebraria ao ler o papel de ninguém.
 */
export function useEuLogado(): Eu {
  return useOutletContext<Eu>()
}

/** Só uma rota do próprio Patrimo volta depois do login: o ?volta= não leva ninguém para outro site. */
export function rotaDeVolta(volta: string | null): string {
  return volta && volta.startsWith('/') && !volta.startsWith('//') && !volta.startsWith('/\\') ? volta : '/'
}
