import { useMutation, useQueryClient } from '@tanstack/react-query'
import { ErroApi } from '../../api/cliente'
import { moverTarefa, type Movimento } from '../../api/quadros'
import type { Coluna, QuadroDetalhe } from '../../tipos/api'

interface Variaveis {
  tarefaId: number
  movimento: Movimento
  /** Como o quadro deve ficar na tela (já com o cartão no lugar novo). */
  colunasNovas: Coluna[]
}

/**
 * Mover com atualização otimista:
 * 1. antes da resposta, o cache já recebe o quadro com o cartão no lugar novo (a tela muda na hora);
 * 2. se a API recusar (ex.: 409), o cache volta ao estado anterior e o quadro é recarregado;
 * 3. no fim, o quadro é buscado de novo para ficar idêntico ao servidor.
 */
export function useMoverTarefa(quadroId: number, aoFalhar: (mensagem: string) => void) {
  const queryClient = useQueryClient()
  const chave = ['quadro', quadroId]

  return useMutation({
    mutationFn: ({ tarefaId, movimento }: Variaveis) => moverTarefa(tarefaId, movimento),

    onMutate: async ({ colunasNovas }) => {
      // Cancela buscas em andamento para elas não sobrescreverem a mudança otimista.
      await queryClient.cancelQueries({ queryKey: chave })
      const anterior = queryClient.getQueryData<QuadroDetalhe>(chave)
      if (anterior) {
        queryClient.setQueryData<QuadroDetalhe>(chave, { ...anterior, colunas: colunasNovas })
      }
      return { anterior }
    },

    onSuccess: (tarefa) => {
      // Atualiza a versão do cartão já, para um segundo arraste não usar a versão velha.
      queryClient.setQueryData<QuadroDetalhe>(chave, (quadro) =>
        quadro && {
          ...quadro,
          colunas: quadro.colunas.map((c) => ({
            ...c,
            tarefas: c.tarefas.map((t) => (t.id === tarefa.id ? tarefa : t)),
          })),
        },
      )
    },

    onError: (erro, _variaveis, contexto) => {
      if (contexto?.anterior) {
        queryClient.setQueryData(chave, contexto.anterior)
      }
      const conflito = erro instanceof ErroApi && erro.status === 409
      aoFalhar(
        conflito
          ? 'O quadro mudou em outro lugar. Recarreguei a versão atual; tente de novo.'
          : `Não foi possível mover a tarefa: ${erro.message}`,
      )
    },

    onSettled: () => queryClient.invalidateQueries({ queryKey: chave }),
  })
}
