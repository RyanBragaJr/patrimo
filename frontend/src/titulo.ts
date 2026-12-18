import { useEffect } from 'react'

/** O título da aba diz em que tela a pessoa está (WCAG 2.4.2): "PAT-000005 · Patrimo", "Hoje · Patrimo". */
export function useTitulo(titulo: string | undefined) {
  useEffect(() => {
    document.title = titulo ? `${titulo} · Patrimo` : 'Patrimo'
  }, [titulo])
}
