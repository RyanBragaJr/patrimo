import type { ReactNode } from 'react'

type Ligacao = { id: string; name: string; 'aria-invalid'?: true; 'aria-describedby'?: string }

/** Rótulo, campo e o erro da API ao lado dele: o campo recebe o id, o nome e as ligações de acessibilidade. */
export default function Campo({
  id,
  rotulo,
  erro,
  children,
}: {
  id: string
  rotulo: string
  erro?: string
  children: (ligacao: Ligacao) => ReactNode
}) {
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      {children({ id, name: id, 'aria-invalid': erro ? true : undefined, 'aria-describedby': erro ? `${id}-erro` : undefined })}
      {erro && (
        <p id={`${id}-erro`} className="erro">
          {erro}
        </p>
      )}
    </div>
  )
}
