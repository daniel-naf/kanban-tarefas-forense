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

/** Cartão arrastável. O useSortable liga este elemento ao dnd-kit. */
export function CartaoTarefa({ tarefa }: { tarefa: Tarefa }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: tarefa.id })

  return (
    <li
      ref={setNodeRef}
      // transform: deslocamento calculado pelo dnd-kit para abrir espaço enquanto outro cartão passa.
      style={{ transform: CSS.Transform.toString(transform), transition }}
      className={isDragging ? 'cartao cartao-fantasma' : 'cartao'}
      {...attributes}
      {...listeners}
    >
      <ConteudoCartao tarefa={tarefa} />
    </li>
  )
}
