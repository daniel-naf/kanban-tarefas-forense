import type { Coluna, QuadroDetalhe, QuadroResumo, Tarefa } from '../tipos/api'
import { requisitar } from './cliente'

// Quadros
export const listarQuadros = () => requisitar<QuadroResumo[]>('/quadros')

export const buscarQuadro = (id: number) => requisitar<QuadroDetalhe>(`/quadros/${id}`)

export const criarQuadro = (titulo: string) =>
  requisitar<QuadroDetalhe>('/quadros', { metodo: 'POST', corpo: { titulo } })

// Colunas
export const criarColuna = (quadroId: number, nome: string) =>
  requisitar<Coluna>(`/quadros/${quadroId}/colunas`, { metodo: 'POST', corpo: { nome } })

// Tarefas
export const criarTarefa = (quadroId: number, colunaId: number, titulo: string) =>
  requisitar<Tarefa>(`/quadros/${quadroId}/tarefas`, { metodo: 'POST', corpo: { colunaId, titulo } })

export interface Movimento {
  colunaId: number
  anteriorId: number | null
  proximoId: number | null
  versao: number
}

export const moverTarefa = (tarefaId: number, movimento: Movimento) =>
  requisitar<Tarefa>(`/tarefas/${tarefaId}/mover`, { metodo: 'POST', corpo: movimento })
