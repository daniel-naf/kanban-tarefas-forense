import { useDroppable } from '@dnd-kit/core'
import { SortableContext, verticalListSortingStrategy } from '@dnd-kit/sortable'
import { criarTarefa, excluirColuna, renomearColuna } from '../../api/quadros'
import { BotaoConfirmar } from '../../componentes/BotaoConfirmar'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import { TituloEditavel } from '../../componentes/TituloEditavel'
import type { Coluna, Tarefa } from '../../tipos/api'
import { CartaoTarefa } from './CartaoTarefa'
import { idArrastavelDaColuna } from './movimento'

interface Props {
  quadroId: number
  coluna: Coluna
  aoMudar: () => void
  aoAbrirTarefa: (tarefa: Tarefa) => void
  avisar: (mensagem: string) => void
}

/** Uma coluna do quadro: título editável, contador, cartões e o atalho para criar tarefa. */
export function ColunaDoQuadro({ quadroId, coluna, aoMudar, aoAbrirTarefa, avisar }: Props) {
  // A lista também é uma área de soltura: assim dá para soltar numa coluna vazia.
  const { setNodeRef, isOver } = useDroppable({ id: idArrastavelDaColuna(coluna.id) })

  /** Repassa a mensagem da API para a faixa de aviso e rejeita, para quem chamou saber que falhou. */
  const comAviso = (promessa: Promise<unknown>) =>
    promessa.then(aoMudar, (erro: Error) => {
      avisar(erro.message)
      throw erro
    })

  return (
    <div className={isOver ? 'coluna coluna-alvo' : 'coluna'}>
      <header className="cabecalho-coluna">
        <h2>
          <TituloEditavel
            valor={coluna.nome}
            maximo={50}
            rotulo="Clique para renomear a coluna"
            aoSalvar={(nome) => comAviso(renomearColuna(coluna.id, nome))}
          />
        </h2>
        <span className="contador">{coluna.tarefas.length}</span>
      </header>

      {/* SortableContext: os cartões desta lista podem ser reordenados entre si. */}
      <SortableContext items={coluna.tarefas.map((t) => t.id)} strategy={verticalListSortingStrategy}>
        <ul ref={setNodeRef} className="cartoes">
          {coluna.tarefas.map((tarefa) => (
            <CartaoTarefa key={tarefa.id} tarefa={tarefa} aoAbrir={aoAbrirTarefa} />
          ))}
        </ul>
      </SortableContext>

      <FormularioRapido
        recolhido="+ Adicionar tarefa"
        placeholder="Título da tarefa"
        rotuloBotao="Adicionar"
        aoEnviar={(titulo) => criarTarefa(quadroId, coluna.id, titulo).then(aoMudar)}
      />

      <BotaoConfirmar
        className="excluir-coluna"
        rotulo="Excluir coluna"
        aoConfirmar={() => comAviso(excluirColuna(coluna.id)).catch(() => undefined)}
      />
    </div>
  )
}
