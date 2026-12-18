import { useQuery } from '@tanstack/react-query'
import { tudo, type Pessoa } from '../api.ts'
import Campo from './Campo.tsx'

// shortcut: um select com todas as pessoas, que o navegador já filtra ao digitar; com mais de algumas centenas, vira uma busca
export default function EscolherPessoa({ erro }: { erro?: string }) {
  const pessoas = useQuery({ queryKey: ['todas-as-pessoas'], queryFn: () => tudo<Pessoa>('/api/pessoas') })
  return (
    <Campo id="pessoaId" rotulo="Pessoa" erro={erro ?? pessoas.error?.message}>
      {(ligacao) => (
        <select {...ligacao} required defaultValue="" autoFocus>
          <option value="">{pessoas.isPending ? 'Carregando as pessoas…' : 'Escolha a pessoa'}</option>
          {pessoas.data?.map((pessoa) => (
            <option key={pessoa.id} value={pessoa.id}>
              {pessoa.setor ? `${pessoa.nome} (${pessoa.setor})` : pessoa.nome}
            </option>
          ))}
        </select>
      )}
    </Campo>
  )
}
