import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useRef, useState } from 'react'
import { Link } from 'react-router'
import { api, type DiaDeHoje, type Movimento } from '../api.ts'
import Passe, { type Segmento } from '../componentes/Passe.tsx'
import { dia, diaEHora, diaPorExtenso, hora } from '../formato.ts'
import { situacao, type Situacao } from '../hoje/situacao.ts'
import { useAgora } from '../hoje/useAgora.ts'
import { useVistos } from '../hoje/useVistos.ts'
import { useTitulo } from '../titulo.ts'
import css from './Hoje.module.css'

type Linha = { m: Movimento; s: Situacao }
type Filtro = { nome: string; passa: (linha: Linha) => boolean }

const FILTROS: Filtro[] = [
  { nome: 'Todos', passa: () => true },
  { nome: 'Saídas', passa: ({ m }) => m.tipo === 'SAIDA' },
  { nome: 'Devoluções', passa: ({ m }) => m.tipo === 'DEVOLUCAO' },
  { nome: 'Atrasados', passa: ({ s }) => s.tipo === 'atrasada' },
]

/** O dia da empresa como um painel de partidas: tudo o que sai e volta hoje, por horário (GET /api/hoje). */
export default function Hoje() {
  useTitulo('Hoje')
  const agora = useAgora()
  const hoje = useQuery({ queryKey: ['hoje'], queryFn: () => api<DiaDeHoje>('/api/hoje'), refetchInterval: 60_000 })
  const { vistos, marcarVisto } = useVistos(hoje.data?.movimentos.map((m) => m.id))
  const [filtro, setFiltro] = useState(FILTROS[0])
  const [escolhido, setEscolhido] = useState<string>()
  const [aviso, setAviso] = useState('')
  const lado = useRef<HTMLElement>(null)

  if (hoje.isPending) return <p className="aviso" role="status">Carregando o dia…</p>
  if (hoje.isError) return <p className="aviso" role="alert">{hoje.error.message}</p>

  const { dia: diaDeHoje, movimentos, noConserto } = hoje.data
  const linhas = movimentos.map((m) => ({ m, s: situacao(m, agora) }))
  const acesa = (linha: Linha) => linha.s.tipo === 'atrasada' && !vistos.has(linha.m.id)
  const visiveis = linhas.filter(filtro.passa)
  // Sem escolha, o cartão mostra a primeira linha acesa: é a que pede atenção. Com escolha, fica nela, mesmo que
  // a linha saia do painel: o cartão nunca troca de item embaixo do clique de quem está registrando uma devolução
  const selecionada = escolhido ? linhas.find((l) => l.m.id === escolhido) : (linhas.find(acesa) ?? linhas[0])

  return (
    <div className={css.tela}>
      <section className={css.painel} aria-labelledby="titulo-hoje">
        <header className={css.cabecalho}>
          <h1 id="titulo-hoje" className="titulo-pagina">
            Hoje
          </h1>
          <p className={css.data}>{diaPorExtenso(diaDeHoje)}</p>
          {noConserto > 0 && (
            <Link to="/acervo?status=EM_MANUTENCAO" className={css.conserto}>
              {noConserto === 1 ? '1 item no conserto' : `${noConserto} itens no conserto`}
            </Link>
          )}
          <time className={css.relogio} dateTime={agora.toISOString()}>
            {hora(agora)}
          </time>
        </header>

        <div role="group" aria-label="Mostrar no painel" className={css.filtros}>
          {FILTROS.map((f) => (
            <button key={f.nome} type="button" aria-pressed={f === filtro} onClick={() => setFiltro(f)}>
              {f.nome} <span className={css.contagem}>{linhas.filter(f.passa).length}</span>
            </button>
          ))}
        </div>

        {visiveis.length === 0 ? (
          <p className="aviso">
            {linhas.length === 0 ? 'Nenhuma saída nem devolução marcada para hoje.' : 'Nada para mostrar neste filtro agora.'}
          </p>
        ) : (
          <div className={css.rolagem}>
            <table className={css.tabela}>
              <caption className="oculto">Saídas e devoluções de hoje, por horário</caption>
              <thead>
                <tr>
                  <th scope="col">Hora</th>
                  <th scope="col">Código</th>
                  <th scope="col">Item</th>
                  <th scope="col">Com</th>
                  <th scope="col">Movimento</th>
                  <th scope="col">Situação</th>
                </tr>
              </thead>
              <tbody>
                {visiveis.map((linha) => {
                  const { m } = linha
                  const vista = linha.s.tipo === 'atrasada' && vistos.has(m.id)
                  const classes = [acesa(linha) && css.acesa, vista && css.vista, linha === selecionada && css.selecionada].filter(Boolean)
                  return (
                    <tr key={m.id} className={classes.join(' ') || undefined}>
                      <td className={css.hora}>
                        {quando(m, diaDeHoje)}
                        {!m.previsto && m.prazo && <small>prazo</small>}
                      </td>
                      <td className="codigo">{m.item.codigo}</td>
                      <td>
                        <button
                          type="button"
                          className={css.item}
                          aria-current={linha === selecionada || undefined}
                          onClick={() => {
                            setEscolhido(m.id)
                            // Com o cartão embaixo da tabela (telas estreitas), o foco vai até ele, e a tela rola junto
                            if (window.matchMedia?.('(max-width: 1100px)').matches) lado.current?.focus()
                          }}
                        >
                          {m.item.nome}
                        </button>
                        <small>{m.item.categoria}</small>
                      </td>
                      <td>
                        {m.pessoa.nome}
                        {m.pessoa.setor && <small>{m.pessoa.setor}</small>}
                      </td>
                      <td>
                        {m.tipo === 'SAIDA' ? 'Saída' : 'Devolução'}
                        <small>{m.origem === 'RESERVA' ? 'Reserva' : 'Empréstimo'}</small>
                      </td>
                      <td>
                        <div className={css.situacao}>
                          <span className={classeDaSituacao(linha, acesa(linha))}>{textoDaSituacao(linha)}</span>
                          {acesa(linha) && (
                            <button
                              type="button"
                              className={css.visto}
                              onClick={(evento) => {
                                // O botão some: o foco vai para o nome do item na mesma linha, e o cartão fica onde está
                                evento.currentTarget.closest('tr')?.querySelector('button')?.focus()
                                setEscolhido((atual) => atual ?? selecionada?.m.id)
                                marcarVisto(m.id)
                                setAviso(`Atraso do ${m.item.codigo} marcado como visto.`)
                              }}
                            >
                              Visto<span className="oculto">: atraso do {m.item.codigo}</span>
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <aside ref={lado} tabIndex={-1} className={css.lado} aria-label="Item escolhido">
        {selecionada ? (
          <CartaoDaLinha
            key={selecionada.m.id}
            linha={selecionada}
            diaDeHoje={diaDeHoje}
            aoAgir={() => setEscolhido(selecionada.m.id)}
            aoTerminar={(texto) => {
              setAviso(texto)
              lado.current?.focus() // o botão da ação some depois dela: o foco fica no cartão
            }}
          />
        ) : (
          <p className="aviso">
            {linhas.length === 0 ? 'Quando houver movimento, o cartão do item aparece aqui.' : 'Escolha um item no painel para ver o cartão.'}
          </p>
        )}
        {/* Fora do cartão: o aviso continua lá mesmo quando o cartão troca ou some */}
        <p role="status" className={css.mensagem}>
          {aviso}
        </p>
      </aside>
    </div>
  )
}

function quando(m: Movimento, diaDeHoje: string): string {
  // De um dia anterior (a reserva que não voltou), com a data: só a hora leria como hoje. O -03:00 é o atalho do situacao.ts
  if (m.previsto) return new Date(m.previsto) < new Date(`${diaDeHoje}T00:00:00-03:00`) ? diaEHora(m.previsto) : hora(m.previsto)
  if (m.prazo) return m.prazo === diaDeHoje ? 'Hoje' : dia(m.prazo)
  return hora(m.feitoEm ?? '') // voltou hoje um item sem prazo: vale a hora em que voltou
}

function textoDaSituacao({ m, s }: Linha): string {
  switch (s.tipo) {
    case 'concluida':
      return `${m.tipo === 'SAIDA' ? 'Saiu' : 'Voltou'} às ${hora(m.feitoEm ?? '')}`
    case 'agora':
      return 'Agora'
    case 'no-horario':
      return m.previsto ? 'No horário' : 'Até o fim do dia'
    case 'atrasada':
      return `Atrasado há ${s.ha}`
  }
}

function classeDaSituacao({ s }: Linha, acesa: boolean): string | undefined {
  if (s.tipo === 'concluida') return css.feito
  if (s.tipo === 'agora') return css.agora
  if (s.tipo === 'atrasada') return acesa ? css.atraso : css.atrasoVisto
  return undefined
}

type Acao = { nome: string; caminho: string; feito: string }

function acaoDe(m: Movimento): Acao | undefined {
  if (m.feitoEm) return undefined
  const base = m.origem === 'RESERVA' ? `/api/reservas/${m.origemId}` : `/api/emprestimos/${m.origemId}`
  if (m.tipo === 'DEVOLUCAO') return { nome: 'Registrar devolução', caminho: `${base}/devolucao`, feito: 'Devolução registrada' }
  if (m.origem === 'RESERVA') return { nome: 'Registrar retirada', caminho: `${base}/retirada`, feito: 'Retirada registrada' }
  return undefined // a saída do empréstimo é registrada quando ele é criado
}

function CartaoDaLinha({
  linha,
  diaDeHoje,
  aoAgir,
  aoTerminar,
}: {
  linha: Linha
  diaDeHoje: string
  aoAgir: () => void
  aoTerminar: (texto: string) => void
}) {
  const { m, s } = linha
  const cliente = useQueryClient()
  const acao = acaoDe(m)
  const registrar = useMutation({
    mutationFn: (pedido: Acao) => api(pedido.caminho, { method: 'POST' }),
    onSuccess: (_, pedido) => {
      aoTerminar(`${pedido.feito}: ${m.item.codigo}.`)
      return cliente.invalidateQueries({ queryKey: ['hoje'] })
    },
  })
  const primeiroNome = m.pessoa.nome.split(' ')[0]
  const aviso = `mailto:${m.pessoa.email}?subject=${encodeURIComponent(`Patrimo: ${m.item.codigo}`)}&body=${encodeURIComponent(
    `Olá, ${primeiroNome}. O horário marcado para o ${m.item.codigo} (${m.item.nome}) passou há ${s.tipo === 'atrasada' ? s.ha : ''}. Pode me dizer quando ele volta?`,
  )}`
  const segmentos: Segmento[] = [
    { rotulo: 'Categoria', valor: m.item.categoria },
    ...(m.item.placa ? [{ rotulo: 'Placa', valor: <span className="codigo">{m.item.placa}</span> }] : []),
    { rotulo: 'Com', valor: m.pessoa.nome },
    { rotulo: 'Setor', valor: m.pessoa.setor ?? 'Não informado' },
    { rotulo: 'Movimento', valor: `${m.tipo === 'SAIDA' ? 'Saída' : 'Devolução'} de ${m.origem === 'RESERVA' ? 'reserva' : 'empréstimo'}` },
    { rotulo: m.previsto ? 'Horário' : 'Prazo', valor: quando(m, diaDeHoje) },
    { rotulo: 'Situação', valor: textoDaSituacao(linha), alerta: s.tipo === 'atrasada' },
  ]

  return (
    <>
      <Passe codigo={m.item.codigo} nome={m.item.nome} etiquetaDe={m.item.id} segmentos={segmentos}>
        {acao && (
          // aria-disabled, e não disabled: o botão desligado perderia o foco no meio do pedido
          <button
            type="button"
            className="botao botao-principal"
            aria-disabled={registrar.isPending}
            onClick={() => {
              if (registrar.isPending) return
              aoAgir()
              registrar.mutate(acao)
            }}
          >
            {registrar.isPending ? 'Registrando…' : acao.nome}
          </button>
        )}
        {s.tipo === 'atrasada' && (
          <a className="botao" href={aviso}>
            Avisar {primeiroNome}
          </a>
        )}
        <Link to={`/acervo/${m.item.id}`} className="botao">
          Ver histórico
        </Link>
      </Passe>
      {registrar.isError && (
        <p role="alert" className="erro">
          {registrar.error.message}
        </p>
      )}
    </>
  )
}
