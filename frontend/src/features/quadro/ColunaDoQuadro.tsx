import { useDroppable } from '@dnd-kit/core'
import { SortableContext, verticalListSortingStrategy } from '@dnd-kit/sortable'
import { criarTarefa } from '../../api/quadros'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import type { Coluna } from '../../tipos/api'
import { CartaoTarefa } from './CartaoTarefa'
import { idArrastavelDaColuna } from './movimento'

interface Props {
  quadroId: number
  coluna: Coluna
  aoMudar: () => void
}

/** Uma coluna do quadro: título, contador, cartões e o atalho para criar tarefa. */
export function ColunaDoQuadro({ quadroId, coluna, aoMudar }: Props) {
  // A lista também é uma área de soltura: assim dá para soltar numa coluna vazia.
  const { setNodeRef, isOver } = useDroppable({ id: idArrastavelDaColuna(coluna.id) })

  return (
    <div className={isOver ? 'coluna coluna-alvo' : 'coluna'}>
      <header className="cabecalho-coluna">
        <h2>{coluna.nome}</h2>
        <span className="contador">{coluna.tarefas.length}</span>
      </header>

      {/* SortableContext: os cartões desta lista podem ser reordenados entre si. */}
      <SortableContext items={coluna.tarefas.map((t) => t.id)} strategy={verticalListSortingStrategy}>
        <ul ref={setNodeRef} className="cartoes">
          {coluna.tarefas.map((tarefa) => (
            <CartaoTarefa key={tarefa.id} tarefa={tarefa} />
          ))}
        </ul>
      </SortableContext>

      <FormularioRapido
        recolhido="+ Adicionar tarefa"
        placeholder="Título da tarefa"
        rotuloBotao="Adicionar"
        aoEnviar={(titulo) => criarTarefa(quadroId, coluna.id, titulo).then(aoMudar)}
      />
    </div>
  )
}
