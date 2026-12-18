import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { api, type Ativo, type Reserva } from '../api.ts'
import { instante, paraCampo, texto } from '../formato.ts'
import Campo from './Campo.tsx'
import EscolherPessoa from './EscolherPessoa.tsx'
import Formulario from './Formulario.tsx'
import css from './FormularioDeReserva.module.css'

// A sugestão: da próxima hora cheia até duas horas depois
function sugestao(): { inicio: string; fim: string } {
  const inicio = new Date()
  inicio.setMinutes(60, 0, 0)
  return { inicio: paraCampo(inicio), fim: paraCampo(new Date(inicio.getTime() + 2 * 3_600_000)) }
}

/**
 * Reservar, de onde for: na página do item ele já está escolhido, e o colaborador só reserva para si. Sem o item, a
 * lista mostra o que está livre no período; sem a pessoa, o gestor escolhe para quem é.
 */
export default function FormularioDeReserva({
  ativo,
  pessoaId,
  aoConcluir,
  aoCancelar,
}: {
  ativo?: Ativo
  pessoaId?: number
  aoConcluir: (reserva: Reserva) => void
  aoCancelar: () => void
}) {
  const [periodo, setPeriodo] = useState(sugestao)
  const { inicio, fim } = periodo
  const livres = useQuery({
    queryKey: ['disponiveis', inicio, fim],
    queryFn: () => api<Ativo[]>(`/api/ativos/disponiveis?${new URLSearchParams({ inicio: instante(inicio), fim: instante(fim) })}`),
    enabled: !ativo && inicio !== '' && fim > inicio,
  })

  return (
    <Formulario
      titulo={ativo ? `Reservar o ${ativo.codigo}` : 'Nova reserva'}
      acao="Confirmar reserva"
      fazendo="Reservando…"
      aoCancelar={aoCancelar}
      aoConcluir={aoConcluir}
      enviar={(dados) =>
        api<Reserva>('/api/reservas', {
          method: 'POST',
          json: {
            ativoId: ativo?.id ?? Number(texto(dados, 'ativoId')),
            pessoaId: pessoaId ?? Number(texto(dados, 'pessoaId')),
            inicio: instante(inicio),
            fim: instante(fim),
            observacao: texto(dados, 'observacao'),
          },
        })
      }
    >
      {(erros) => (
        <>
          {pessoaId === undefined && <EscolherPessoa erro={erros.pessoaId} />}
          <fieldset className={css.periodo}>
            <legend className="oculto">Período da reserva</legend>
            <Campo id="inicio" rotulo="Retirada" erro={erros.inicio}>
              {(ligacao) => (
                <input
                  {...ligacao}
                  type="datetime-local"
                  required
                  autoFocus={pessoaId !== undefined}
                  value={inicio}
                  onChange={(evento) => setPeriodo({ inicio: evento.target.value, fim })}
                />
              )}
            </Campo>
            <Campo id="fim" rotulo="Devolução" erro={erros.fim}>
              {(ligacao) => (
                <input
                  {...ligacao}
                  type="datetime-local"
                  required
                  value={fim}
                  onChange={(evento) => setPeriodo({ inicio, fim: evento.target.value })}
                />
              )}
            </Campo>
          </fieldset>
          {!ativo && (
            <Campo id="ativoId" rotulo="Item livre nesse período" erro={erros.ativoId ?? livres.error?.message}>
              {(ligacao) => (
                <select {...ligacao} required defaultValue="">
                  <option value="">
                    {livres.isLoading ? 'Procurando…' : livres.data?.length === 0 ? 'Nenhum item livre: mude o período' : 'Escolha o item'}
                  </option>
                  {livres.data?.map((item) => (
                    <option key={item.id} value={item.id}>
                      {`${item.codigo} · ${item.nome}`}
                    </option>
                  ))}
                </select>
              )}
            </Campo>
          )}
          <Campo id="observacao" rotulo="Observação (opcional)" erro={erros.observacao}>
            {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}
