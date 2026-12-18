import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import { api, type Emprestimo, type Manutencao, type Pagina, type Pessoa, type Reserva } from '../api.ts'
import Aviso from '../componentes/Aviso.tsx'
import DoisToques from '../componentes/DoisToques.tsx'
import FormularioDeReserva from '../componentes/FormularioDeReserva.tsx'
import Sinal from '../componentes/Sinal.tsx'
import Tabela from '../componentes/Tabela.tsx'
import { useFiltros } from '../filtros.ts'
import { dia, diaEHora, dinheiro } from '../formato.ts'
import { useAgora } from '../hoje/useAgora.ts'
import { useTitulo } from '../titulo.ts'
import { useRegistro } from '../useRegistro.ts'
import css from './Lista.module.css'

const ABAS = { reservas: 'Reservas', emprestimos: 'Empréstimos', consertos: 'Consertos' }

/** Tudo o que sai, volta e vai para o conserto. O painel de hoje mostra o dia; aqui está a lista inteira. */
export default function Movimentos() {
  useTitulo('Movimentos')
  const { ler } = useFiltros()
  const aba = ler('aba') in ABAS ? ler('aba') : 'reservas'
  return (
    <div>
      <h1 className="titulo-pagina">Movimentos</h1>
      <nav aria-label="Tipo de movimento" className={css.abas}>
        {Object.entries(ABAS).map(([chave, nome]) => (
          <Link key={chave} to={`/movimentos?aba=${chave}`} aria-current={chave === aba ? 'page' : undefined}>
            {nome}
          </Link>
        ))}
      </nav>
      {aba === 'emprestimos' ? <Emprestimos /> : aba === 'consertos' ? <Consertos /> : <Reservas />}
    </div>
  )
}

function Reservas() {
  const { ler, pagina } = useFiltros()
  const ativas = ler('mostrar') !== 'todas'
  const agora = useAgora()
  const { avisar, registrar, pendente, aviso } = useRegistro()
  const [reservando, setReservando] = useState(false)
  const [desistiu, setDesistiu] = useState(false) // depois de "Cancelar", o foco volta para "Nova reserva"
  const reservas = useQuery({
    queryKey: ['reservas', ativas, pagina],
    queryFn: () => api<Pagina<Reserva>>(`/api/reservas?ativas=${ativas}&page=${pagina}&size=20`),
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <div className={css.mostrar}>
        <Mostrar opcoes={{ '': 'Em andamento', todas: 'Todas' }} />
        {!reservando && (
          <button type="button" className="botao botao-principal" autoFocus={desistiu} onClick={() => setReservando(true)}>
            Nova reserva
          </button>
        )}
      </div>
      {reservando && (
        <div className={css.aberto}>
          <FormularioDeReserva
            aoConcluir={(reserva) => {
              setReservando(false)
              avisar(`${reserva.ativo.codigo} reservado para ${reserva.pessoa.nome}.`)
            }}
            aoCancelar={() => {
              setReservando(false)
              setDesistiu(true)
            }}
          />
        </div>
      )}
      <Aviso {...aviso} />
      <Tabela
        consulta={reservas}
        legenda="Reservas"
        colunas={['Item', 'Para', 'Período', 'Situação', 'Ação']}
        vazia="Nenhuma reserva por aqui."
        linha={(reserva) => {
          const { codigo } = reserva.ativo
          const base = `/api/reservas/${reserva.id}`
          const marcada = reserva.status === 'ATIVA' && !reserva.retiradaEm
          const naHora = new Date(reserva.inicio) <= agora && agora < new Date(reserva.fim)
          return (
            <tr key={reserva.id}>
              <CelulaDoItem ativo={reserva.ativo} />
              <CelulaDaPessoa pessoa={reserva.pessoa} />
              <td>
                {diaEHora(reserva.inicio)}
                <small>até {diaEHora(reserva.fim)}</small>
              </td>
              <td>{situacaoDaReserva(reserva, agora)}</td>
              <td>
                <div className={css.acoes}>
                  {reserva.status === 'ATIVA' && reserva.retiradaEm && (
                    <Registrar
                      nome="Registrar devolução"
                      codigo={codigo}
                      pendente={pendente(`${base}/devolucao`)}
                      aoClicar={() => registrar(`${base}/devolucao`, `Devolução registrada: ${codigo}.`)}
                    />
                  )}
                  {/* A API só aceita a retirada dentro do horário reservado */}
                  {marcada && naHora && (
                    <Registrar
                      nome="Registrar retirada"
                      codigo={codigo}
                      pendente={pendente(`${base}/retirada`)}
                      aoClicar={() => registrar(`${base}/retirada`, `Retirada registrada: ${codigo}.`)}
                    />
                  )}
                  {marcada && (
                    <DoisToques
                      acao="Cancelar"
                      alvo={`a reserva do ${codigo} para ${reserva.pessoa.nome}`}
                      confirmar="Confirmar cancelamento"
                      fazendo="Cancelando…"
                      pendente={pendente(`${base}/cancelamento`)}
                      aoConfirmar={() => registrar(`${base}/cancelamento`, `Reserva do ${codigo} cancelada.`)}
                    />
                  )}
                </div>
              </td>
            </tr>
          )
        }}
      />
    </>
  )
}

function situacaoDaReserva(reserva: Reserva, agora: Date): ReactNode {
  if (reserva.status === 'CANCELADA') return <Sinal tom="fim">Cancelada</Sinal>
  if (reserva.status === 'CONCLUIDA') return <Sinal tom="fim">Devolvida</Sinal>
  if (reserva.retiradaEm) return reserva.atrasada ? <Sinal tom="atraso">Atrasada</Sinal> : <Sinal tom="uso">Retirada</Sinal>
  return new Date(reserva.fim) <= agora ? <Sinal tom="fim">Não foi retirada</Sinal> : <Sinal tom="marcado">Marcada</Sinal>
}

function Emprestimos() {
  const { ler, pagina } = useFiltros()
  const mostrar = ler('mostrar')
  const { registrar, pendente, aviso } = useRegistro()
  const emprestimos = useQuery({
    queryKey: ['emprestimos', mostrar, pagina],
    queryFn: async () => {
      if (mostrar !== 'atrasados')
        return api<Pagina<Emprestimo>>(`/api/emprestimos?abertos=${mostrar !== 'todos'}&page=${pagina}&size=20`)
      const atrasados = await api<Emprestimo[]>('/api/emprestimos/atrasados') // vem inteira, sem páginas
      return { content: atrasados, page: { number: 0, totalPages: 1, totalElements: atrasados.length } }
    },
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <div className={css.mostrar}>
        <Mostrar opcoes={{ '': 'Em aberto', atrasados: 'Atrasados', todos: 'Todos' }} />
      </div>
      <Aviso {...aviso} />
      <Tabela
        consulta={emprestimos}
        legenda="Empréstimos"
        colunas={['Item', 'Com', 'Saiu em', 'Volta', 'Situação', 'Ação']}
        vazia={
          <>
            Nenhum empréstimo por aqui. Para emprestar, abra o item pelo <Link to="/acervo">acervo</Link>.
          </>
        }
        linha={(emprestimo) => {
          const { codigo } = emprestimo.ativo
          const devolucao = `/api/emprestimos/${emprestimo.id}/devolucao`
          return (
            <tr key={emprestimo.id}>
              <CelulaDoItem ativo={emprestimo.ativo} />
              <CelulaDaPessoa pessoa={emprestimo.pessoa} />
              <td>{diaEHora(emprestimo.retiradoEm)}</td>
              <td>{emprestimo.devolucaoPrevista ? dia(emprestimo.devolucaoPrevista) : 'Sem data'}</td>
              <td>
                {emprestimo.devolvidoEm ? (
                  <Sinal tom="fim">Voltou em {diaEHora(emprestimo.devolvidoEm)}</Sinal>
                ) : emprestimo.atrasado ? (
                  <Sinal tom="atraso">Atrasado</Sinal>
                ) : (
                  <Sinal tom="uso">Em uso</Sinal>
                )}
              </td>
              <td>
                {!emprestimo.devolvidoEm && (
                  <div className={css.acoes}>
                    <Registrar
                      nome="Registrar devolução"
                      codigo={codigo}
                      pendente={pendente(devolucao)}
                      aoClicar={() => registrar(devolucao, `Devolução registrada: ${codigo}.`)}
                    />
                  </div>
                )}
              </td>
            </tr>
          )
        }}
      />
    </>
  )
}

function Consertos() {
  const { ler, pagina } = useFiltros()
  const abertas = ler('mostrar') !== 'todos'
  const consertos = useQuery({
    queryKey: ['consertos', abertas, pagina],
    queryFn: () => api<Pagina<Manutencao>>(`/api/manutencoes?abertas=${abertas}&page=${pagina}&size=20`),
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <div className={css.mostrar}>
        <Mostrar opcoes={{ '': 'No conserto agora', todos: 'Todos' }} />
      </div>
      <Tabela
        consulta={consertos}
        legenda="Consertos"
        colunas={['Item', 'Problema', 'Entrou em', 'Situação', 'Custo']}
        vazia="Nenhum conserto por aqui."
        linha={(conserto) => (
          <tr key={conserto.id}>
            <CelulaDoItem ativo={conserto.ativo} />
            <td>
              {conserto.problema}
              {conserto.fornecedor && <small>{conserto.fornecedor}</small>}
            </td>
            <td>{diaEHora(conserto.abertaEm)}</td>
            <td>
              {conserto.fechadaEm ? (
                <>
                  <Sinal tom="fim">{conserto.resultado === 'CONSERTADO' ? 'Consertado' : 'Sem conserto'}</Sinal>
                  <small>{diaEHora(conserto.fechadaEm)}</small>
                </>
              ) : (
                // O resultado e o custo são pedidos na página do item, onde está o resto da história dele
                <Link to={`/acervo/${conserto.ativo.id}`}>
                  Fechar o conserto <span className="oculto">do {conserto.ativo.codigo}</span>
                </Link>
              )}
            </td>
            <td>{conserto.custo === null ? 'Não informado' : dinheiro(conserto.custo)}</td>
          </tr>
        )}
      />
    </>
  )
}

function Mostrar({ opcoes }: { opcoes: Record<string, string> }) {
  const { ler, filtrar } = useFiltros()
  return (
    <div className="campo">
      <label htmlFor="mostrar">Mostrar</label>
      <select id="mostrar" value={ler('mostrar')} onChange={(evento) => filtrar({ mostrar: evento.target.value })}>
        {Object.entries(opcoes).map(([valor, nome]) => (
          <option key={valor} value={valor}>
            {nome}
          </option>
        ))}
      </select>
    </div>
  )
}

function Registrar({ nome, codigo, pendente, aoClicar }: { nome: string; codigo: string; pendente: boolean; aoClicar: () => void }) {
  return (
    <button type="button" className="botao" aria-disabled={pendente} onClick={aoClicar}>
      {pendente ? 'Registrando…' : nome} <span className="oculto">do {codigo}</span>
    </button>
  )
}

function CelulaDoItem({ ativo }: { ativo: Reserva['ativo'] }) {
  return (
    <td>
      <Link to={`/acervo/${ativo.id}`} className="codigo">
        {ativo.codigo}
      </Link>
      <small>{ativo.nome}</small>
    </td>
  )
}

function CelulaDaPessoa({ pessoa }: { pessoa: Pessoa }) {
  return (
    <td>
      {pessoa.nome}
      {pessoa.setor && <small>{pessoa.setor}</small>}
    </td>
  )
}
