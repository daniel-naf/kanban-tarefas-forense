import { criarTarefa } from '../../api/quadros'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import type { Coluna } from '../../tipos/api'
import { CartaoTarefa } from './CartaoTarefa'

interface Props {
  quadroId: number
  coluna: Coluna
  aoMudar: () => void
}

/** Uma coluna do quadro: título, contador, cartões e o atalho para criar tarefa. */
export function ColunaDoQuadro({ quadroId, coluna, aoMudar }: Props) {
  return (
    <div className="coluna">
      <header className="cabecalho-coluna">
        <h2>{coluna.nome}</h2>
        <span className="contador">{coluna.tarefas.length}</span>
      </header>

      <ul className="cartoes">
        {coluna.tarefas.map((tarefa) => (
          <CartaoTarefa key={tarefa.id} tarefa={tarefa} />
        ))}
      </ul>

      <FormularioRapido
        recolhido="+ Adicionar tarefa"
        placeholder="Título da tarefa"
        rotuloBotao="Adicionar"
        aoEnviar={(titulo) => criarTarefa(quadroId, coluna.id, titulo).then(aoMudar)}
      />
    </div>
  )
}
