import type { Papel, StatusAtivo } from './api.ts'

// O mesmo fuso do relogio() do back-end: "hoje" é o dia de São Paulo, esteja o navegador onde estiver
const FUSO = 'America/Sao_Paulo'

const horaMinuto = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, hour: '2-digit', minute: '2-digit' })
const diaHora = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
const diaAnoHora = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
// As datas sem hora (LocalDate) chegam como "2026-12-17": lidas em UTC, para o dia não andar com o fuso
const diaMes = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: '2-digit', month: '2-digit' })
const diaMesAno = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: '2-digit', month: '2-digit', year: 'numeric' })
const extenso = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', weekday: 'long', day: 'numeric', month: 'long' })
const real = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

const semHora = (data: string) => new Date(`${data}T00:00:00Z`)
// A linha do tempo de um item atravessa anos: o ano só aparece quando não é o atual
const deOutroAno = (data: string) => data.slice(0, 4) !== hojeNoCampo().slice(0, 4)

export const hora = (instante: string | Date) => horaMinuto.format(new Date(instante))
export const diaEHora = (instante: string) => {
  const data = new Date(instante)
  return (deOutroAno(diaIso.format(data)) ? diaAnoHora : diaHora).format(data)
}
export const dia = (data: string) => (deOutroAno(data) ? diaMesAno : diaMes).format(semHora(data))
export const diaComAno = (data: string) => diaMesAno.format(semHora(data))
export const diaPorExtenso = (data: string) => extenso.format(semHora(data))
export const dinheiro = (valor: number) => real.format(valor)

/** O datetime-local do formulário, na hora de quem usa, para o instante com fuso que a API espera. */
export const instante = (local: string) => new Date(local).toISOString()

/** O contrário: um instante no formato do datetime-local ("2026-12-17T14:00"), na hora de quem usa. */
export const paraCampo = (data: Date) => new Date(data.getTime() - data.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)

const diaIso = new Intl.DateTimeFormat('sv-SE', { timeZone: FUSO }) // o formato sueco é o do input type="date": 2026-12-18
/** O dia de hoje da empresa, para os limites dos campos de data: o mesmo dia que a API usa para validar. */
export const hojeNoCampo = () => diaIso.format(new Date())

/** Um campo de texto sem espaços nas pontas, ou null se ficou vazio: é como a API recebe o que é opcional. */
export const texto = (dados: FormData, campo: string) => String(dados.get(campo) ?? '').trim() || null

/**
 * O código exato abre o item direto. Vale também para o link inteiro do QR, que um leitor USB "digita" na busca. Um número
 * de série que só termina parecido com um código continua sendo uma busca.
 */
export function rotaDaBusca(busca: string): string | undefined {
  const numero = /^(?:\S+\/a\/)?PAT-?(\d{6})$/i.exec(busca)?.[1]
  return numero && `/a/PAT-${numero}`
}

export const NOME_DO_PAPEL: Record<Papel, string> = { GESTOR: 'Gestor', COLABORADOR: 'Colaborador' }

export const NOME_DO_STATUS: Record<StatusAtivo, string> = {
  DISPONIVEL: 'Disponível',
  EM_USO: 'Em uso',
  EM_MANUTENCAO: 'No conserto',
  BAIXADO: 'Baixado',
}
