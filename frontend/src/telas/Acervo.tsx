import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { api, type Ativo, type Categoria, type Pagina, type StatusAtivo } from '../api.ts'
import Busca from '../componentes/Busca.tsx'
import FormularioDeItem from '../componentes/FormularioDeItem.tsx'
import { SinalDoItem } from '../componentes/Sinal.tsx'
import Tabela from '../componentes/Tabela.tsx'
import { useFiltros } from '../filtros.ts'
import { NOME_DO_STATUS } from '../formato.ts'
import { useEuLogado } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './Lista.module.css'

const STATUS = Object.keys(NOME_DO_STATUS) as StatusAtivo[]

/** Todos os itens, com busca e filtros guardados na URL (o link de uma busca pode ser enviado a alguém). */
export default function Acervo() {
  useTitulo('Acervo')
  const gestor = useEuLogado().papel === 'GESTOR'
  const navegar = useNavigate()
  const chegada = useLocation().state as { aviso?: string } | null
  const { ler, pagina, filtrar } = useFiltros()
  const [busca, categoria, status] = [ler('busca'), ler('categoria'), ler('status')]
  const [cadastrando, setCadastrando] = useState(false)
  const [desistiu, setDesistiu] = useState(false) // depois de "Cancelar", o foco volta para "Cadastrar item"

  const categorias = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/api/categorias'), staleTime: Infinity })
  const consulta = new URLSearchParams({ page: String(pagina), size: '20' })
  if (busca) consulta.set('busca', busca)
  if (categoria) consulta.set('categoriaId', categoria)
  if (status) consulta.set('status', status)
  const ativos = useQuery({
    queryKey: ['ativos', consulta.toString()],
    queryFn: () => api<Pagina<Ativo>>(`/api/ativos?${consulta}`),
    placeholderData: keepPreviousData,
  })
  const total = ativos.data?.page.totalElements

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

      {/* De quem excluiu um item (item/Excluir.tsx): a Moldura põe o foco aqui, e o leitor de tela ouve o que aconteceu */}
      {chegada?.aviso && (
        <p data-chegada className={css.chegada}>
          {chegada.aviso}
        </p>
      )}

      {cadastrando && (
        <div className={css.aberto}>
          <FormularioDeItem
            aoConcluir={(criado) => navegar(`/acervo/${criado.id}`)}
            aoCancelar={() => {
              setCadastrando(false)
              setDesistiu(true)
            }}
          />
        </div>
      )}

      <Busca rotulo="Filtrar o acervo" campo="Nome, código, placa ou número de série">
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
      </Busca>

      <Tabela
        consulta={ativos}
        legenda="Itens do acervo"
        colunas={['Código', 'Item', 'Categoria', 'Situação', 'Local']}
        vazia={
          <>
            Nenhum item com esses filtros. <Link to="/acervo">Ver o acervo inteiro</Link>
          </>
        }
        linha={(a) => (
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
            <td>
              <SinalDoItem status={a.status} />
            </td>
            <td>{a.localizacao}</td>
          </tr>
        )}
      />
    </div>
  )
}
