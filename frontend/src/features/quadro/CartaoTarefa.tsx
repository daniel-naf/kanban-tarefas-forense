import { useSortable } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import type { Tarefa } from '../../tipos/api'

/** O conteúdo visual do cartão, usado tanto no lugar quanto "voando" enquanto é arrastado. */
export function ConteudoCartao({ tarefa }: { tarefa: Tarefa }) {
  return (
    <>
      <p className="titulo-cartao">{tarefa.titulo}</p>
      {tarefa.descricao && <p className="descricao-cartao">{tarefa.descricao}</p>}
    </>
  )
}

interface Props {
  tarefa: Tarefa
  aoAbrir: (tarefa: Tarefa) => void
}

/**
 * Cartão arrastável. O useSortable liga este elemento ao dnd-kit.
 * Clique (ou Enter) abre o editor; arrastar (ou Espaço) move.
 */
export function CartaoTarefa({ tarefa, aoAbrir }: Props) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: tarefa.id })
  // O dnd-kit também escuta o teclado; separamos o Enter para abrir o editor.
  const { onKeyDown, ...outrosEventos } = listeners ?? {}

  return (
    <li
      ref={setNodeRef}
      // transform: deslocamento calculado pelo dnd-kit para abrir espaço enquanto outro cartão passa.
      style={{ transform: CSS.Transform.toString(transform), transition }}
      className={isDragging ? 'cartao cartao-fantasma' : 'cartao'}
      {...attributes}
      {...outrosEventos}
      onClick={() => aoAbrir(tarefa)}
      onKeyDown={(e) => (e.key === 'Enter' ? aoAbrir(tarefa) : onKeyDown?.(e))}
    >
      <ConteudoCartao tarefa={tarefa} />
    </li>
  )
}
