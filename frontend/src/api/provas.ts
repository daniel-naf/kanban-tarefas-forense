import type { Prova } from '../tipos/api'
import { requisitar } from './cliente'

export const listarProvas = (quadroId: number) => requisitar<Prova[]>(`/quadros/${quadroId}/provas`)

export interface NovaProva {
  titulo: string
  /** AAAA-MM-DD */
  data: string
  conteudo?: string | null
}

export const criarProva = (quadroId: number, nova: NovaProva) =>
  requisitar<Prova>(`/quadros/${quadroId}/provas`, { metodo: 'POST', corpo: nova })

/** Só os campos presentes mudam; `conteudo: null` limpa o conteúdo e `nota: null` apaga a nota. */
export interface EdicaoProva {
  titulo?: string
  data?: string
  conteudo?: string | null
  nota?: number | null
}

export const editarProva = (provaId: number, edicao: EdicaoProva) =>
  requisitar<Prova>(`/provas/${provaId}`, { metodo: 'PATCH', corpo: edicao })

export const excluirProva = (provaId: number) => requisitar<void>(`/provas/${provaId}`, { metodo: 'DELETE' })
