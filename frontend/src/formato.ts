import type { StatusAtivo } from './api.ts'

// O mesmo fuso do relogio() do back-end: "hoje" é o dia de São Paulo, esteja o navegador onde estiver
const FUSO = 'America/Sao_Paulo'

const horaMinuto = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, hour: '2-digit', minute: '2-digit' })
const diaHora = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
// As datas sem hora (LocalDate) chegam como "2026-12-17": lidas em UTC, para o dia não andar com o fuso
const diaMes = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: '2-digit', month: '2-digit' })
const diaMesAno = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: '2-digit', month: '2-digit', year: 'numeric' })
const extenso = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', weekday: 'long', day: 'numeric', month: 'long' })
const real = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

const semHora = (data: string) => new Date(`${data}T00:00:00Z`)

export const hora = (instante: string | Date) => horaMinuto.format(new Date(instante))
export const diaEHora = (instante: string) => diaHora.format(new Date(instante))
export const dia = (data: string) => diaMes.format(semHora(data))
export const diaComAno = (data: string) => diaMesAno.format(semHora(data))
export const diaPorExtenso = (data: string) => extenso.format(semHora(data))
export const dinheiro = (valor: number) => real.format(valor)

/** O datetime-local do formulário, na hora de quem usa, para o instante com fuso que a API espera. */
export const instante = (local: string) => new Date(local).toISOString()

/** O contrário: um instante no formato do datetime-local ("2026-12-17T14:00"), na hora de quem usa. */
export const paraCampo = (data: Date) => new Date(data.getTime() - data.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)

export const NOME_DO_STATUS: Record<StatusAtivo, string> = {
  DISPONIVEL: 'Disponível',
  EM_USO: 'Em uso',
  EM_MANUTENCAO: 'No conserto',
  BAIXADO: 'Baixado',
}
