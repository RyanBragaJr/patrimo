import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useRef, useState } from 'react'
import { Link } from 'react-router'
import { api, type Pagina, type Reserva } from '../api.ts'
import { diaEHora } from '../formato.ts'
import { useTitulo } from '../titulo.ts'
import css from './MinhasReservas.module.css'

function situacaoDaReserva(reserva: Reserva): string {
  if (reserva.status === 'CANCELADA') return 'Cancelada'
  if (reserva.status === 'CONCLUIDA') return 'Devolvida'
  if (reserva.atrasada) return 'Atrasada'
  return reserva.retiradaEm ? 'Com você' : 'Marcada'
}

/** As reservas de quem entrou (GET /api/eu/reservas), com a opção de cancelar o que ainda não foi retirado. */
export default function MinhasReservas() {
  useTitulo('Minhas reservas')
  const cliente = useQueryClient()
  const reservas = useQuery({ queryKey: ['minhas-reservas'], queryFn: () => api<Pagina<Reserva>>('/api/eu/reservas?size=50') })
  const cancelar = useMutation({
    mutationFn: (reserva: Reserva) => api<Reserva>(`/api/reservas/${reserva.id}/cancelamento`, { method: 'POST' }),
    onSuccess: async () => {
      setConfirmando(undefined)
      await cliente.invalidateQueries({ queryKey: ['minhas-reservas'] })
      mensagem.current?.focus() // o botão sumiu com a reserva cancelada: o foco vai para o aviso
    },
  })
  // Cancelar é em dois toques: no celular, um toque errado não desfaz a reserva de ninguém
  const [confirmando, setConfirmando] = useState<number>()
  const [manteve, setManteve] = useState<number>()
  const mensagem = useRef<HTMLParagraphElement>(null)

  return (
    <div className={css.tela}>
      <h1 className="titulo-pagina">Minhas reservas</h1>
      <p ref={mensagem} tabIndex={-1} role="status" className={css.mensagem}>
        {cancelar.isSuccess ? `Reserva do ${cancelar.variables.ativo.codigo} cancelada.` : ''}
      </p>
      {cancelar.isError && (
        <p role="alert" className="erro">
          {cancelar.error.message}
        </p>
      )}

      {reservas.isPending ? (
        <p className="aviso" role="status">Carregando suas reservas…</p>
      ) : reservas.isError ? (
        <p className="aviso" role="alert">{reservas.error.message}</p>
      ) : reservas.data.content.length === 0 ? (
        <p className="aviso">
          Você ainda não tem reservas. Abra um item pelo QR da etiqueta ou pelo <Link to="/acervo">acervo</Link>.
        </p>
      ) : (
        <ul>
          {reservas.data.content.map((reserva) => (
            <li key={reserva.id} className={css.reserva}>
              <div className={css.dados}>
                <Link to={`/acervo/${reserva.ativo.id}`} className={css.item}>
                  <span className="codigo">{reserva.ativo.codigo}</span> {reserva.ativo.nome}
                </Link>
                <p className={css.periodo}>
                  {diaEHora(reserva.inicio)} até {diaEHora(reserva.fim)}
                </p>
              </div>
              <p className={reserva.atrasada ? css.atrasada : css.situacao}>{situacaoDaReserva(reserva)}</p>
              {reserva.status === 'ATIVA' &&
                !reserva.retiradaEm &&
                (confirmando === reserva.id ? (
                  <div className={css.confirmar}>
                    <button
                      type="button"
                      className="botao botao-principal"
                      autoFocus
                      aria-disabled={cancelar.isPending}
                      onClick={() => !cancelar.isPending && cancelar.mutate(reserva)}
                    >
                      {cancelar.isPending ? 'Cancelando…' : 'Confirmar cancelamento'}
                      <span className="oculto"> da reserva do {reserva.ativo.codigo}</span>
                    </button>
                    <button
                      type="button"
                      className="botao"
                      onClick={() => {
                        setConfirmando(undefined)
                        setManteve(reserva.id)
                      }}
                    >
                      Manter
                    </button>
                  </div>
                ) : (
                  <button type="button" className="botao" autoFocus={manteve === reserva.id} onClick={() => setConfirmando(reserva.id)}>
                    Cancelar <span className="oculto">a reserva do {reserva.ativo.codigo}</span>
                  </button>
                ))}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
