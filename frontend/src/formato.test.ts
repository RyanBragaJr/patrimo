import { beforeEach, describe, expect, it, vi } from 'vitest'
import { dia, diaEHora, rotaDaBusca } from './formato.ts'

describe('o ano só aparece quando não é o atual', () => {
  // 23h30 de 31/12/2026 em São Paulo: em UTC já é 2027
  beforeEach(() => vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-12-31T23:30:00-03:00') }))

  it('num instante', () => {
    expect(diaEHora('2027-01-01T01:00:00Z')).toBe('31/12, 22:00')
    expect(diaEHora('2027-01-01T12:00:00Z')).toBe('01/01/2027, 09:00')
    expect(diaEHora('2024-01-15T13:20:00Z')).toBe('15/01/2024, 10:20')
  })

  it('numa data sem hora', () => {
    expect(dia('2026-01-01')).toBe('01/01')
    expect(dia('2027-01-01')).toBe('01/01/2027')
  })
})

describe('rotaDaBusca', () => {
  it.each([
    ['o código de barras', 'PAT-000123'],
    ['o código digitado sem o traço e em minúsculas', 'pat000123'],
    ['o link inteiro do QR, que o leitor USB digita', 'https://patrimo.empresa.com/a/PAT-000123'],
  ])('%s abre o item', (_, busca) => {
    expect(rotaDaBusca(busca)).toBe('/a/PAT-000123')
  })

  it.each(['notebook', 'PAT-12', 'PAT-0001234', 'SN-PAT-000123', 'ABC1D23', ''])('"%s" continua sendo uma busca', (busca) => {
    expect(rotaDaBusca(busca)).toBeUndefined()
  })
})
