import { useState, type KeyboardEvent } from 'react'

interface Props {
  valor: string
  /** Recebe o texto aparado; se rejeitar (erro da API), o campo volta ao valor anterior. */
  aoSalvar: (novo: string) => Promise<unknown>
  maximo: number
  rotulo: string
  className?: string
}

/** Texto que vira campo ao clicar. Enter ou sair do campo salva; Esc cancela. */
export function TituloEditavel({ valor, aoSalvar, maximo, rotulo, className }: Props) {
  const [editando, setEditando] = useState(false)
  const [texto, setTexto] = useState(valor)

  function comecar() {
    setTexto(valor)
    setEditando(true)
  }

  async function salvar() {
    const novo = texto.trim()
    setEditando(false)
    if (!novo || novo === valor) return
    await aoSalvar(novo).catch(() => undefined) // quem chama mostra o erro; aqui só volta ao normal
  }

  function teclar(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === 'Enter') e.currentTarget.blur() // o blur dispara o salvar
    if (e.key === 'Escape') {
      setTexto(valor)
      setEditando(false)
    }
  }

  if (editando) {
    return (
      <input
        className={`campo titulo-editavel-campo ${className ?? ''}`}
        value={texto}
        maxLength={maximo}
        aria-label={rotulo}
        autoFocus
        onChange={(e) => setTexto(e.target.value)}
        onBlur={salvar}
        onKeyDown={teclar}
      />
    )
  }

  return (
    <button
      type="button"
      className={`titulo-editavel ${className ?? ''}`}
      title={rotulo}
      aria-label={`${valor}. ${rotulo}`}
      onClick={comecar}
    >
      {valor}
    </button>
  )
}
