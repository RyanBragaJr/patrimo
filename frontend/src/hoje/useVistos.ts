import { useState } from 'react'

const CHAVE = 'patrimo:vistos'

function lerVistos(): Set<string> {
  try {
    return new Set(JSON.parse(localStorage.getItem(CHAVE) ?? '[]') as string[])
  } catch {
    return new Set()
  }
}

/**
 * As linhas atrasadas que o gestor já viu: elas deixam de ficar acesas.
 * shortcut: o "Visto" fica só neste navegador, e outro gestor ainda vê a linha acesa; se precisarem do mesmo
 * estado, o caminho é uma tabela de avisos vistos na API.
 */
export function useVistos(idsDoDia: string[] | undefined) {
  const [vistos, setVistos] = useState(lerVistos)

  function marcarVisto(id: string) {
    const doDia = new Set(idsDoDia)
    // Guarda só as linhas que ainda estão no painel: a lista não cresce para sempre
    const novos = new Set([...vistos].filter((visto) => doDia.has(visto))).add(id)
    setVistos(novos)
    localStorage.setItem(CHAVE, JSON.stringify([...novos]))
  }

  return { vistos, marcarVisto }
}
