import type { UseQueryResult } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import type { Pagina } from '../api.ts'
import { useFiltros } from '../filtros.ts'
import Desatualizada from './Desatualizada.tsx'
import css from './Tabela.module.css'

/**
 * Uma lista da API em tabela, com os quatro estados dela: carregando, com erro, vazia e com páginas (guardadas na URL).
 * No celular a tabela rola de lado em vez de espremer as colunas.
 */
export default function Tabela<T>({
  consulta,
  legenda,
  colunas,
  vazia,
  linha,
}: {
  consulta: UseQueryResult<Pagina<T>>
  legenda: string
  colunas: string[]
  vazia: ReactNode
  linha: (item: T) => ReactNode
}) {
  const { pagina, filtrar } = useFiltros()
  if (consulta.isPending) return <p className="aviso" role="status">Carregando…</p>
  if (!consulta.data) return <p className="aviso" role="alert">{consulta.error?.message}</p>

  const desatualizada = <Desatualizada consulta={consulta} aviso="A lista pode estar desatualizada." />
  if (consulta.data.content.length === 0)
    return (
      <>
        {desatualizada}
        {pagina === 0 ? (
          <p className="aviso">{vazia}</p>
        ) : (
          // A última linha da última página saiu da lista (uma devolução, por exemplo): as outras páginas continuam lá
          <div className="aviso">
            <p>Esta página ficou vazia.</p>
            <button type="button" className="botao" onClick={() => filtrar({ pagina: '' })}>
              Ver a primeira página
            </button>
          </div>
        )}
      </>
    )

  const paginas = consulta.data.page.totalPages
  const primeira = pagina === 0
  const ultima = pagina + 1 >= paginas
  return (
    <>
      {desatualizada}
      <div className={css.rolagem}>
        <table className={css.tabela}>
          <caption className="oculto">{legenda}</caption>
          <thead>
            <tr>
              {colunas.map((coluna) => (
                <th key={coluna} scope="col">
                  {coluna}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>{consulta.data.content.map(linha)}</tbody>
        </table>
      </div>
      {paginas > 1 && (
        <nav aria-label={`Páginas: ${legenda}`} className={css.paginas}>
          <button type="button" className="botao" aria-disabled={primeira} onClick={() => !primeira && filtrar({ pagina: String(pagina - 1) })}>
            Anterior
          </button>
          <p>
            Página {pagina + 1} de {paginas}
          </p>
          <button type="button" className="botao" aria-disabled={ultima} onClick={() => !ultima && filtrar({ pagina: String(pagina + 1) })}>
            Próxima
          </button>
        </nav>
      )}
    </>
  )
}
