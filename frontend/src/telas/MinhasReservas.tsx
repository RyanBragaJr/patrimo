import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { api, type Pagina, type Reserva } from '../api.ts'
import Aviso from '../componentes/Aviso.tsx'
import Desatualizada from '../componentes/Desatualizada.tsx'
import DoisToques from '../componentes/DoisToques.tsx'
import Sinal from '../componentes/Sinal.tsx'
import { diaEHora } from '../formato.ts'
import { useTitulo } from '../titulo.ts'
import { useRegistro } from '../useRegistro.ts'
import css from './MinhasReservas.module.css'

function situacaoDaReserva(reserva: Reserva): ReactNode {
  if (reserva.status === 'CANCELADA') return <Sinal tom="fim">Cancelada</Sinal>
  if (reserva.status === 'CONCLUIDA') return <Sinal tom="fim">Devolvida</Sinal>
  if (reserva.atrasada) return <Sinal tom="atraso">Atrasada</Sinal>
  return reserva.retiradaEm ? <Sinal tom="uso">Com você</Sinal> : <Sinal tom="marcado">Marcada</Sinal>
}

/** As reservas de quem entrou (GET /api/eu/reservas), com a opção de cancelar o que ainda não foi retirado. */
export default function MinhasReservas() {
  useTitulo('Minhas reservas')
  const reservas = useQuery({ queryKey: ['minhas-reservas'], queryFn: () => api<Pagina<Reserva>>('/api/eu/reservas?size=50') })
  const { registrar, pendente, aviso } = useRegistro()

  return (
    <div className={css.tela}>
      <h1 className="titulo-pagina">Minhas reservas</h1>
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
              <li key={reserva.id} className={css.reserva}>
                <div className={css.dados}>
                  <Link to={`/acervo/${reserva.ativo.id}`} className={css.item}>
                    <span className="codigo">{codigo}</span> {reserva.ativo.nome}
                  </Link>
                  <p className={css.periodo}>
                    {diaEHora(reserva.inicio)} até {diaEHora(reserva.fim)}
                  </p>
                </div>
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
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
