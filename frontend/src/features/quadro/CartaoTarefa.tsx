import { useSortable } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import type { Tarefa } from '../../tipos/api'
import { rotuloPrioridade, situacaoPrazo, textoPrazo } from './prazoEPrioridade'

/** O conteúdo visual do cartão, usado tanto no lugar quanto "voando" enquanto é arrastado. */
export function ConteudoCartao({ tarefa }: { tarefa: Tarefa }) {
  const situacao = situacaoPrazo(tarefa.prazo)
  return (
    <>
      <div className="topo-cartao">
        <p className="titulo-cartao">{tarefa.titulo}</p>
        {/* Código de amostra: só um jeito "de laboratório" de mostrar o id da tarefa. */}
        <span className="codigo-amostra" aria-hidden="true">
          AM-{String(tarefa.id).padStart(4, '0')}
        </span>
      </div>
      {tarefa.descricao && <p className="descricao-cartao">{tarefa.descricao}</p>}
      <div className="selos">
        <span className={`selo prioridade-${tarefa.prioridade.toLowerCase()}`}>{rotuloPrioridade(tarefa.prioridade)}</span>
        <span className={`selo prazo-${situacao}`} title={situacao === 'atrasada' ? 'Prazo vencido' : 'Prazo'}>
          {situacao === 'atrasada' ? 'Atrasada · ' : ''}
          {textoPrazo(tarefa.prazo)}
        </span>
      </div>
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
      data-prioridade={tarefa.prioridade}
      {...attributes}
      aria-label={`${tarefa.titulo}. Prioridade ${rotuloPrioridade(tarefa.prioridade)}. Prazo ${textoPrazo(tarefa.prazo)}${
        situacaoPrazo(tarefa.prazo) === 'atrasada' ? ', atrasada' : ''
      }.`}
      {...outrosEventos}
      onClick={() => aoAbrir(tarefa)}
      onKeyDown={(e) => (e.key === 'Enter' ? aoAbrir(tarefa) : onKeyDown?.(e))}
    >
      <ConteudoCartao tarefa={tarefa} />
    </li>
  )
}
