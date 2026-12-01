// Tipos que espelham o contrato da API (docs/api.md). Datas chegam como texto ISO-8601.

export interface QuadroResumo {
  id: number
  titulo: string
  criadoEm: string
}

export type Prioridade = 'BAIXA' | 'MEDIA' | 'ALTA' | 'URGENTE'

export interface Tarefa {
  id: number
  colunaId: number
  titulo: string
  descricao: string | null
  /** Só a data, no formato AAAA-MM-DD. */
  prazo: string
  prioridade: Prioridade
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

export type TipoEvento =
  | 'QUADRO_CRIADO'
  | 'QUADRO_RENOMEADO'
  | 'COLUNA_CRIADA'
  | 'COLUNA_RENOMEADA'
  | 'COLUNA_EXCLUIDA'
  | 'TAREFA_CRIADA'
  | 'TAREFA_EDITADA'
  | 'TAREFA_MOVIDA'
  | 'TAREFA_EXCLUIDA'
  | 'PROVA_CRIADA'
  | 'PROVA_EDITADA'
  | 'PROVA_EXCLUIDA'

/** Item do histórico. `dados` muda conforme o tipo (docs/api.md, "Tipos de evento"). */
export interface Evento {
  id: number
  tipo: TipoEvento
  /** null para eventos de quadro e coluna, e depois que a tarefa é excluída. */
  tarefaId: number | null
  criadoEm: string
  dados: Record<string, unknown>
}

export interface PaginaHistorico {
  itens: Evento[]
  /** null na última página. */
  proximoCursor: string | null
}

/** Prova de um quadro: fora do kanban, só com data. */
export interface Prova {
  id: number
  quadroId: number
  titulo: string
  /** Só a data, no formato AAAA-MM-DD. */
  data: string
  conteudo: string | null
  /** De 0 a 10; null até ser lançada. */
  nota: number | null
  criadoEm: string
  atualizadoEm: string
}

export interface Usuario {
  id: number
  email: string
  nome: string
  criadoEm: string
}

/** Resposta de login e registro. */
export interface Sessao {
  token: string
  tipo: 'Bearer'
  expiraEm: string
  usuario: Usuario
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
