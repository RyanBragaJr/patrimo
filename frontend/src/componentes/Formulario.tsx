import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, type ReactNode } from 'react'
import { ErroDaApi } from '../api.ts'
import css from './Formulario.module.css'

/**
 * O formulário aberto em linha, igual em todas as telas: envia uma vez só, leva o foco ao campo que a API recusou,
 * mostra a recusa perto dos botões e, quando dá certo, atualiza o que está na tela antes de avisar quem o abriu.
 */
export default function Formulario<T>({
  titulo,
  acao,
  fazendo,
  enviar,
  aoConcluir,
  aoCancelar,
  children,
}: {
  titulo: string
  acao: string
  fazendo: string
  enviar: (dados: FormData) => Promise<T>
  aoConcluir: (resposta: T) => void
  aoCancelar?: () => void
  children: (erros: Record<string, string>) => ReactNode
}) {
  const cliente = useQueryClient()
  const formulario = useRef<HTMLFormElement>(null)
  const envio = useMutation({
    mutationFn: enviar,
    // Uma ação mexe em várias telas (o item, a agenda, o painel do dia): mais seguro atualizar tudo do que listar cada uma
    onSuccess: async (resposta) => {
      await cliente.invalidateQueries()
      aoConcluir(resposta)
    },
    // A recusa costuma dizer que o item mudou desde que a tela abriu: ela se atualiza atrás do formulário
    onError: () => void cliente.invalidateQueries(),
  })
  useEffect(() => {
    formulario.current?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus()
  }, [envio.error])

  return (
    <form
      ref={formulario}
      className={css.formulario}
      onSubmit={(evento) => {
        evento.preventDefault()
        if (!envio.isPending) envio.mutate(new FormData(evento.currentTarget))
      }}
    >
      <h2 className="titulo-secao">{titulo}</h2>
      <div className={css.grade}>{children(envio.error instanceof ErroDaApi ? envio.error.campos : {})}</div>
      {envio.isError && (
        <p role="alert" className="erro">
          {envio.error.message}
        </p>
      )}
      <div className={css.botoes}>
        <button type="submit" className="botao botao-principal" aria-disabled={envio.isPending}>
          {envio.isPending ? fazendo : acao}
        </button>
        {aoCancelar && (
          // O pedido que já saiu não tem volta: fechar agora faria a resposta dele mexer no próximo formulário aberto
          <button type="button" className="botao" aria-disabled={envio.isPending} onClick={() => !envio.isPending && aoCancelar()}>
            Cancelar
          </button>
        )}
      </div>
    </form>
  )
}
