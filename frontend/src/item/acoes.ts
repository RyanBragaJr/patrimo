import type { Ativo } from '../api.ts'

export type AcaoDoItem = 'reservar' | 'emprestar' | 'receber' | 'conserto' | 'fechar-conserto' | 'baixa' | 'editar'

/**
 * O que o gestor pode fazer com o item agora, na ordem dos botões: a primeira é a principal, a que ele mais faz nessa
 * situação. É a tabela de status do back-end vista pela tela; quem garante é a API, que recusa o resto com 409.
 */
export function acoesDoItem({ status, reservavel }: Pick<Ativo, 'status' | 'reservavel'>): AcaoDoItem[] {
  // O item de uso compartilhado só sai por reserva, e a reserva é para um horário: vale mesmo com ele fora agora
  const reservar: AcaoDoItem[] = reservavel ? ['reservar'] : []
  switch (status) {
    case 'DISPONIVEL':
      return [reservavel ? 'reservar' : 'emprestar', 'conserto', 'baixa', 'editar']
    case 'EM_USO':
      return ['receber', ...reservar, 'conserto', 'baixa', 'editar']
    case 'EM_MANUTENCAO':
      return ['fechar-conserto', ...reservar, 'editar'] // sem baixa: quem dá baixa aqui é o fechamento "sem conserto"
    case 'BAIXADO':
      return [] // a baixa é definitiva
  }
}
