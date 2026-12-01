import type { Coluna } from '../../tipos/api'

/** Prefixo dos ids de coluna no dnd-kit, para não colidir com ids de tarefa (números). */
export const PREFIXO_COLUNA = 'coluna-'

export const idArrastavelDaColuna = (colunaId: number) => `${PREFIXO_COLUNA}${colunaId}`

export interface Posicao {
  colunaIndice: number
  tarefaIndice: number
}

/** Onde a tarefa está agora no array de colunas. */
export function localizar(colunas: Coluna[], tarefaId: number): Posicao | null {
  for (let c = 0; c < colunas.length; c++) {
    const t = colunas[c].tarefas.findIndex((tarefa) => tarefa.id === tarefaId)
    if (t >= 0) return { colunaIndice: c, tarefaIndice: t }
  }
  return null
}

/**
 * Devolve um NOVO array de colunas com a tarefa na coluna e índice indicados.
 * Nunca altera o array recebido: o React só redesenha quando recebe um objeto novo.
 */
export function moverTarefa(colunas: Coluna[], tarefaId: number, colunaDestinoId: number, indiceDestino: number): Coluna[] {
  const origem = localizar(colunas, tarefaId)
  if (!origem) return colunas
  const tarefa = colunas[origem.colunaIndice].tarefas[origem.tarefaIndice]

  const semATarefa = colunas.map((coluna, i) =>
    i === origem.colunaIndice ? { ...coluna, tarefas: coluna.tarefas.filter((t) => t.id !== tarefaId) } : coluna,
  )
  return semATarefa.map((coluna) => {
    if (coluna.id !== colunaDestinoId) return coluna
    const tarefas = [...coluna.tarefas]
    const indice = Math.max(0, Math.min(indiceDestino, tarefas.length))
    tarefas.splice(indice, 0, { ...tarefa, colunaId: colunaDestinoId })
    return { ...coluna, tarefas }
  })
}

/** O que a API precisa saber: coluna destino e quem ficou imediatamente acima e abaixo. */
export function vizinhos(colunas: Coluna[], tarefaId: number) {
  const posicao = localizar(colunas, tarefaId)
  if (!posicao) return null
  const coluna = colunas[posicao.colunaIndice]
  return {
    colunaId: coluna.id,
    anteriorId: coluna.tarefas[posicao.tarefaIndice - 1]?.id ?? null,
    proximoId: coluna.tarefas[posicao.tarefaIndice + 1]?.id ?? null,
  }
}
