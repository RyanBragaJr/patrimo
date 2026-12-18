import { describe, expect, it } from 'vitest'
import { duracao, situacao, type Horarios } from './situacao.ts'

// Os horários em -03:00, o fuso de São Paulo; o "hoje" destes testes é 17/12/2026
const as = (hhmm: string, dia = '2026-12-17') => new Date(`${dia}T${hhmm}:00-03:00`)
const marcadaAs = (hhmm: string, dia = '2026-12-17'): Horarios => ({ previsto: as(hhmm, dia).toISOString(), prazo: null, feitoEm: null })
const comPrazo = (dia: string): Horarios => ({ previsto: null, prazo: dia, feitoEm: null })

describe('situacao', () => {
  it('o que já foi registrado está concluído, mesmo com atraso', () => {
    expect(situacao({ ...marcadaAs('09:00'), feitoEm: as('09:40').toISOString() }, as('14:00'))).toEqual({ tipo: 'concluida' })
  })

  it('a linha das 14:00 é "Agora" das 13:45 às 14:15', () => {
    expect(situacao(marcadaAs('14:00'), as('13:44'))).toEqual({ tipo: 'no-horario' })
    expect(situacao(marcadaAs('14:00'), as('13:45'))).toEqual({ tipo: 'agora' })
    expect(situacao(marcadaAs('14:00'), as('14:15'))).toEqual({ tipo: 'agora' })
  })

  it('depois da tolerância está atrasada, contando desde a hora marcada', () => {
    expect(situacao(marcadaAs('14:00'), as('14:16'))).toEqual({ tipo: 'atrasada', ha: '16 min' })
    expect(situacao(marcadaAs('14:00'), as('17:32'))).toEqual({ tipo: 'atrasada', ha: '3 h 32' })
    expect(situacao(marcadaAs('14:00', '2026-12-15'), as('14:20'))).toEqual({ tipo: 'atrasada', ha: '2 dias' })
  })

  it('o empréstimo que só tem dia vale até o fim do prazo, sem "Agora" nem tolerância', () => {
    expect(situacao(comPrazo('2026-12-17'), as('23:59'))).toEqual({ tipo: 'no-horario' })
    expect(situacao(comPrazo('2026-12-16'), as('00:10'))).toEqual({ tipo: 'atrasada', ha: '10 min' })
    expect(situacao(comPrazo('2026-12-16'), as('10:00'))).toEqual({ tipo: 'atrasada', ha: '10 h 00' })
  })
})

describe('duracao', () => {
  it.each([
    [0.5, '0 min'],
    [59, '59 min'],
    [60, '1 h 00'],
    [212, '3 h 32'],
    [1439, '23 h 59'],
    [1440, '1 dia'],
    [2880, '2 dias'],
  ])('%s min é "%s"', (minutos, texto) => {
    expect(duracao(minutos)).toBe(texto)
  })
})
