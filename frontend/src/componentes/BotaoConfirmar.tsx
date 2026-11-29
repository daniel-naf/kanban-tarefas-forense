import { useEffect, useState } from 'react'

interface Props {
  rotulo: string
  confirmacao?: string
  aoConfirmar: () => void | Promise<unknown>
  className?: string
}

/**
 * Botão de ação destrutiva em dois cliques: o primeiro troca o texto para "Confirmar?",
 * o segundo executa. Se ninguém confirmar em 4 s, volta ao normal.
 */
export function BotaoConfirmar({ rotulo, confirmacao = 'Confirmar exclusão?', aoConfirmar, className }: Props) {
  const [armado, setArmado] = useState(false)
  const [ocupado, setOcupado] = useState(false)

  useEffect(() => {
    if (!armado) return
    const timer = setTimeout(() => setArmado(false), 4000)
    return () => clearTimeout(timer)
  }, [armado])

  async function clicar() {
    if (!armado) {
      setArmado(true)
      return
    }
    setOcupado(true)
    try {
      await aoConfirmar()
    } finally {
      setOcupado(false)
      setArmado(false)
    }
  }

  return (
    <button
      type="button"
      className={`botao-perigo ${armado ? 'armado' : ''} ${className ?? ''}`}
      onClick={clicar}
      disabled={ocupado}
    >
      {armado ? confirmacao : rotulo}
    </button>
  )
}
