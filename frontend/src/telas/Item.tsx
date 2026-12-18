import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { api, ErroDaApi, type Ativo, type Depreciacao, type Historico, type Reserva } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import Passe, { type Segmento } from '../componentes/Passe.tsx'
import { diaComAno, diaEHora, dinheiro, instante, NOME_DO_STATUS, paraCampo } from '../formato.ts'
import { useEuLogado } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './Item.module.css'

/** A página do item: /acervo/:id e o link do QR da etiqueta, /a/PAT-000123 (o código não é o id). */
export default function Item() {
  const { id, codigo } = useParams()
  const eu = useEuLogado()
  const gestor = eu.papel === 'GESTOR'
  const ativo = useQuery({
    queryKey: ['ativo', id ?? codigo],
    queryFn: () =>
      api<Ativo>(id ? `/api/ativos/${encodeURIComponent(id)}` : `/api/ativos/codigo/${encodeURIComponent(codigo ?? '')}`),
  })
  const ativoId = ativo.data?.id
  const carregado = ativoId !== undefined
  const agenda = useQuery({
    queryKey: ['agenda', ativoId],
    queryFn: () => api<Reserva[]>(`/api/ativos/${ativoId}/agenda`),
    enabled: carregado,
  })
  // O histórico e o valor são do gestor (seguranca/Permissoes.java): para o colaborador, nem se pede
  const historico = useQuery({
    queryKey: ['historico', ativoId],
    queryFn: () => api<Historico>(`/api/ativos/${ativoId}/historico`),
    enabled: carregado && gestor,
  })
  const valor = useQuery({
    queryKey: ['depreciacao', ativoId],
    queryFn: () => api<Depreciacao>(`/api/ativos/${ativoId}/depreciacao`),
    enabled: carregado && gestor,
  })
  useTitulo(ativo.data?.codigo ?? codigo?.toUpperCase())
  const [reservando, setReservando] = useState(false)
  const [desistiu, setDesistiu] = useState(false) // depois de "Cancelar", o foco volta para "Reservar para mim"

  if (ativo.isPending) return <p className="aviso" role="status">Carregando o item…</p>
  if (ativo.isError)
    return (
      <div className="aviso">
        <p role="alert">{ativo.error.message}</p>
        <Link to="/acervo">Ver o acervo</Link>
      </div>
    )

  const a = ativo.data
  const podeReservar = !gestor && a.reservavel && a.status !== 'BAIXADO'
  const marcaEModelo = [a.marca, a.modelo].filter(Boolean).join(' ')
  const segmentos: Segmento[] = [
    { rotulo: 'Situação', valor: NOME_DO_STATUS[a.status] },
    { rotulo: 'Categoria', valor: a.categoria.nome },
    ...(a.placa ? [{ rotulo: 'Placa', valor: <span className="codigo">{a.placa}</span> }] : []),
    { rotulo: 'Local', valor: a.localizacao ?? 'Não informado' },
    ...(marcaEModelo ? [{ rotulo: 'Marca e modelo', valor: marcaEModelo }] : []),
    ...(gestor && a.numeroSerie ? [{ rotulo: 'Número de série', valor: <span className="codigo">{a.numeroSerie}</span> }] : []),
  ]
  const proximas = agenda.data?.filter((reserva) => reserva.status === 'ATIVA') ?? []

  return (
    <div className={css.tela}>
      <div className={css.principal}>
        {/* No celular o cartão é curto: o canhoto com "Reservar para mim" já cai na metade de baixo da tela, ao alcance do polegar */}
        <Passe titulo="h1" codigo={a.codigo} nome={a.nome} etiquetaDe={gestor ? a.id : undefined} segmentos={segmentos}>
          {gestor ? null : !podeReservar ? (
            <p className="aviso">Este item não está aberto para reserva. Fale com o gestor do patrimônio.</p>
          ) : reservando ? (
            <FormularioDeReserva ativo={a} pessoaId={eu.pessoaId} aoCancelar={() => {
                setReservando(false)
                setDesistiu(true)
              }}
            />
          ) : (
            <button type="button" className="botao botao-principal" autoFocus={desistiu} onClick={() => setReservando(true)}>
              Reservar para mim
            </button>
          )}
        </Passe>
      </div>

      <div className={css.detalhes}>
        <section aria-labelledby="titulo-agenda">
          <h2 id="titulo-agenda" className="titulo-secao">
            Próximas reservas
          </h2>
          {agenda.isPending ? (
            <p className={css.apagado}>Carregando…</p>
          ) : agenda.isError ? (
            <p role="alert" className="erro">
              {agenda.error.message}
            </p>
          ) : proximas.length === 0 ? (
            <p className={css.apagado}>Nenhuma reserva marcada.</p>
          ) : (
            <ul className={css.lista}>
              {proximas.map((reserva) => (
                <li key={reserva.id}>
                  <span className={css.numeros}>
                    {diaEHora(reserva.inicio)} até {diaEHora(reserva.fim)}
                  </span>
                  <span>{reserva.pessoa.id === eu.pessoaId ? 'Você' : reserva.pessoa.nome}</span>
                </li>
              ))}
            </ul>
          )}
        </section>

        {gestor && valor.data && (
          <section aria-labelledby="titulo-valor">
            <h2 id="titulo-valor" className="titulo-secao">
              Valor de hoje
            </h2>
            <p className={css.valor}>{dinheiro(valor.data.valorContabil)}</p>
            <p className={css.apagado}>
              Pago {dinheiro(a.valorAquisicao)} em {diaComAno(a.dataAquisicao)}, com {valor.data.mesesDepreciados} de{' '}
              {valor.data.vidaUtilMeses} meses de vida útil.
            </p>
          </section>
        )}

        {gestor && (valor.isError || historico.isError) && (
          <p role="alert" className="erro">
            {(valor.error ?? historico.error)?.message}
          </p>
        )}

        {gestor && historico.data && (
          <section aria-labelledby="titulo-historico">
            <h2 id="titulo-historico" className="titulo-secao">
              Linha do tempo
            </h2>
            <ol className={css.linhaDoTempo}>
              {historico.data.eventos.map((evento) => (
                <li key={`${evento.quando}-${evento.tipo}`}>
                  <time dateTime={evento.quando}>{diaEHora(evento.quando)}</time>
                  <span>{evento.descricao}</span>
                </li>
              ))}
            </ol>
          </section>
        )}

        {(historico.isError || valor.isError) && (
          <p role="alert" className="erro">
            Não deu para carregar o histórico e o valor agora. Recarregue a página para tentar de novo.
          </p>
        )}
      </div>
    </div>
  )
}

// Fora do componente: a mesma função a cada render, então o foco só vai para a mensagem quando ela aparece
const focar = (elemento: HTMLElement | null) => elemento?.focus()

// A sugestão: da próxima hora cheia até duas horas depois
function sugestao(): { inicio: string; fim: string } {
  const inicio = new Date()
  inicio.setMinutes(60, 0, 0)
  return { inicio: paraCampo(inicio), fim: paraCampo(new Date(inicio.getTime() + 2 * 3_600_000)) }
}

function FormularioDeReserva({ ativo, pessoaId, aoCancelar }: { ativo: Ativo; pessoaId: number; aoCancelar: () => void }) {
  const cliente = useQueryClient()
  const [padrao] = useState(sugestao)
  const reservar = useMutation({
    mutationFn: (dados: FormData) =>
      api<Reserva>('/api/reservas', {
        method: 'POST',
        json: {
          ativoId: ativo.id,
          pessoaId,
          inicio: instante(String(dados.get('inicio'))),
          fim: instante(String(dados.get('fim'))),
          observacao: String(dados.get('observacao') ?? '').trim() || null,
        },
      }),
    onSuccess: () =>
      Promise.all([
        cliente.invalidateQueries({ queryKey: ['agenda', ativo.id] }),
        cliente.invalidateQueries({ queryKey: ['minhas-reservas'] }),
      ]),
  })
  const erro = reservar.error instanceof ErroDaApi ? reservar.error : undefined
  const formulario = useRef<HTMLFormElement>(null)
  useEffect(() => {
    formulario.current?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus() // com erro de campo, o foco vai até ele
  }, [reservar.error])

  if (reservar.isSuccess)
    return (
      <div className={css.feito} tabIndex={-1} ref={focar}>
        <p>
          Reservado para você: {diaEHora(reservar.data.inicio)} até {diaEHora(reservar.data.fim)}.
        </p>
        <Link to="/minhas-reservas" className="botao">
          Ver minhas reservas
        </Link>
      </div>
    )

  return (
    <form
      ref={formulario}
      className={css.formulario}
      onSubmit={(evento) => {
        evento.preventDefault()
        if (!reservar.isPending) reservar.mutate(new FormData(evento.currentTarget))
      }}
    >
      <h2 className="titulo-secao">Reservar o {ativo.codigo}</h2>
      <fieldset className={css.periodo}>
        <legend className="oculto">Período da reserva</legend>
        <Campo id="inicio" rotulo="Retirada" erro={erro?.campos.inicio}>
          {(ligacao) => <input {...ligacao} type="datetime-local" required defaultValue={padrao.inicio} autoFocus />}
        </Campo>
        <Campo id="fim" rotulo="Devolução" erro={erro?.campos.fim}>
          {(ligacao) => <input {...ligacao} type="datetime-local" required defaultValue={padrao.fim} />}
        </Campo>
      </fieldset>
      {/* A recusa do banco (conflito com outra reserva) aparece aqui, logo abaixo do período */}
      {erro && (
        <p role="alert" className="erro">
          {erro.message}
        </p>
      )}
      <Campo id="observacao" rotulo="Observação (opcional)" erro={erro?.campos.observacao}>
        {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} />}
      </Campo>
      <div className={css.botoes}>
        <button type="submit" className="botao botao-principal" aria-disabled={reservar.isPending}>
          {reservar.isPending ? 'Reservando…' : 'Confirmar reserva'}
        </button>
        <button type="button" className="botao" onClick={aoCancelar}>
          Cancelar
        </button>
      </div>
    </form>
  )
}
