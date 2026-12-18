// A conversa com a API do Patrimo e os formatos que ela devolve (os records de resposta do back-end)

export type Papel = 'GESTOR' | 'COLABORADOR'
export type Eu = { pessoaId: number; nome: string; email: string; papel: Papel; ativo: boolean }
export type Pessoa = { id: number; nome: string; email: string; setor: string | null }
export type Categoria = { id: number; nome: string; exigePlaca: boolean; vidaUtilMeses: number; valorResidualPct: number }
export type StatusAtivo = 'DISPONIVEL' | 'EM_USO' | 'EM_MANUTENCAO' | 'BAIXADO'

export type Ativo = {
  id: number
  codigo: string
  nome: string
  categoria: Categoria
  marca: string | null
  modelo: string | null
  numeroSerie: string | null
  placa: string | null
  dataAquisicao: string
  valorAquisicao: number
  status: StatusAtivo
  reservavel: boolean
  localizacao: string | null
}

/** Uma linha do painel de hoje (hoje/MovimentoDoDia.java): os horários vêm crus, a situação é calculada na tela. */
export type Movimento = {
  id: string
  origem: 'EMPRESTIMO' | 'RESERVA'
  origemId: number
  tipo: 'SAIDA' | 'DEVOLUCAO'
  previsto: string | null
  prazo: string | null
  feitoEm: string | null
  item: { id: number; codigo: string; nome: string; categoria: string; placa: string | null }
  pessoa: Pessoa
}
export type DiaDeHoje = { dia: string; movimentos: Movimento[]; noConserto: number }

type AtivoResumo = { id: number; codigo: string; nome: string }

export type Emprestimo = {
  id: number
  ativo: AtivoResumo
  pessoa: Pessoa
  retiradoEm: string
  devolucaoPrevista: string | null
  devolvidoEm: string | null
  atrasado: boolean
}

export type Manutencao = {
  id: number
  ativo: AtivoResumo
  abertaEm: string
  problema: string
  fornecedor: string | null
  fechadaEm: string | null
  resultado: 'CONSERTADO' | 'SEM_CONSERTO' | null
  custo: number | null
}

/** A senha temporária só vem nesta resposta: o banco guarda apenas o hash. */
export type SenhaTemporaria = { usuario: Eu; senhaTemporaria: string }

export type Reserva = {
  id: number
  ativo: AtivoResumo
  pessoa: Pessoa
  inicio: string
  fim: string
  status: 'ATIVA' | 'CONCLUIDA' | 'CANCELADA'
  retiradaEm: string | null
  atrasada: boolean
}

export type Historico = { custoTotalConsertos: number; eventos: { quando: string; tipo: string; descricao: string }[] }
export type Depreciacao = { em: string; valorContabil: number; acumulada: number; mesesDepreciados: number; vidaUtilMeses: number }
export type Pagina<T> = { content: T[]; page: { number: number; totalPages: number; totalElements: number } }

/** Um erro da API no formato da tela: a mensagem do ProblemDetail e o erro de cada campo (erro/TratadorDeErros.java). */
export class ErroDaApi extends Error {
  readonly status: number
  readonly campos: Record<string, string>

  constructor(status: number, mensagem: string, campos: Record<string, string> = {}) {
    super(mensagem)
    this.name = 'ErroDaApi'
    this.status = status
    this.campos = campos
  }
}

const ESCREVEM = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

// O Spring (csrf.spa) põe o token no cookie XSRF-TOKEN e confere a cópia no cabeçalho: outro site não lê o cookie
function tokenCsrf(): string | undefined {
  const par = document.cookie.split('; ').find((cookie) => cookie.startsWith('XSRF-TOKEN='))
  return par && decodeURIComponent(par.slice('XSRF-TOKEN='.length))
}

export async function api<T>(caminho: string, opcoes: RequestInit & { json?: unknown } = {}): Promise<T> {
  const { json, ...pedido } = opcoes
  const cabecalhos = new Headers(pedido.headers)
  cabecalhos.set('Accept', 'application/json')
  if (json !== undefined) cabecalhos.set('Content-Type', 'application/json')
  const token = ESCREVEM.has((pedido.method ?? 'GET').toUpperCase()) ? tokenCsrf() : undefined
  if (token) cabecalhos.set('X-XSRF-TOKEN', token)

  let resposta: Response
  try {
    resposta = await fetch(caminho, {
      ...pedido,
      headers: cabecalhos,
      credentials: 'same-origin',
      body: json !== undefined ? JSON.stringify(json) : pedido.body,
    })
  } catch {
    throw new ErroDaApi(0, 'Sem conexão com o Patrimo. Confira a rede e tente de novo.')
  }
  if (!resposta.ok) {
    const problema = await resposta.json().catch(() => ({}))
    throw new ErroDaApi(resposta.status, problema.detail ?? 'O Patrimo não conseguiu responder. Tente de novo.', problema.campos)
  }
  return (resposta.status === 204 ? undefined : await resposta.json()) as T
}

/** Todas as páginas de uma lista, de 100 em 100 (o máximo da API): para um select ou para procurar em toda ela. */
export async function tudo<T>(caminho: string): Promise<T[]> {
  const itens: T[] = []
  const separador = caminho.includes('?') ? '&' : '?'
  for (let pagina = 0, paginas = 1; pagina < paginas; pagina++) {
    const { content, page } = await api<Pagina<T>>(`${caminho}${separador}page=${pagina}&size=100`)
    itens.push(...content)
    paginas = page.totalPages
  }
  return itens
}
