import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useRef, useState, type ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { api, type Ativo, type Depreciacao, type Historico, type Manutencao, type Pagina, type Reserva } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import FormularioDeItem from '../componentes/FormularioDeItem.tsx'
import FormularioDeReserva from '../componentes/FormularioDeReserva.tsx'
import Passe, { type Segmento } from '../componentes/Passe.tsx'
import { SinalDoItem } from '../componentes/Sinal.tsx'
import { diaComAno, diaEHora, dinheiro, hojeNoCampo } from '../formato.ts'
import { acoesDoItem, type AcaoDoItem } from '../item/acoes.ts'
import { comQuemEsta } from '../item/comQuemEsta.ts'
import Excluir from '../item/Excluir.tsx'
import { DarBaixa, Emprestar, FecharConserto, MandarParaConserto, Receber } from '../item/Formularios.tsx'
import { useEuLogado } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './Item.module.css'

const BOTAO: Record<AcaoDoItem, string> = {
  reservar: 'Reservar',
  emprestar: 'Emprestar',
  receber: 'Registrar devolução',
  conserto: 'Registrar conserto',
  'fechar-conserto': 'Fechar o conserto',
  baixa: 'Dar baixa',
  editar: 'Editar',
}

/** A página do item: /acervo/:id e o link do QR da etiqueta, /a/PAT-000123 (o código não é o id). */
export default function Item() {
  const { id, codigo } = useParams()
  const ativo = useQuery({
    queryKey: ['ativo', id ?? codigo],
    queryFn: () =>
      api<Ativo>(id ? `/api/ativos/${encodeURIComponent(id)}` : `/api/ativos/codigo/${encodeURIComponent(codigo ?? '')}`),
  })
  useTitulo(ativo.data?.codigo ?? codigo?.toUpperCase())

  if (ativo.isPending) return <p className="aviso" role="status">Carregando o item…</p>
  if (!ativo.data)
    return (
      <div className="aviso">
        <p role="alert">{ativo.error?.message}</p>
        <Link to="/acervo">Ver o acervo</Link>
      </div>
    )
  // Com a chave, ler a etiqueta de outro item não deixa nada do anterior na tela, nem um formulário aberto
  return <PaginaDoItem key={ativo.data.id} ativo={ativo.data} erro={ativo.error} />
}

/** O erro é o da última atualização: o item de antes continua na tela, e ela diz que ele pode ter mudado. */
function PaginaDoItem({ ativo: a, erro }: { ativo: Ativo; erro: Error | null }) {
  const eu = useEuLogado()
  const gestor = eu.papel === 'GESTOR'
  const agenda = useQuery({ queryKey: ['agenda', a.id], queryFn: () => api<Reserva[]>(`/api/ativos/${a.id}/agenda`) })
  // Daqui para baixo, tudo é do gestor (seguranca/Permissoes.java): para o colaborador, nem se pede
  const historico = useQuery({
    queryKey: ['historico', a.id],
    queryFn: () => api<Historico>(`/api/ativos/${a.id}/historico`),
    enabled: gestor,
  })
  const [em, setEm] = useState('')
  const valor = useQuery({
    queryKey: ['depreciacao', a.id, em],
    queryFn: () => api<Depreciacao>(`/api/ativos/${a.id}/depreciacao${em && `?em=${em}`}`),
    enabled: gestor,
    placeholderData: keepPreviousData,
  })
  const emUso = gestor && a.status === 'EM_USO'
  const comQuem = useQuery({ queryKey: ['com-quem', a.id], queryFn: () => comQuemEsta(a.id), enabled: emUso })
  const noConserto = gestor && a.status === 'EM_MANUTENCAO'
  const conserto = useQuery({
    queryKey: ['conserto', a.id],
    queryFn: async () => (await api<Pagina<Manutencao>>(`/api/manutencoes?abertas=true&ativoId=${a.id}`)).content[0] ?? null,
    enabled: noConserto,
  })

  const acoes = acoesDoItem(a).filter((acao) => gestor || acao === 'reservar')
  const [aberta, setAberta] = useState<AcaoDoItem>()
  const [desistiu, setDesistiu] = useState<AcaoDoItem>() // depois de "Cancelar", o foco volta para o botão dela
  const [mensagem, setMensagem] = useState<ReactNode>('')
  const aviso = useRef<HTMLDivElement>(null)

  function concluir(texto: ReactNode) {
    setAberta(undefined)
    setDesistiu(undefined)
    setMensagem(texto)
    aviso.current?.focus() // o formulário some com o botão: o foco vai para o que aconteceu
  }

  const doFormulario = {
    ativo: a,
    aoConcluir: concluir,
    aoCancelar: () => {
      setDesistiu(aberta)
      setAberta(undefined)
    },
  }
  const formularios: Record<AcaoDoItem, () => ReactNode> = {
    reservar: () => (
      <FormularioDeReserva
        {...doFormulario}
        pessoaId={gestor ? undefined : eu.pessoaId}
        aoConcluir={(reserva) => {
          const periodo = `${diaEHora(reserva.inicio)} até ${diaEHora(reserva.fim)}`
          concluir(
            gestor ? (
              `Reservado para ${reserva.pessoa.nome}: ${periodo}.`
            ) : (
              <>
                Reservado para você: {periodo}. <Link to="/minhas-reservas">Ver em Meus itens</Link>
              </>
            ),
          )
        }}
      />
    ),
    emprestar: () => <Emprestar {...doFormulario} />,
    receber: () => <Receber {...doFormulario} comQuem={comQuem.data} />,
    conserto: () => <MandarParaConserto {...doFormulario} />,
    'fechar-conserto': () => <FecharConserto {...doFormulario} conserto={conserto.data} />,
    baixa: () => <DarBaixa {...doFormulario} />,
    editar: () => (
      <>
        <FormularioDeItem {...doFormulario} aoConcluir={() => concluir('Cadastro atualizado.')} />
        <Excluir ativo={a} />
      </>
    ),
  }

  const marcaEModelo = [a.marca, a.modelo].filter(Boolean).join(' ')
  const segmentos: Segmento[] = [
    { rotulo: 'Situação', valor: <SinalDoItem status={a.status} /> },
    ...(emUso && comQuem.data
      ? [
          { rotulo: 'Com', valor: comQuem.data.pessoa.nome },
          { rotulo: 'Volta', valor: `${comQuem.data.volta}${comQuem.data.atrasado ? ' (atrasado)' : ''}`, alerta: comQuem.data.atrasado },
        ]
      : []),
    ...(noConserto && conserto.data
      ? [
          { rotulo: 'Problema', valor: conserto.data.problema },
          { rotulo: 'Conserto com', valor: conserto.data.fornecedor ?? 'Não informado' },
        ]
      : []),
    { rotulo: 'Categoria', valor: a.categoria.nome },
    ...(a.placa ? [{ rotulo: 'Placa', valor: <span className="codigo">{a.placa}</span> }] : []),
    { rotulo: 'Local', valor: a.localizacao ?? 'Não informado' },
    ...(marcaEModelo ? [{ rotulo: 'Marca e modelo', valor: marcaEModelo }] : []),
    ...(gestor && a.numeroSerie ? [{ rotulo: 'Número de série', valor: <span className="codigo">{a.numeroSerie}</span> }] : []),
  ]
  const proximas = agenda.data?.filter((reserva) => reserva.status === 'ATIVA') ?? []
  const erroDoCartao = erro ?? comQuem.error ?? conserto.error

  return (
    <div className={css.tela}>
      <div className={css.principal}>
        {/* No celular o cartão é curto: o canhoto com "Reservar para mim" já cai na metade de baixo da tela, ao alcance do polegar */}
        <Passe titulo="h1" codigo={a.codigo} nome={a.nome} etiquetaDe={gestor ? a.id : undefined} segmentos={segmentos}>
          {aberta ? (
            formularios[aberta]()
          ) : acoes.length === 0 ? (
            <p>
              {gestor
                ? 'A baixa é definitiva: o item fica aqui só como histórico.'
                : 'Este item não está aberto para reserva. Fale com o gestor do patrimônio.'}
            </p>
          ) : (
            acoes.map((acao, posicao) => (
              <button
                key={acao}
                type="button"
                className={posicao === 0 ? 'botao botao-principal' : 'botao'}
                autoFocus={desistiu === acao}
                onClick={() => {
                  setMensagem('')
                  setAberta(acao)
                }}
              >
                {gestor ? BOTAO[acao] : 'Reservar para mim'}
              </button>
            ))
          )}
        </Passe>
        {erroDoCartao && (
          <p role="alert" className="erro">
            O item pode estar desatualizado. {erroDoCartao.message}
          </p>
        )}
        <div ref={aviso} tabIndex={-1} role="status" className={css.mensagem}>
          {mensagem}
        </div>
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

        {gestor && (
          <section aria-labelledby="titulo-valor">
            {/* A data vem da resposta: no item baixado, a conta para no dia da baixa */}
            <h2 id="titulo-valor" className="titulo-secao">
              {valor.data && valor.data.em !== hojeNoCampo() ? `Valor em ${diaComAno(valor.data.em)}` : 'Valor de hoje'}
            </h2>
            {valor.data && (
              <>
                <p className={css.valor}>{dinheiro(valor.data.valorContabil)}</p>
                <p className={css.apagado}>
                  Pago {dinheiro(a.valorAquisicao)} em {diaComAno(a.dataAquisicao)}, com {valor.data.mesesDepreciados} de{' '}
                  {valor.data.vidaUtilMeses} meses de vida útil.
                </p>
              </>
            )}
            {valor.isError && (
              <p role="alert" className="erro">
                {valor.error.message}
              </p>
            )}
            <div className={css.outraData}>
              <Campo id="em" rotulo="Ver o valor em outra data">
                {(ligacao) => (
                  // Enquanto o ano é digitado, o campo passa por 0002, 0020 e 0202: só vale quando ele está inteiro
                  <input
                    {...ligacao}
                    type="date"
                    onChange={({ target: { value } }) => (value === '' || value >= '1900') && setEm(value)}
                  />
                )}
              </Campo>
            </div>
          </section>
        )}

        {gestor && (
          <section aria-labelledby="titulo-historico">
            <h2 id="titulo-historico" className="titulo-secao">
              Linha do tempo
            </h2>
            {historico.isPending ? (
              <p className={css.apagado}>Carregando…</p>
            ) : historico.isError ? (
              <p role="alert" className="erro">
                {historico.error.message}
              </p>
            ) : (
              <ol className={css.linhaDoTempo}>
                {historico.data.eventos.map((evento) => (
                  <li key={`${evento.quando}-${evento.tipo}`}>
                    <time dateTime={evento.quando}>{diaEHora(evento.quando)}</time>
                    <span>{evento.descricao}</span>
                  </li>
                ))}
              </ol>
            )}
          </section>
        )}
      </div>
    </div>
  )
}
