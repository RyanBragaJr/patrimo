import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import { Fragment, useState } from 'react'
import { api, tudo, type Eu, type Pagina, type Papel, type Pessoa, type SenhaTemporaria } from '../api.ts'
import Aviso from '../componentes/Aviso.tsx'
import Busca from '../componentes/Busca.tsx'
import Campo from '../componentes/Campo.tsx'
import Desatualizada from '../componentes/Desatualizada.tsx'
import DoisToques from '../componentes/DoisToques.tsx'
import Formulario from '../componentes/Formulario.tsx'
import Tabela from '../componentes/Tabela.tsx'
import { useFiltros } from '../filtros.ts'
import { NOME_DO_PAPEL, texto } from '../formato.ts'
import { useTitulo } from '../titulo.ts'
import { useRegistro } from '../useRegistro.ts'
import lista from './Lista.module.css'
import css from './Pessoas.module.css'

/** Quem usa os itens e quem entra no Patrimo: são duas coisas, porque nem toda pessoa do cadastro precisa de login. */
export default function Pessoas() {
  useTitulo('Pessoas')
  const { ler, pagina, filtrar } = useFiltros()
  const busca = ler('busca')
  const { avisar, aviso } = useRegistro()
  const [aberta, setAberta] = useState<number | 'nova'>() // uma ficha por vez: os campos têm o mesmo id nas duas
  const [desistiu, setDesistiu] = useState(false) // depois de "Cancelar", o foco volta para "Cadastrar pessoa"

  const consulta = new URLSearchParams({ page: String(pagina), size: '20' })
  if (busca) consulta.set('busca', busca)
  const pessoas = useQuery({
    queryKey: ['pessoas', consulta.toString()],
    queryFn: () => api<Pagina<Pessoa>>(`/api/pessoas?${consulta}`),
    placeholderData: keepPreviousData,
  })
  const usuarios = useQuery({ queryKey: ['usuarios'], queryFn: () => tudo<Eu>('/api/usuarios') })
  const total = pessoas.data?.page.totalElements

  /** Só fecha a ficha que foi salva: durante o envio, a de outra pessoa pode ter sido aberta. */
  const fechar = (pessoa: Pessoa) => setAberta((atual) => (atual === pessoa.id ? undefined : atual))

  function acessoDe(pessoa: Pessoa): string {
    if (!usuarios.data) return usuarios.isError ? 'Não carregou' : 'Carregando…'
    const usuario = usuarios.data.find((u) => u.pessoaId === pessoa.id)
    if (!usuario) return 'Sem login'
    return usuario.ativo ? NOME_DO_PAPEL[usuario.papel] : 'Desativado'
  }

  return (
    <div>
      <header className={lista.cabecalho}>
        <h1 className="titulo-pagina">Pessoas</h1>
        {total !== undefined && <p className={lista.total} role="status">{total === 1 ? '1 pessoa' : `${total} pessoas`}</p>}
        {aberta !== 'nova' && (
          <button type="button" className="botao botao-principal" autoFocus={desistiu} onClick={() => setAberta('nova')}>
            Cadastrar pessoa
          </button>
        )}
      </header>

      {aberta === 'nova' && (
        <div className={lista.aberto}>
          <DadosDaPessoa
            aoConcluir={(criada) => {
              // A lista passa a mostrar só quem entrou, com a ficha aberta: o próximo passo é dar o acesso
              filtrar({ busca: criada.email })
              setAberta(criada.id)
              avisar(`${criada.nome} está no cadastro. Se for usar o Patrimo, dê o acesso na ficha abaixo.`)
            }}
            aoCancelar={() => {
              setAberta(undefined)
              setDesistiu(true)
            }}
          />
        </div>
      )}

      <Busca rotulo="Buscar pessoas" campo="Nome ou e-mail" />
      <Aviso {...aviso} />
      <Desatualizada consulta={usuarios} aviso="Os acessos podem estar desatualizados." />

      <Tabela
        consulta={pessoas}
        legenda="Pessoas"
        colunas={['Pessoa', 'Setor', 'Acesso', 'Ficha']}
        vazia="Ninguém com essa busca."
        linha={(pessoa) => (
          <Fragment key={pessoa.id}>
            <tr>
              <td>
                {pessoa.nome}
                <small>{pessoa.email}</small>
              </td>
              <td>{pessoa.setor ?? 'Não informado'}</td>
              <td>{acessoDe(pessoa)}</td>
              <td>
                <button
                  type="button"
                  className="botao"
                  aria-expanded={aberta === pessoa.id}
                  onClick={() => setAberta(aberta === pessoa.id ? undefined : pessoa.id)}
                >
                  {aberta === pessoa.id ? 'Fechar' : 'Editar'} <span className="oculto">a ficha de {pessoa.nome}</span>
                </button>
              </td>
            </tr>
            {aberta === pessoa.id && (
              <tr>
                <td colSpan={4}>
                  <div className={css.ficha}>
                    <DadosDaPessoa
                      pessoa={pessoa}
                      aoConcluir={(salva) => {
                        fechar(pessoa)
                        avisar(`Dados de ${salva.nome} salvos.`)
                      }}
                    />
                    {usuarios.data ? (
                      <Acesso
                        pessoa={pessoa}
                        usuario={usuarios.data.find((u) => u.pessoaId === pessoa.id)}
                        aoSalvar={() => {
                          fechar(pessoa)
                          avisar(`Acesso de ${pessoa.nome} salvo.`)
                        }}
                      />
                    ) : (
                      <p role={usuarios.isError ? 'alert' : 'status'}>{usuarios.error?.message ?? 'Carregando o acesso…'}</p>
                    )}
                  </div>
                </td>
              </tr>
            )}
          </Fragment>
        )}
      />
    </div>
  )
}

function DadosDaPessoa({
  pessoa,
  aoConcluir,
  aoCancelar,
}: {
  pessoa?: Pessoa
  aoConcluir: (pessoa: Pessoa) => void
  aoCancelar?: () => void
}) {
  return (
    <Formulario
      titulo={pessoa ? 'Dados' : 'Cadastrar pessoa'}
      acao={pessoa ? 'Salvar dados' : 'Cadastrar'}
      fazendo={pessoa ? 'Salvando…' : 'Cadastrando…'}
      aoConcluir={aoConcluir}
      aoCancelar={aoCancelar}
      enviar={(dados) =>
        api<Pessoa>(pessoa ? `/api/pessoas/${pessoa.id}` : '/api/pessoas', {
          method: pessoa ? 'PUT' : 'POST',
          json: { nome: texto(dados, 'nome'), email: texto(dados, 'email'), setor: texto(dados, 'setor') },
        })
      }
    >
      {(erros) => (
        <>
          <Campo id="nome" rotulo="Nome" erro={erros.nome}>
            {(ligacao) => <input {...ligacao} required maxLength={120} autoFocus={!pessoa} defaultValue={pessoa?.nome} />}
          </Campo>
          <Campo id="email" rotulo="E-mail" erro={erros.email}>
            {(ligacao) => <input {...ligacao} type="email" required maxLength={160} defaultValue={pessoa?.email} />}
          </Campo>
          <Campo id="setor" rotulo="Setor (opcional)" erro={erros.setor}>
            {(ligacao) => <input {...ligacao} maxLength={60} defaultValue={pessoa?.setor ?? ''} />}
          </Campo>
        </>
      )}
    </Formulario>
  )
}

// Fora do componente: a mesma função a cada render, então o foco só vai para a senha quando ela aparece
const focar = (elemento: HTMLElement | null) => elemento?.focus()

function Acesso({ pessoa, usuario, aoSalvar }: { pessoa: Pessoa; usuario?: Eu; aoSalvar: () => void }) {
  // Só aqui, e só até a ficha fechar: a API não mostra a senha de novo, e ela não entra no cache das consultas
  const [senha, setSenha] = useState<string>()
  const novaSenha = useMutation({
    mutationFn: () => api<SenhaTemporaria>(`/api/usuarios/${pessoa.id}/senha`, { method: 'POST' }),
    onSuccess: (resposta) => setSenha(resposta.senhaTemporaria),
  })

  if (senha)
    return (
      <div className={css.senha} tabIndex={-1} ref={focar}>
        <h2 className="titulo-secao">Senha temporária</h2>
        <p className={css.valorDaSenha}>{senha}</p>
        <p>Ela só aparece agora. Entregue para {pessoa.nome}, que troca a senha em "Minha conta" depois de entrar.</p>
        <Copiar texto={senha} />
      </div>
    )

  const papel = (erro?: string) => (
    <Campo id="papel" rotulo="Papel" erro={erro}>
      {(ligacao) => (
        <select {...ligacao} required defaultValue={usuario?.papel ?? 'COLABORADOR'}>
          {(Object.keys(NOME_DO_PAPEL) as Papel[]).map((p) => (
            <option key={p} value={p}>
              {NOME_DO_PAPEL[p]}
            </option>
          ))}
        </select>
      )}
    </Campo>
  )

  if (!usuario)
    return (
      <Formulario
        titulo="Acesso ao Patrimo"
        acao="Dar acesso"
        fazendo="Criando o acesso…"
        enviar={(dados) =>
          api<SenhaTemporaria>('/api/usuarios', { method: 'POST', json: { pessoaId: pessoa.id, papel: texto(dados, 'papel') } })
        }
        aoConcluir={(resposta) => setSenha(resposta.senhaTemporaria)}
      >
        {(erros) => papel(erros.papel)}
      </Formulario>
    )
  return (
    <div className={css.acesso}>
      <Formulario
        titulo="Acesso ao Patrimo"
        acao="Salvar acesso"
        fazendo="Salvando…"
        aoConcluir={aoSalvar}
        enviar={(dados) =>
          api<Eu>(`/api/usuarios/${pessoa.id}`, {
            method: 'PUT',
            json: { papel: texto(dados, 'papel'), ativo: dados.get('ativo') === 'on' },
          })
        }
      >
        {(erros) => (
          <>
            {papel(erros.papel)}
            <label className={css.marcar}>
              <input type="checkbox" name="ativo" defaultChecked={usuario.ativo} /> Pode entrar
            </label>
          </>
        )}
      </Formulario>
      <DoisToques
        acao="Gerar senha nova"
        alvo={`para ${pessoa.nome}`}
        confirmar="Trocar a senha de agora"
        fazendo="Gerando…"
        pendente={novaSenha.isPending}
        aoConfirmar={() => novaSenha.mutate()}
      />
      {novaSenha.isError && (
        <p role="alert" className="erro">
          {novaSenha.error.message}
        </p>
      )}
    </div>
  )
}

function Copiar({ texto: conteudo }: { texto: string }) {
  const [resultado, setResultado] = useState('')
  // O navegador só libera a área de transferência em HTTPS ou no localhost: fora disso, a senha se copia à mão
  if (!navigator.clipboard) return null
  const copiar = () =>
    navigator.clipboard.writeText(conteudo).then(
      () => setResultado('Senha copiada.'),
      () => setResultado('Não deu para copiar: selecione a senha e copie à mão.'),
    )
  return (
    <div className={css.copiar}>
      <button type="button" className="botao" onClick={copiar}>
        Copiar a senha
      </button>
      <p role="status">{resultado}</p>
    </div>
  )
}
