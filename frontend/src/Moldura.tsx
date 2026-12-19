import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, type FormEvent, type ReactNode } from 'react'
import { Link, Navigate, NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { api, type Eu } from './api.ts'
import { rotaDaBusca } from './formato.ts'
import css from './Moldura.module.css'
import { useEu, useEuLogado } from './sessao.ts'

/** As rotas de quem entrou: sem sessão, vai para o login e volta depois para onde estava (o link do QR, por exemplo). */
export function Protegida() {
  const eu = useEu()
  const local = useLocation()
  if (eu.isPending) return <p className="aviso" role="status">Carregando o Patrimo…</p>
  if (eu.isError) return <p className="aviso" role="alert">{eu.error.message}</p>
  if (!eu.data) return <Navigate replace to={`/entrar?volta=${encodeURIComponent(local.pathname + local.search)}`} />
  return (
    <Moldura eu={eu.data}>
      <Outlet context={eu.data} />
    </Moldura>
  )
}

// O menu esconde do colaborador o que é do gestor; quem garante é a API (seguranca/Permissoes.java)
export function SoGestor({ children }: { children: ReactNode }) {
  return useEuLogado().papel === 'GESTOR' ? children : <Navigate replace to="/" />
}

export function Inicio() {
  return <Navigate replace to={useEuLogado().papel === 'GESTOR' ? '/hoje' : '/minhas-reservas'} />
}

function Moldura({ eu, children }: { eu: Eu; children: ReactNode }) {
  const cliente = useQueryClient()
  const navegar = useNavigate()
  const gestor = eu.papel === 'GESTOR'
  const { pathname } = useLocation()
  const conteudo = useRef<HTMLElement>(null)
  const primeira = useRef(true)
  // Ao trocar de tela, o foco vai para o título dela (ou para o conteúdo, se ele ainda está carregando): quem usa
  // leitor de tela ouve onde chegou, em vez de ficar no link que acabou de clicar. Um aviso do que acabou de acontecer
  // (data-chegada) vem antes do título.
  useEffect(() => {
    if (primeira.current) {
      primeira.current = false
      return
    }
    const achar = (seletor: string) => conteudo.current?.querySelector<HTMLElement>(seletor)
    const alvo = achar('[data-chegada]') ?? achar('h1') ?? conteudo.current
    alvo?.setAttribute('tabindex', '-1')
    alvo?.focus()
  }, [pathname])

  async function sair() {
    await api('/api/logout', { method: 'POST' }).catch(() => undefined)
    // Sem dado nenhum em cache, o Entrar busca /api/eu de novo, e o 401 dele traz o cookie de CSRF que o logout apagou
    cliente.removeQueries()
    navegar('/entrar', { replace: true })
  }

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const busca = String(new FormData(evento.currentTarget).get('busca') ?? '').trim()
    const item = rotaDaBusca(busca)
    if (item) evento.currentTarget.reset() // o leitor de código de barras lê a próxima etiqueta num campo vazio
    navegar(item ?? (busca ? `/acervo?busca=${encodeURIComponent(busca)}` : '/acervo'))
  }

  return (
    <>
      <a href="#conteudo" className={css.pular}>
        Pular para o conteúdo
      </a>
      <header className={css.barra}>
        <Link to="/" className={css.marca}>
          Patrimo
        </Link>
        <nav aria-label="Principal" className={css.nav}>
          {gestor && <NavLink to="/hoje">Hoje</NavLink>}
          <NavLink to="/acervo">Acervo</NavLink>
          {gestor ? (
            <>
              <NavLink to="/movimentos">Movimentos</NavLink>
              <NavLink to="/pessoas">Pessoas</NavLink>
              <NavLink to="/valores">Valores</NavLink>
            </>
          ) : (
            <NavLink to="/minhas-reservas">Meus itens</NavLink>
          )}
        </nav>
        <form role="search" aria-label="Busca rápida" className={css.busca} onSubmit={buscar}>
          <label htmlFor="busca-geral" className="oculto">
            Buscar item por nome, código, placa ou número de série
          </label>
          <input id="busca-geral" name="busca" type="search" placeholder="Buscar por nome, código ou série" />
        </form>
        <div className={css.eu}>
          <Link to="/minha-conta" className={css.conta}>
            {eu.nome}
            <span className="oculto">: minha conta</span>
          </Link>
          <button type="button" className={css.sair} onClick={sair}>
            Sair
          </button>
        </div>
      </header>
      <main ref={conteudo} id="conteudo" className={css.conteudo}>
        {children}
      </main>
    </>
  )
}
