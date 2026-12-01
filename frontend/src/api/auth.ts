import type { Sessao } from '../tipos/api'
import { requisitar } from './cliente'

export const entrar = (email: string, senha: string) =>
  requisitar<Sessao>('/auth/login', { metodo: 'POST', corpo: { email, senha } })

export const cadastrar = (nome: string, email: string, senha: string) =>
  requisitar<Sessao>('/auth/registro', { metodo: 'POST', corpo: { nome, email, senha } })
