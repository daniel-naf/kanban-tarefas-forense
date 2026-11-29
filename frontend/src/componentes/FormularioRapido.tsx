import { useState, type FormEvent } from 'react'

interface Props {
  placeholder: string
  rotuloBotao: string
  /** Chamado com o texto já aparado. Deve devolver uma Promise para o campo esperar a API. */
  aoEnviar: (texto: string) => Promise<unknown>
  /** Mostra só um botão "+ ..." até o usuário clicar. */
  recolhido?: string
}

/** Campo de uma linha + botão, usado para criar quadro, coluna e tarefa. */
export function FormularioRapido({ placeholder, rotuloBotao, aoEnviar, recolhido }: Props) {
  const [texto, setTexto] = useState('')
  const [aberto, setAberto] = useState(!recolhido)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  async function enviar(evento: FormEvent) {
    evento.preventDefault() // impede o navegador de recarregar a página
    const valor = texto.trim()
    if (!valor) return
    setEnviando(true)
    setErro(null)
    try {
      await aoEnviar(valor)
      setTexto('')
      if (recolhido) setAberto(false)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Erro inesperado.')
    } finally {
      setEnviando(false)
    }
  }

  if (!aberto) {
    return (
      <button type="button" className="botao-texto" onClick={() => setAberto(true)}>
        {recolhido}
      </button>
    )
  }

  return (
    <form className="formulario-rapido" onSubmit={enviar}>
      <input
        className="campo"
        value={texto}
        onChange={(e) => setTexto(e.target.value)}
        placeholder={placeholder}
        autoFocus={!!recolhido}
        onKeyDown={(e) => e.key === 'Escape' && recolhido && setAberto(false)}
      />
      <button className="botao" disabled={enviando || !texto.trim()}>
        {rotuloBotao}
      </button>
      {erro && <p className="erro">{erro}</p>}
    </form>
  )
}
