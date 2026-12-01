import type { Coluna, PaginaHistorico, Prioridade, QuadroDetalhe, QuadroResumo, Tarefa } from '../tipos/api'
import { baixar, requisitar } from './cliente'

// Quadros
export const listarQuadros = () => requisitar<QuadroResumo[]>('/quadros')

export const buscarQuadro = (id: number) => requisitar<QuadroDetalhe>(`/quadros/${id}`)

export const criarQuadro = (titulo: string) =>
  requisitar<QuadroDetalhe>('/quadros', { metodo: 'POST', corpo: { titulo } })

export const renomearQuadro = (id: number, titulo: string) =>
  requisitar<QuadroResumo>(`/quadros/${id}`, { metodo: 'PUT', corpo: { titulo } })

export const excluirQuadro = (id: number) => requisitar<void>(`/quadros/${id}`, { metodo: 'DELETE' })

// Colunas
export const criarColuna = (quadroId: number, nome: string) =>
  requisitar<Coluna>(`/quadros/${quadroId}/colunas`, { metodo: 'POST', corpo: { nome } })

export const renomearColuna = (id: number, nome: string) =>
  requisitar<{ id: number; nome: string }>(`/colunas/${id}`, { metodo: 'PATCH', corpo: { nome } })

export const excluirColuna = (id: number) => requisitar<void>(`/colunas/${id}`, { metodo: 'DELETE' })

// Tarefas
export interface NovaTarefa {
  colunaId: number
  titulo: string
  prazo: string
  prioridade: Prioridade
}

export const criarTarefa = (quadroId: number, nova: NovaTarefa) =>
  requisitar<Tarefa>(`/quadros/${quadroId}/tarefas`, { metodo: 'POST', corpo: nova })

export interface Movimento {
  colunaId: number
  anteriorId: number | null
  proximoId: number | null
  versao: number
}

export const moverTarefa = (tarefaId: number, movimento: Movimento) =>
  requisitar<Tarefa>(`/tarefas/${tarefaId}/mover`, { metodo: 'POST', corpo: movimento })

/** Só os campos presentes são alterados; `descricao: null` limpa a descrição. */
export interface Edicao {
  titulo?: string
  descricao?: string | null
  prazo?: string
  prioridade?: Prioridade
  versao: number
}

export const editarTarefa = (tarefaId: number, edicao: Edicao) =>
  requisitar<Tarefa>(`/tarefas/${tarefaId}`, { metodo: 'PATCH', corpo: edicao })

export const excluirTarefa = (tarefaId: number, versao: number) =>
  requisitar<void>(`/tarefas/${tarefaId}?versao=${versao}`, { metodo: 'DELETE' })

// Histórico e exportação
export const buscarHistorico = (quadroId: number, cursor: string | null) =>
  requisitar<PaginaHistorico>(
    `/quadros/${quadroId}/historico?limite=30${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ''}`,
  )

/** O fuso do navegador faz as datas do CSV saírem no horário de quem baixou. */
export const exportarCsv = (quadroId: number) =>
  baixar(
    `/quadros/${quadroId}/exportar.csv?fuso=${encodeURIComponent(Intl.DateTimeFormat().resolvedOptions().timeZone)}`,
    `quadro-${quadroId}.csv`,
  )
