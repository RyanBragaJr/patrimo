import { useState } from 'react'
import { api, ErroDaApi, type Ativo, type Emprestimo, type Manutencao } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import EscolherPessoa from '../componentes/EscolherPessoa.tsx'
import Formulario from '../componentes/Formulario.tsx'
import { hojeNoCampo, texto } from '../formato.ts'
import type { ComQuem } from './comQuemEsta.ts'
import css from './Formularios.module.css'

// As ações do gestor na página do item. Cada formulário abre no lugar dos botões e devolve a frase do que aconteceu.
type Props = { ativo: Ativo; aoConcluir: (mensagem: string) => void; aoCancelar: () => void }

/**
 * O registro de quando o formulário abriu. Se outra pessoa o encerrar enquanto isso, a API recusa, em vez de esta tela
 * encerrar o registro seguinte (a devolução da Ana entrando no empréstimo do Bruno).
 */
function useDeQuandoAbriu<T>(registro?: T | null) {
  const [deQuandoAbriu, guardar] = useState(registro)
  if (!deQuandoAbriu && registro) guardar(registro) // o formulário abriu antes de o registro carregar
  return deQuandoAbriu
}

export function Emprestar({ ativo, aoConcluir, aoCancelar }: Props) {
  return (
    <Formulario
      titulo={`Emprestar o ${ativo.codigo}`}
      acao="Confirmar empréstimo"
      fazendo="Emprestando…"
      aoCancelar={aoCancelar}
      enviar={(dados) =>
        api<Emprestimo>('/api/emprestimos', {
          method: 'POST',
          json: {
            ativoId: ativo.id,
            pessoaId: Number(texto(dados, 'pessoaId')),
            devolucaoPrevista: texto(dados, 'devolucaoPrevista'),
            observacao: texto(dados, 'observacao'),
          },
        })
      }
      aoConcluir={(emprestimo) => aoConcluir(`Emprestado para ${emprestimo.pessoa.nome}.`)}
    >
      {(erros) => (
        <>
          <EscolherPessoa erro={erros.pessoaId} />
          <Campo id="devolucaoPrevista" rotulo="Volta em (opcional)" erro={erros.devolucaoPrevista}>
            {(ligacao) => <input {...ligacao} type="date" min={hojeNoCampo()} />}
          </Campo>
          <Campo id="observacao" rotulo="Observação (opcional)" erro={erros.observacao}>
            {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}

export function Receber({ ativo, comQuem, aoConcluir, aoCancelar }: Props & { comQuem?: ComQuem | null }) {
  const aberto = useDeQuandoAbriu(comQuem)
  return (
    <Formulario
      titulo={`Devolução do ${ativo.codigo}${aberto ? `, com ${aberto.pessoa.nome}` : ''}`}
      acao="Registrar devolução"
      fazendo="Registrando…"
      aoCancelar={aoCancelar}
      aoConcluir={() => aoConcluir('Devolução registrada: o item está disponível.')}
      enviar={async (dados) => {
        if (!aberto) throw new ErroDaApi(404, 'Não achei com quem este item está. Recarregue a página.')
        return api(`${aberto.caminho}/devolucao`, { method: 'POST', json: { observacao: texto(dados, 'observacao') } })
      }}
    >
      {(erros) => (
        <Campo id="observacao" rotulo="Como ele voltou (opcional)" erro={erros.observacao}>
          {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} autoFocus />}
        </Campo>
      )}
    </Formulario>
  )
}

export function MandarParaConserto({ ativo, aoConcluir, aoCancelar }: Props) {
  return (
    <Formulario
      titulo={`Conserto do ${ativo.codigo}`}
      acao="Registrar conserto"
      fazendo="Registrando…"
      aoCancelar={aoCancelar}
      aoConcluir={() => aoConcluir('O item está no conserto.')}
      enviar={(dados) =>
        api<Manutencao>('/api/manutencoes', {
          method: 'POST',
          json: { ativoId: ativo.id, problema: texto(dados, 'problema'), fornecedor: texto(dados, 'fornecedor') },
        })
      }
    >
      {(erros) => (
        <>
          {ativo.status === 'EM_USO' && <p>Ele está com alguém: ao ir para o conserto, o empréstimo ou a reserva de agora é encerrado.</p>}
          <Campo id="problema" rotulo="Problema" erro={erros.problema}>
            {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} required autoFocus />}
          </Campo>
          <Campo id="fornecedor" rotulo="Quem vai consertar (opcional)" erro={erros.fornecedor}>
            {(ligacao) => <input {...ligacao} maxLength={120} />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}

export function FecharConserto({ ativo, conserto, aoConcluir, aoCancelar }: Props & { conserto?: Manutencao | null }) {
  const aberto = useDeQuandoAbriu(conserto)
  return (
    <Formulario
      titulo={`Fechar o conserto do ${ativo.codigo}`}
      acao="Fechar o conserto"
      fazendo="Fechando…"
      aoCancelar={aoCancelar}
      enviar={async (dados) => {
        if (!aberto) throw new ErroDaApi(404, 'Não achei o conserto aberto deste item. Recarregue a página.')
        const custo = texto(dados, 'custo')
        return api<Manutencao>(`/api/manutencoes/${aberto.id}/fechamento`, {
          method: 'POST',
          json: { resultado: texto(dados, 'resultado'), custo: custo === null ? null : Number(custo) },
        })
      }}
      aoConcluir={(fechado) =>
        aoConcluir(fechado.resultado === 'CONSERTADO' ? 'Conserto fechado: o item está disponível.' : 'Sem conserto: o item recebeu baixa.')
      }
    >
      {(erros) => (
        <>
          <fieldset className={css.resultado}>
            <legend>Como terminou</legend>
            <label>
              <input type="radio" name="resultado" value="CONSERTADO" required autoFocus /> Consertado: volta a ficar disponível
            </label>
            <label>
              <input type="radio" name="resultado" value="SEM_CONSERTO" /> Sem conserto: recebe baixa, e a baixa não tem volta
            </label>
            {erros.resultado && <p className="erro">{erros.resultado}</p>}
          </fieldset>
          <Campo id="custo" rotulo="Custo em R$ (opcional)" erro={erros.custo}>
            {(ligacao) => <input {...ligacao} type="number" min={0} step="0.01" inputMode="decimal" />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}

export function DarBaixa({ ativo, aoConcluir, aoCancelar }: Props) {
  return (
    <Formulario
      titulo={`Baixa do ${ativo.codigo}`}
      acao="Confirmar baixa"
      fazendo="Dando baixa…"
      aoCancelar={aoCancelar}
      aoConcluir={() => aoConcluir('Baixa registrada: o item saiu do patrimônio.')}
      enviar={(dados) =>
        api<Ativo>(`/api/ativos/${ativo.id}/baixa`, {
          method: 'POST',
          json: { motivo: texto(dados, 'motivo'), observacao: texto(dados, 'observacao') },
        })
      }
    >
      {(erros) => (
        <>
          <p>
            A baixa não tem volta: o item sai do patrimônio e as reservas marcadas são canceladas.
            {ativo.status === 'EM_USO' && ' Ele está com alguém, e o empréstimo ou a reserva de agora é encerrado.'}
          </p>
          <Campo id="motivo" rotulo="Motivo" erro={erros.motivo}>
            {(ligacao) => (
              <select {...ligacao} required defaultValue="" autoFocus>
                <option value="">Escolha o motivo</option>
                <option value="VENDA">Venda</option>
                <option value="DESCARTE">Descarte</option>
                <option value="PERDA">Perda</option>
                <option value="ROUBO">Roubo</option>
              </select>
            )}
          </Campo>
          <Campo id="observacao" rotulo="Observação (opcional)" erro={erros.observacao}>
            {(ligacao) => <textarea {...ligacao} rows={2} maxLength={500} />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}
