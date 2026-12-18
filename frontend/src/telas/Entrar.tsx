import { useMutation, useQueryClient } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Navigate, useNavigate, useSearchParams } from 'react-router'
import { api } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import { rotaDeVolta, useEu } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './Entrar.module.css'

export default function Entrar() {
  useTitulo('Entrar')
  const eu = useEu()
  const [parametros] = useSearchParams()
  const volta = rotaDeVolta(parametros.get('volta'))
  const codigoDoQr = /^\/a\/(PAT-\d{6})$/i.exec(volta)?.[1]?.toUpperCase() // só o formato do código: um ?volta= montado não quebra a tela
  const cliente = useQueryClient()
  const navegar = useNavigate()
  const entrar = useMutation({
    // O login é um formulário (o filtro formLogin do Spring), não JSON; o token de CSRF veio no GET /api/eu
    mutationFn: (dados: { email: string; senha: string }) =>
      api<void>('/api/login', { method: 'POST', body: new URLSearchParams(dados) }),
    onSuccess: async () => {
      await cliente.invalidateQueries({ queryKey: ['eu'] })
      navegar(volta, { replace: true })
    },
  })

  if (eu.data) return <Navigate replace to={volta} />

  function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const dados = new FormData(evento.currentTarget)
    if (!entrar.isPending) entrar.mutate({ email: String(dados.get('email')), senha: String(dados.get('senha')) })
  }

  return (
    <main className={css.tela}>
      <div className={css.cartao}>
        <header className={css.topo}>
          <p className={css.marca}>Patrimo</p>
          <p className={css.sub}>Acervo patrimonial</p>
        </header>
        <div className={css.picote} aria-hidden="true" />
        <form className={css.formulario} onSubmit={enviar}>
          <h1 className={css.titulo}>
            {codigoDoQr ? (
              <>
                Entre para ver o <span className="codigo">{codigoDoQr}</span>
              </>
            ) : (
              'Entrar no Patrimo'
            )}
          </h1>
          <Campo id="email" rotulo="E-mail">
            {(ligacao) => <input {...ligacao} type="email" autoComplete="username" required autoFocus />}
          </Campo>
          <Campo id="senha" rotulo="Senha">
            {(ligacao) => <input {...ligacao} type="password" autoComplete="current-password" required />}
          </Campo>
          {entrar.isError && (
            <p role="alert" className="erro">
              {entrar.error.message}
            </p>
          )}
          <button type="submit" className="botao botao-principal" aria-disabled={entrar.isPending}>
            {entrar.isPending ? 'Entrando…' : 'Entrar'}
          </button>
        </form>
      </div>
    </main>
  )
}
