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
