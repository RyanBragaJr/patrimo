import type { ReactNode } from 'react'
import type { StatusAtivo } from '../api.ts'
import { NOME_DO_STATUS } from '../formato.ts'
import css from './Sinal.module.css'

export type Tom = 'livre' | 'marcado' | 'uso' | 'conserto' | 'fim' | 'atraso'

/** A situação com uma luz ao lado, como no painel de embarque. A luz repete o que o texto diz; nunca informa sozinha. */
export default function Sinal({ tom, children }: { tom: Tom; children: ReactNode }) {
  return <span className={`${css.sinal} ${css[tom]}`}>{children}</span>
}

const TOM_DO_STATUS: Record<StatusAtivo, Tom> = {
  DISPONIVEL: 'livre',
  EM_USO: 'uso',
  EM_MANUTENCAO: 'conserto',
  BAIXADO: 'fim',
}

export function SinalDoItem({ status }: { status: StatusAtivo }) {
  return <Sinal tom={TOM_DO_STATUS[status]}>{NOME_DO_STATUS[status]}</Sinal>
}
