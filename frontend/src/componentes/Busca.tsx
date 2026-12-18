import { useEffect, useRef, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { useFiltros } from '../filtros.ts'
import { rotaDaBusca } from '../formato.ts'
import css from './Busca.module.css'

/** A busca de uma lista, guardada no ?busca=. Os outros filtros da tela entram como filhos. */
export default function Busca({ rotulo, campo, children }: { rotulo: string; campo: string; children?: ReactNode }) {
  const { ler, filtrar } = useFiltros()
  const navegar = useNavigate()
  const busca = ler('busca')
  const entrada = useRef<HTMLInputElement>(null)
  // A busca do topo também muda o ?busca=: o campo acompanha sem ser recriado, e quem está nele não perde o foco
  useEffect(() => {
    if (entrada.current) entrada.current.value = busca
  }, [busca])

  return (
    <form
      role="search"
      aria-label={rotulo}
      className={css.filtros}
      onSubmit={(evento) => {
        evento.preventDefault()
        const digitado = entrada.current?.value.trim() ?? ''
        const item = rotaDaBusca(digitado)
        if (item) navegar(item)
        else filtrar({ busca: digitado })
      }}
    >
      <div className="campo">
        <label htmlFor="busca">{campo}</label>
        <input ref={entrada} id="busca" name="busca" type="search" defaultValue={busca} />
      </div>
      {children}
      <button type="submit" className="botao">
        Buscar
      </button>
    </form>
  )
}
