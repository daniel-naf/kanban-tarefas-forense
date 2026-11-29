import type { Tarefa } from '../../tipos/api'

interface Props {
  tarefa: Tarefa
}

/** Um cartão de tarefa. Por enquanto só exibe; arrastar e editar vêm a seguir. */
export function CartaoTarefa({ tarefa }: Props) {
  return (
    <li className="cartao">
      <p className="titulo-cartao">{tarefa.titulo}</p>
      {tarefa.descricao && <p className="descricao-cartao">{tarefa.descricao}</p>}
    </li>
  )
}
