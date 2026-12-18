import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { api, type Ativo } from '../api.ts'
import DoisToques from '../componentes/DoisToques.tsx'
import css from './Excluir.module.css'

/** Apaga um cadastro feito por engano. Se o item já tem histórico, a API recusa e sugere a baixa. */
export default function Excluir({ ativo }: { ativo: Ativo }) {
  const navegar = useNavigate()
  const exclusao = useMutation({
    mutationFn: () => api<void>(`/api/ativos/${ativo.id}`, { method: 'DELETE' }),
    // O replace tira do "Voltar" a página de um item que não existe mais. O acervo busca a lista de novo ao abrir.
    onSuccess: () => navegar('/acervo', { replace: true, state: { aviso: `${ativo.codigo} excluído.` } }),
  })

  return (
    <section className={css.excluir} aria-labelledby="titulo-excluir">
      <h2 id="titulo-excluir" className="titulo-secao">
        Cadastro feito por engano?
      </h2>
      <p>Só dá para excluir um item que nunca foi emprestado, reservado ou consertado. Os outros recebem baixa.</p>
      {exclusao.isError && (
        <p role="alert" className="erro">
          {exclusao.error.message}
        </p>
      )}
      <DoisToques
        acao="Excluir"
        alvo={`o ${ativo.codigo}`}
        confirmar="Confirmar exclusão"
        fazendo="Excluindo…"
        pendente={exclusao.isPending}
        aoConfirmar={() => exclusao.mutate()}
      />
    </section>
  )
}
