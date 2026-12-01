import { useEffect, useRef, type ReactNode } from 'react'

interface Props {
  titulo: string
  aoFechar: () => void
  children: ReactNode
  /** Classe extra para variar o formato (ex.: "dialogo-lateral"). */
  classe?: string
}

/**
 * Janela modal usando o elemento nativo <dialog> do HTML: o navegador já cuida do fundo escurecido,
 * de prender o foco dentro da janela e de fechar com Esc.
 */
export function Dialogo({ titulo, aoFechar, children, classe }: Props) {
  const ref = useRef<HTMLDialogElement>(null)

  // useEffect roda depois que o elemento aparece na página: aí dá para abri-lo como modal.
  useEffect(() => {
    // Em desenvolvimento o React roda efeitos duas vezes (StrictMode); só abre se ainda estiver fechado.
    if (ref.current && !ref.current.open) ref.current.showModal()
  }, [])

  return (
    <dialog
      ref={ref}
      className={classe ? `dialogo ${classe}` : 'dialogo'}
      onClose={aoFechar}
      // Clique no fundo escurecido (fora da caixa) fecha a janela.
      onClick={(e) => e.target === ref.current && ref.current.close()}
    >
      <div className="dialogo-caixa">
        <header className="dialogo-topo">
          <h2>{titulo}</h2>
          <button type="button" className="botao-texto" aria-label="Fechar" onClick={() => ref.current?.close()}>
            ✕
          </button>
        </header>
        {children}
      </div>
    </dialog>
  )
}
