import { useEffect, useState } from 'react'

/** A hora certa, trocada na virada de cada minuto: o relógio e as situações do painel mudam juntos. */
export function useAgora(): Date {
  const [agora, setAgora] = useState(() => new Date())
  useEffect(() => {
    let espera = 0
    const agendar = () => {
      espera = window.setTimeout(() => {
        setAgora(new Date())
        agendar()
      }, 60_000 - (Date.now() % 60_000))
    }
    agendar()
    return () => window.clearTimeout(espera)
  }, [])
  return agora
}
