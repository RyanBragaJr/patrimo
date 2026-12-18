import { describe, expect, it } from 'vitest'
import { acoesDoItem } from './acoes.ts'

describe('acoesDoItem', () => {
  it.each([
    ['DISPONIVEL', true, ['reservar', 'conserto', 'baixa', 'editar']],
    ['DISPONIVEL', false, ['emprestar', 'conserto', 'baixa', 'editar']],
    ['EM_USO', true, ['receber', 'reservar', 'conserto', 'baixa', 'editar']],
    ['EM_USO', false, ['receber', 'conserto', 'baixa', 'editar']],
    ['EM_MANUTENCAO', true, ['fechar-conserto', 'reservar', 'editar']],
    ['EM_MANUTENCAO', false, ['fechar-conserto', 'editar']],
    ['BAIXADO', true, []],
    ['BAIXADO', false, []],
  ] as const)('%s, reservável: %s', (status, reservavel, esperadas) => {
    expect(acoesDoItem({ status, reservavel })).toEqual(esperadas)
  })
})
