import type { Movimento } from '../api.ts'

/** O que a linha do painel mostra na coluna Situação. */
export type Situacao =
  | { tipo: 'concluida' } // a saída ou a devolução já foi registrada
  | { tipo: 'agora' } // está na janela do horário marcado
  | { tipo: 'no-horario' } // ainda não chegou a hora (ou o fim do dia do prazo)
  | { tipo: 'atrasada'; ha: string } // passou do horário; ha = "25 min", "3 h 32", "2 dias"

export type Horarios = Pick<Movimento, 'previsto' | 'prazo' | 'feitoEm'>

// Escolhas do Ryan em 17/12/2026
export const JANELA_AGORA_MIN = 15 // a linha das 14:00 é "Agora" das 13:45 às 14:15...
export const TOLERANCIA_MIN = 15 // ...e atrasa depois das 14:15

/**
 * O horário que vale para a linha: a hora marcada (previsto) ou, no empréstimo que só tem dia (prazo), o fim
 * daquele dia, porque a API considera o empréstimo atrasado a partir do dia seguinte ao prazo.
 * shortcut: São Paulo está em -03:00 o ano todo desde 2019; se o horário de verão voltar, calcular o fuso pelo Intl.
 */
export function horarioDaLinha(m: Horarios): Date {
  if (m.previsto) return new Date(m.previsto)
  if (m.prazo) {
    const seguinte = new Date(`${m.prazo}T00:00:00Z`)
    seguinte.setUTCDate(seguinte.getUTCDate() + 1)
    return new Date(`${seguinte.toISOString().slice(0, 10)}T00:00:00-03:00`)
  }
  return new Date(m.feitoEm ?? 0) // voltou hoje um item que não tinha prazo: a linha já está concluída
}

/** Há quanto tempo, como o Ryan escolheu: minutos até 1 hora, depois horas e minutos, e dias a partir de 24 horas. */
export function duracao(minutos: number): string {
  const inteiros = Math.floor(minutos)
  if (inteiros < 60) return `${inteiros} min`
  if (inteiros < 24 * 60) return `${Math.floor(inteiros / 60)} h ${String(inteiros % 60).padStart(2, '0')}`
  const dias = Math.floor(inteiros / (24 * 60))
  return dias === 1 ? '1 dia' : `${dias} dias`
}

/**
 * A situação de uma linha do painel no instante `agora`. A ordem das perguntas importa:
 * 1. o que já foi registrado está concluído, mesmo que tenha sido com atraso;
 * 2. com hora marcada, atrasa depois da tolerância, e o `ha` conta desde a hora marcada; o empréstimo que só tem dia
 *    não tem tolerância nem "Agora": a API já o considera atrasado no primeiro minuto do dia seguinte ao prazo;
 * 3. perto da hora marcada é "Agora"; antes disso, está no horário.
 */
export function situacao(m: Horarios, agora: Date): Situacao {
  if (m.feitoEm) return { tipo: 'concluida' }

  const minutos = (agora.getTime() - horarioDaLinha(m).getTime()) / 60_000 // negativo: a hora ainda não chegou
  const atrasou = m.previsto ? minutos > TOLERANCIA_MIN : minutos >= 0
  if (atrasou) return { tipo: 'atrasada', ha: duracao(minutos) }
  if (m.previsto && minutos >= -JANELA_AGORA_MIN) return { tipo: 'agora' }
  return { tipo: 'no-horario' }
}
