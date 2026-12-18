import type { ReactNode } from 'react'
import css from './Passe.module.css'

export type Segmento = { rotulo: string; valor: ReactNode; alerta?: boolean }

/** O cartão de embarque do item: segmentos com rótulo, a linha picotada e a etiqueta, a única área clara. */
export default function Passe({
  codigo,
  nome,
  segmentos,
  etiquetaDe,
  titulo = 'h2',
  children,
}: {
  codigo: string
  nome: string
  segmentos: Segmento[]
  etiquetaDe?: number
  titulo?: 'h1' | 'h2'
  children?: ReactNode
}) {
  const Titulo = titulo
  return (
    <article className={css.passe}>
      <header className={css.topo}>
        <Titulo className={css.titulo}>
          <span className={css.codigo}>{codigo}</span> <span className={css.nome}>{nome}</span>
        </Titulo>
      </header>
      <dl className={css.segmentos}>
        {segmentos.map((segmento) => (
          <div key={segmento.rotulo} className={segmento.alerta ? css.alerta : undefined}>
            <dt className="rotulo">{segmento.rotulo}</dt>
            <dd>{segmento.valor}</dd>
          </div>
        ))}
      </dl>
      {/* O canhoto, depois do picote: a etiqueta (gestor) e as ações */}
      {(etiquetaDe !== undefined || children) && <div className={css.picote} aria-hidden="true" />}
      {etiquetaDe !== undefined && (
        <div className={css.etiqueta}>
          <img src={`/api/ativos/${etiquetaDe}/etiqueta.svg`} alt={`Etiqueta do ${codigo}, com código de barras e QR`} />
          <a href={`/api/ativos/${etiquetaDe}/etiqueta.svg`} target="_blank" rel="noreferrer">
            Imprimir a etiqueta <span className="oculto">do {codigo} (abre em outra aba)</span>
          </a>
        </div>
      )}
      {children && <div className={css.acoes}>{children}</div>}
    </article>
  )
}
