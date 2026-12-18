import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { api, tudo, type Emprestimo, type Pagina, type Reserva } from '../api.ts'
import Aviso from '../componentes/Aviso.tsx'
import Desatualizada from '../componentes/Desatualizada.tsx'
import DoisToques from '../componentes/DoisToques.tsx'
import Sinal from '../componentes/Sinal.tsx'
import { dia, diaEHora } from '../formato.ts'
import { useTitulo } from '../titulo.ts'
import { useRegistro } from '../useRegistro.ts'
import css from './MinhasReservas.module.css'

function situacaoDaReserva(reserva: Reserva): ReactNode {
  if (reserva.status === 'CANCELADA') return <Sinal tom="fim">Cancelada</Sinal>
  if (reserva.status === 'CONCLUIDA') return <Sinal tom="fim">Devolvida</Sinal>
  if (reserva.atrasada) return <Sinal tom="atraso">Atrasada</Sinal>
  return reserva.retiradaEm ? <Sinal tom="uso">Com você</Sinal> : <Sinal tom="marcado">Marcada</Sinal>
}

/** "Meus itens", a tela de quem entrou: o que está emprestado para a pessoa e as reservas dela, que ela pode cancelar. */
export default function MinhasReservas() {
  useTitulo('Meus itens')
  return (
    <div className={css.tela}>
      <h1 className="titulo-pagina">Meus itens</h1>
      <Emprestados />
      <Reservas />
    </div>
  )
}

function Linha({ item, detalhe, children }: { item: Reserva['ativo']; detalhe: ReactNode; children: ReactNode }) {
  return (
    <li className={css.reserva}>
      <div className={css.dados}>
        <Link to={`/acervo/${item.id}`} className={css.item}>
          <span className="codigo">{item.codigo}</span> {item.nome}
        </Link>
        <p className={css.periodo}>{detalhe}</p>
      </div>
      {children}
    </li>
  )
}

function Emprestados() {
  // Todas as páginas: um notebook emprestado há anos vem no fim da lista, atrás dos que já voltaram
  const emprestimos = useQuery({ queryKey: ['meus-emprestimos'], queryFn: () => tudo<Emprestimo>('/api/eu/emprestimos') })
  const comVoce = emprestimos.data?.filter((emprestimo) => !emprestimo.devolvidoEm)

  return (
    <section className={css.parte} aria-labelledby="titulo-emprestados">
      <h2 id="titulo-emprestados" className="titulo-secao">
        Emprestados a você
      </h2>
      <Desatualizada consulta={emprestimos} aviso="A lista pode estar desatualizada." />
      {emprestimos.isPending ? (
        <p className="aviso" role="status">Carregando seus empréstimos…</p>
      ) : !comVoce ? (
        <p className="aviso" role="alert">{emprestimos.error?.message}</p>
      ) : comVoce.length === 0 ? (
        <p className="aviso">Nenhum item emprestado a você agora.</p>
      ) : (
        <ul>
          {comVoce.map(({ id, ativo, devolucaoPrevista, atrasado }) => (
            <Linha key={id} item={ativo} detalhe={devolucaoPrevista ? `Devolver até ${dia(devolucaoPrevista)}` : 'Sem data para devolver'}>
              <p>{atrasado ? <Sinal tom="atraso">Atrasado</Sinal> : <Sinal tom="uso">Com você</Sinal>}</p>
            </Linha>
          ))}
        </ul>
      )}
    </section>
  )
}

function Reservas() {
  const reservas = useQuery({ queryKey: ['minhas-reservas'], queryFn: () => api<Pagina<Reserva>>('/api/eu/reservas?size=50') })
  const { registrar, pendente, aviso } = useRegistro()

  return (
    <section className={css.parte} aria-labelledby="titulo-reservas">
      <h2 id="titulo-reservas" className="titulo-secao">
        Suas reservas
      </h2>
      <Aviso {...aviso} />
      <Desatualizada consulta={reservas} aviso="A lista pode estar desatualizada." />

      {reservas.isPending ? (
        <p className="aviso" role="status">Carregando suas reservas…</p>
      ) : !reservas.data ? (
        <p className="aviso" role="alert">{reservas.error?.message}</p>
      ) : reservas.data.content.length === 0 ? (
        <p className="aviso">
          Você ainda não tem reservas. Abra um item pelo QR da etiqueta ou pelo <Link to="/acervo">acervo</Link>.
        </p>
      ) : (
        <ul>
          {reservas.data.content.map((reserva) => {
            const { codigo } = reserva.ativo
            const cancelamento = `/api/reservas/${reserva.id}/cancelamento`
            return (
              <Linha key={reserva.id} item={reserva.ativo} detalhe={`${diaEHora(reserva.inicio)} até ${diaEHora(reserva.fim)}`}>
                <p>{situacaoDaReserva(reserva)}</p>
                {reserva.status === 'ATIVA' && !reserva.retiradaEm && (
                  <DoisToques
                    acao="Cancelar"
                    alvo={`a reserva do ${codigo}`}
                    confirmar="Confirmar cancelamento"
                    fazendo="Cancelando…"
                    pendente={pendente(cancelamento)}
                    aoConfirmar={() => registrar(cancelamento, `Reserva do ${codigo} cancelada.`)}
                  />
                )}
              </Linha>
            )
          })}
        </ul>
      )}
    </section>
  )
}
