import { api, tudo, type Emprestimo, type Pagina, type Pessoa, type Reserva } from '../api.ts'
import { dia, diaEHora } from '../formato.ts'

/** Com quem o item está, e o registro (empréstimo ou reserva) em que a devolução dele entra. */
export type ComQuem = { caminho: string; pessoa: Pessoa; volta: string; atrasado: boolean }

export async function comQuemEsta(ativoId: number): Promise<ComQuem | null> {
  const emprestimos = await api<Pagina<Emprestimo>>(`/api/emprestimos?abertos=true&ativoId=${ativoId}`)
  const emprestimo = emprestimos.content.at(0)
  if (emprestimo)
    return {
      caminho: `/api/emprestimos/${emprestimo.id}`,
      pessoa: emprestimo.pessoa,
      volta: emprestimo.devolucaoPrevista ? dia(emprestimo.devolucaoPrevista) : 'Sem data marcada',
      atrasado: emprestimo.atrasado,
    }
  // As ativas incluem as marcadas para depois e as que ninguém retirou: a que está com o item é a única já retirada
  const reserva = (await tudo<Reserva>(`/api/reservas?ativas=true&ativoId=${ativoId}`)).find((r) => r.retiradaEm)
  return reserva
    ? { caminho: `/api/reservas/${reserva.id}`, pessoa: reserva.pessoa, volta: diaEHora(reserva.fim), atrasado: reserva.atrasada }
    : null
}
