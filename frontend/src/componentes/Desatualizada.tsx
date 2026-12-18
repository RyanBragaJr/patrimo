import type { UseQueryResult } from '@tanstack/react-query'
import css from './Desatualizada.module.css'

/** A atualização falhou, mas o que veio antes continua na tela: sem dizer isso, ele passaria por atual. */
export default function Desatualizada({ consulta, aviso }: { consulta: UseQueryResult<unknown>; aviso: string }) {
  if (!consulta.isError || consulta.data === undefined) return null
  return (
    <div className={css.desatualizada}>
      <p role="alert" className="erro">
        {aviso} {consulta.error.message}
      </p>
      <button type="button" className="botao" aria-disabled={consulta.isFetching} onClick={() => consulta.refetch()}>
        Atualizar
      </button>
    </div>
  )
}
