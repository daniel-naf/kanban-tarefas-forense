// Tipos que espelham o contrato da API (docs/api.md). Datas chegam como texto ISO-8601.

export interface QuadroResumo {
  id: number
  titulo: string
  criadoEm: string
}

export interface Tarefa {
  id: number
  colunaId: number
  titulo: string
  descricao: string | null
  versao: number
  criadoEm: string
  atualizadoEm: string
}

export interface Coluna {
  id: number
  nome: string
  tarefas: Tarefa[]
}

export interface QuadroDetalhe extends QuadroResumo {
  colunas: Coluna[]
}

export interface ErroCampo {
  campo: string
  mensagem: string
}

/** Corpo de erro no formato RFC 9457 (application/problem+json). */
export interface Problema {
  title: string
  status: number
  codigo: string
  detail: string
  erros?: ErroCampo[]
}
