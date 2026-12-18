import type { RefObject } from 'react'
import css from './Aviso.module.css'

// O botão recusado pode estar no fim de uma lista longa, com o erro fora da vista: a tela rola até ele, e o foco fica no
// botão. (O jsdom dos testes não tem scrollIntoView.)
const mostrar = (erro: HTMLElement | null) => erro?.scrollIntoView?.({ block: 'center' })

/** O que aconteceu, ou por que a API recusou. Fica fora da lista: continua aqui quando a linha some. */
export default function Aviso({ alvo, feito, erro }: { alvo: RefObject<HTMLParagraphElement | null>; feito: string; erro: Error | null }) {
  return (
    <>
      <p ref={alvo} tabIndex={-1} role="status" className={css.aviso}>
        {feito}
      </p>
      {erro && (
        <p ref={mostrar} role="alert" className="erro">
          {erro.message}
        </p>
      )}
    </>
  )
}
