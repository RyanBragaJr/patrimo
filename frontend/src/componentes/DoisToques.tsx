import { useState } from 'react'
import css from './DoisToques.module.css'

/**
 * Uma ação que não tem volta fácil, em dois toques: no celular, um toque errado não cancela a reserva de ninguém.
 * O alvo ("a reserva do PAT-000005") vai só para o leitor de tela, que ouve o botão fora da linha da tabela.
 */
export default function DoisToques({
  acao,
  alvo,
  confirmar,
  fazendo,
  pendente,
  aoConfirmar,
}: {
  acao: string
  alvo: string
  confirmar: string
  fazendo: string
  pendente: boolean
  aoConfirmar: () => void
}) {
  const [confirmando, setConfirmando] = useState(false)
  const [desistiu, setDesistiu] = useState(false) // depois de "Manter", o foco volta para o primeiro botão

  if (!confirmando)
    return (
      <button type="button" className="botao" autoFocus={desistiu} onClick={() => setConfirmando(true)}>
        {acao} <span className="oculto">{alvo}</span>
      </button>
    )
  return (
    <div className={css.confirmar}>
      <button type="button" className="botao botao-principal" autoFocus aria-disabled={pendente} onClick={() => !pendente && aoConfirmar()}>
        {pendente ? fazendo : confirmar}
        <span className="oculto">: {alvo}</span>
      </button>
      <button
        type="button"
        className="botao"
        onClick={() => {
          setConfirmando(false)
          setDesistiu(true)
        }}
      >
        Manter
      </button>
    </div>
  )
}
