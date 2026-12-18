import { useRef, useState } from 'react'
import { api, ErroDaApi } from '../api.ts'
import Campo from '../componentes/Campo.tsx'
import Formulario from '../componentes/Formulario.tsx'
import { NOME_DO_PAPEL } from '../formato.ts'
import { useEuLogado } from '../sessao.ts'
import { useTitulo } from '../titulo.ts'
import css from './MinhaConta.module.css'

const MINIMO = 15 // o mesmo do back-end (usuario/Senha.java)

/** Quem entrou e a troca da própria senha: é aqui que a senha temporária do gestor vira a da pessoa. */
export default function MinhaConta() {
  useTitulo('Minha conta')
  const eu = useEuLogado()
  const [trocas, setTrocas] = useState(0)
  const aviso = useRef<HTMLParagraphElement>(null)

  return (
    <div className={css.tela}>
      <h1 className="titulo-pagina">Minha conta</h1>
      <dl className={css.dados}>
        <div>
          <dt className="rotulo">Nome</dt>
          <dd>{eu.nome}</dd>
        </div>
        <div>
          <dt className="rotulo">E-mail</dt>
          <dd>{eu.email}</dd>
        </div>
        <div>
          <dt className="rotulo">Papel</dt>
          <dd>{NOME_DO_PAPEL[eu.papel]}</dd>
        </div>
      </dl>
      <p ref={aviso} tabIndex={-1} role="status" className={css.aviso}>
        {trocas > 0 && 'Senha trocada. Na próxima vez, entre com a nova.'}
      </p>
      {/* A chave limpa os campos depois de cada troca */}
      <Formulario
        key={trocas}
        titulo="Trocar a senha"
        acao="Trocar a senha"
        fazendo="Trocando…"
        aoConcluir={() => {
          setTrocas(trocas + 1)
          aviso.current?.focus()
        }}
        enviar={async (dados) => {
          // Sem tirar os espaços das pontas: numa senha, eles contam
          const [senhaAtual, novaSenha, repetida] = ['senhaAtual', 'novaSenha', 'repetida'].map((campo) => String(dados.get(campo)))
          if (novaSenha !== repetida) throw new ErroDaApi(400, 'Confira a senha nova.', { repetida: 'As duas senhas novas estão diferentes.' })
          return api<void>('/api/eu/senha', { method: 'PUT', json: { senhaAtual, novaSenha } })
        }}
      >
        {(erros) => (
          <>
            {/* Para o gerenciador de senhas saber de qual conta é a senha nova */}
            <input type="text" name="email" autoComplete="username" defaultValue={eu.email} hidden readOnly />
            <Campo id="senhaAtual" rotulo="Senha atual" erro={erros.senhaAtual}>
              {(ligacao) => <input {...ligacao} type="password" autoComplete="current-password" required />}
            </Campo>
            <Campo id="novaSenha" rotulo={`Senha nova (pelo menos ${MINIMO} caracteres)`} erro={erros.novaSenha}>
              {(ligacao) => <input {...ligacao} type="password" autoComplete="new-password" required minLength={MINIMO} />}
            </Campo>
            <Campo id="repetida" rotulo="Repita a senha nova" erro={erros.repetida}>
              {(ligacao) => <input {...ligacao} type="password" autoComplete="new-password" required />}
            </Campo>
            <p>Uma frase funciona bem: é longa, fácil de lembrar e difícil de adivinhar.</p>
          </>
        )}
      </Formulario>
    </div>
  )
}
