import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { api, ErroDaApi, type Ativo, type Categoria, type Pagina, type StatusAtivo } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import { NOME_DO_STATUS, paraCampo } from '../formato.ts'
import { useEuLogado } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './Acervo.module.css'

const STATUS = Object.keys(NOME_DO_STATUS) as StatusAtivo[]
const POR_PAGINA = 20

/** Todos os itens, com busca e filtros guardados na URL (o link de uma busca pode ser enviado a alguém). */
export default function Acervo() {
  useTitulo('Acervo')
  const gestor = useEuLogado().papel === 'GESTOR'
  const [parametros, setParametros] = useSearchParams()
  const busca = parametros.get('busca') ?? ''
  const categoria = parametros.get('categoria') ?? ''
  const status = parametros.get('status') ?? ''
  const pagina = Number(parametros.get('pagina')) || 0
  const [cadastrando, setCadastrando] = useState(false)
  const [desistiu, setDesistiu] = useState(false) // depois de "Cancelar", o foco volta para "Cadastrar item"
  const campoBusca = useRef<HTMLInputElement>(null)
  // A busca do topo também muda o ?busca=: o campo acompanha sem ser recriado, e quem está nele não perde o foco
  useEffect(() => {
    if (campoBusca.current) campoBusca.current.value = busca
  }, [busca])

  const categorias = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/api/categorias'), staleTime: Infinity })
  const consulta = new URLSearchParams({ page: String(pagina), size: String(POR_PAGINA) })
  if (busca) consulta.set('busca', busca)
  if (categoria) consulta.set('categoriaId', categoria)
  if (status) consulta.set('status', status)
  const ativos = useQuery({
    queryKey: ['ativos', consulta.toString()],
    queryFn: () => api<Pagina<Ativo>>(`/api/ativos?${consulta}`),
    placeholderData: keepPreviousData,
  })

  function filtrar(mudancas: Record<string, string>) {
    const novos = new URLSearchParams(parametros)
    for (const [chave, valor] of Object.entries(mudancas)) {
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
    }
    if (!('pagina' in mudancas)) novos.delete('pagina')
    setParametros(novos)
  }

  const total = ativos.data?.page.totalElements
  const paginas = ativos.data?.page.totalPages ?? 0

  return (
    <div>
      <header className={css.cabecalho}>
        <h1 className="titulo-pagina">Acervo</h1>
        {total !== undefined && <p className={css.total} role="status">{total === 1 ? '1 item' : `${total} itens`}</p>}
        {gestor && !cadastrando && (
          <button type="button" className="botao botao-principal" autoFocus={desistiu} onClick={() => setCadastrando(true)}>
            Cadastrar item
          </button>
        )}
      </header>

      {cadastrando && (
        <NovoItem categorias={categorias.data ?? []} aoCancelar={() => {
            setCadastrando(false)
            setDesistiu(true)
          }}
        />
      )}

      <form
        role="search"
        aria-label="Filtrar o acervo"
        className={css.filtros}
        onSubmit={(evento) => {
          evento.preventDefault()
          filtrar({ busca: String(new FormData(evento.currentTarget).get('busca') ?? '').trim() })
        }}
      >
        <div className="campo">
          <label htmlFor="busca">Nome, código ou placa</label>
          <input ref={campoBusca} id="busca" name="busca" type="search" defaultValue={busca} />
        </div>
        <div className="campo">
          <label htmlFor="filtro-categoria">Categoria</label>
          <select id="filtro-categoria" value={categoria} onChange={(evento) => filtrar({ categoria: evento.target.value })}>
            <option value="">Todas</option>
            {categorias.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
              </option>
            ))}
          </select>
        </div>
        <div className="campo">
          <label htmlFor="filtro-status">Situação</label>
          <select id="filtro-status" value={status} onChange={(evento) => filtrar({ status: evento.target.value })}>
            <option value="">Todas</option>
            {STATUS.map((s) => (
              <option key={s} value={s}>
                {NOME_DO_STATUS[s]}
              </option>
            ))}
          </select>
        </div>
        <button type="submit" className="botao">
          Buscar
        </button>
      </form>

      {ativos.isPending ? (
        <p className="aviso" role="status">Carregando o acervo…</p>
      ) : ativos.isError ? (
        <p className="aviso" role="alert">{ativos.error.message}</p>
      ) : ativos.data.content.length === 0 ? (
        <p className="aviso">
          Nenhum item com esses filtros. <Link to="/acervo">Ver o acervo inteiro</Link>
        </p>
      ) : (
        <div className={css.rolagem}>
          <table className={css.tabela}>
            <caption className="oculto">Itens do acervo</caption>
            <thead>
              <tr>
                <th scope="col">Código</th>
                <th scope="col">Item</th>
                <th scope="col">Categoria</th>
                <th scope="col">Situação</th>
                <th scope="col">Local</th>
              </tr>
            </thead>
            <tbody>
              {ativos.data.content.map((a) => (
                <tr key={a.id}>
                  <td>
                    <Link to={`/acervo/${a.id}`} className="codigo">
                      {a.codigo}
                    </Link>
                  </td>
                  <td>
                    {a.nome}
                    {(a.marca || a.modelo) && <small>{[a.marca, a.modelo].filter(Boolean).join(' ')}</small>}
                  </td>
                  <td>{a.categoria.nome}</td>
                  <td>{NOME_DO_STATUS[a.status]}</td>
                  <td>{a.localizacao}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {paginas > 1 && (
        <nav aria-label="Páginas do acervo" className={css.paginas}>
          <button type="button" className="botao" aria-disabled={pagina === 0} onClick={() => pagina > 0 && filtrar({ pagina: String(pagina - 1) })}>
            Anterior
          </button>
          <p>
            Página {pagina + 1} de {paginas}
          </p>
          <button type="button" className="botao" aria-disabled={pagina + 1 >= paginas} onClick={() => pagina + 1 < paginas && filtrar({ pagina: String(pagina + 1) })}>
            Próxima
          </button>
        </nav>
      )}
    </div>
  )
}

function NovoItem({ categorias, aoCancelar }: { categorias: Categoria[]; aoCancelar: () => void }) {
  const navegar = useNavigate()
  const cliente = useQueryClient()
  const [categoriaId, setCategoriaId] = useState('')
  const exigePlaca = categorias.find((c) => String(c.id) === categoriaId)?.exigePlaca ?? false
  const cadastrar = useMutation({
    mutationFn: (dados: FormData) => {
      const texto = (campo: string) => String(dados.get(campo) ?? '').trim() || null
      const valor = texto('valorAquisicao')
      return api<Ativo>('/api/ativos', {
        method: 'POST',
        json: {
          nome: texto('nome'),
          categoriaId: categoriaId ? Number(categoriaId) : null,
          marca: texto('marca'),
          modelo: texto('modelo'),
          numeroSerie: texto('numeroSerie'),
          placa: exigePlaca ? texto('placa') : null,
          dataAquisicao: texto('dataAquisicao'),
          valorAquisicao: valor === null ? null : Number(valor),
          localizacao: texto('localizacao'),
          reservavel: dados.get('reservavel') === 'on',
        },
      })
    },
    onSuccess: async (criado) => {
      await cliente.invalidateQueries({ queryKey: ['ativos'] })
      navegar(`/acervo/${criado.id}`)
    },
  })
  const campos = cadastrar.error instanceof ErroDaApi ? cadastrar.error.campos : {}
  const formulario = useRef<HTMLFormElement>(null)
  useEffect(() => {
    formulario.current?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus() // com erro de campo, o foco vai até ele
  }, [cadastrar.error])

  return (
    <form
      ref={formulario}
      className={css.novo}
      onSubmit={(evento) => {
        evento.preventDefault()
        if (!cadastrar.isPending) cadastrar.mutate(new FormData(evento.currentTarget))
      }}
    >
      <h2 className="titulo-secao">Cadastrar item</h2>
      <div className={css.grade}>
        <Campo id="nome" rotulo="Nome" erro={campos.nome}>
          {(ligacao) => <input {...ligacao} required maxLength={120} autoFocus />}
        </Campo>
        <Campo id="categoriaId" rotulo="Categoria" erro={campos.categoriaId}>
          {(ligacao) => (
            <select {...ligacao} required value={categoriaId} onChange={(evento) => setCategoriaId(evento.target.value)}>
              <option value="">Escolha a categoria</option>
              {categorias.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nome}
                </option>
              ))}
            </select>
          )}
        </Campo>
        {exigePlaca && (
          <Campo id="placa" rotulo="Placa" erro={campos.placa}>
            {(ligacao) => <input {...ligacao} required maxLength={8} className="codigo" placeholder="ABC1D23" />}
          </Campo>
        )}
        <Campo id="dataAquisicao" rotulo="Data da compra" erro={campos.dataAquisicao}>
          {(ligacao) => <input {...ligacao} type="date" required max={paraCampo(new Date()).slice(0, 10)} />}
        </Campo>
        <Campo id="valorAquisicao" rotulo="Valor pago (R$)" erro={campos.valorAquisicao}>
          {(ligacao) => <input {...ligacao} type="number" required min={0} step="0.01" inputMode="decimal" />}
        </Campo>
        <Campo id="localizacao" rotulo="Local (opcional)" erro={campos.localizacao}>
          {(ligacao) => <input {...ligacao} maxLength={120} />}
        </Campo>
        <Campo id="marca" rotulo="Marca (opcional)" erro={campos.marca}>
          {(ligacao) => <input {...ligacao} maxLength={60} />}
        </Campo>
        <Campo id="modelo" rotulo="Modelo (opcional)" erro={campos.modelo}>
          {(ligacao) => <input {...ligacao} maxLength={60} />}
        </Campo>
        <Campo id="numeroSerie" rotulo="Número de série (opcional)" erro={campos.numeroSerie}>
          {(ligacao) => <input {...ligacao} maxLength={80} />}
        </Campo>
      </div>
      <label className={css.marcar}>
        <input type="checkbox" name="reservavel" defaultChecked /> Aberto para reserva dos colaboradores
      </label>
      {cadastrar.isError && (
        <p role="alert" className="erro">
          {cadastrar.error.message}
        </p>
      )}
      <div className={css.botoes}>
        <button type="submit" className="botao botao-principal" aria-disabled={cadastrar.isPending}>
          {cadastrar.isPending ? 'Cadastrando…' : 'Cadastrar'}
        </button>
        <button type="button" className="botao" onClick={aoCancelar}>
          Cancelar
        </button>
      </div>
    </form>
  )
}
