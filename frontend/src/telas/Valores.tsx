import { useMutation } from '@tanstack/react-query'
import { useRef } from 'react'
import { api } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import { hojeNoCampo } from '../formato.ts'
import { useTitulo } from '../titulo.ts'
import css from './Valores.module.css'

/** O relatório do contador: o CSV com o valor de cada item do patrimônio numa data. */
export default function Valores() {
  useTitulo('Valores')
  const formulario = useRef<HTMLFormElement>(null)
  // O download é do navegador (o formulário é um GET comum). Antes, confere a sessão: vencida, ela leva ao login, e não
  // a uma página com o JSON do erro
  const baixar = useMutation({ mutationFn: () => api('/api/eu'), onSuccess: () => formulario.current?.submit() })

  return (
    <div className={css.tela}>
      <h1 className="titulo-pagina">Valores</h1>
      <p>
        O relatório de patrimônio para a contabilidade: cada item que a empresa tinha na data escolhida, com o custo, a depreciação
        acumulada e o valor contábil.
      </p>
      <form
        ref={formulario}
        action="/api/relatorios/patrimonio.csv"
        className={css.formulario}
        onSubmit={(evento) => {
          evento.preventDefault()
          if (!baixar.isPending) baixar.mutate()
        }}
      >
        <Campo id="em" rotulo="Valores em">
          {(ligacao) => <input {...ligacao} type="date" required min="1900-01-01" defaultValue={hojeNoCampo()} />}
        </Campo>
        <button type="submit" className="botao botao-principal" aria-disabled={baixar.isPending}>
          Baixar a planilha (CSV)
        </button>
      </form>
      {baixar.isError && (
        <p role="alert" className="erro">
          {baixar.error.message}
        </p>
      )}
      <p className={css.nota}>Abre direto no Excel em português. Para o fechamento do ano, escolha 31 de dezembro.</p>
    </div>
  )
}
