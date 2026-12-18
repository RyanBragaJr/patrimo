import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useRef, useState } from 'react'
import { api } from './api.ts'

/**
 * As ações de um toque só nas listas (retirada, devolução, cancelamento). Quando dá certo, a lista se atualiza, o botão
 * some da linha e o foco vai para o aviso (componentes/Aviso.tsx), que diz o que aconteceu.
 */
export function useRegistro() {
  const cliente = useQueryClient()
  const alvo = useRef<HTMLParagraphElement>(null)
  const [feito, setFeito] = useState('')

  function avisar(texto: string) {
    setFeito(texto)
    alvo.current?.focus()
  }

  const pedido = useMutation({
    mutationFn: (registro: { caminho: string; feito: string }) => api(registro.caminho, { method: 'POST' }),
    onMutate: () => setFeito(''),
    onSuccess: async (_, registro) => {
      await cliente.invalidateQueries()
      avisar(registro.feito)
    },
    onError: () => void cliente.invalidateQueries(), // a recusa costuma dizer que a lista envelheceu
  })

  return {
    avisar,
    registrar: (caminho: string, texto: string) => {
      if (!pedido.isPending) pedido.mutate({ caminho, feito: texto })
    },
    pendente: (caminho: string) => pedido.isPending && pedido.variables.caminho === caminho,
    aviso: { alvo, feito, erro: pedido.error },
  }
}
