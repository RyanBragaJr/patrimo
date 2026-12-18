import { useSearchParams } from 'react-router'

/** Busca, filtros e página na URL: o link de uma lista filtrada pode ser enviado a alguém. */
export function useFiltros() {
  const [parametros, setParametros] = useSearchParams()

  function filtrar(mudancas: Record<string, string>) {
    const novos = new URLSearchParams(parametros)
    for (const [chave, valor] of Object.entries(mudancas)) {
      if (valor) novos.set(chave, valor)
      else novos.delete(chave)
    }
    if (!('pagina' in mudancas)) novos.delete('pagina') // outro filtro, outra lista: volta para a primeira página
    setParametros(novos)
  }

  return { ler: (chave: string) => parametros.get(chave) ?? '', pagina: Number(parametros.get('pagina')) || 0, filtrar }
}
