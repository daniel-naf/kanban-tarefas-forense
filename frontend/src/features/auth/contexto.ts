import { createContext, useContext } from 'react'
import type { Sessao, Usuario } from '../../tipos/api'

export interface ValorSessao {
  usuario: Usuario | null
  iniciar: (sessao: Sessao) => void
  sair: () => void
}

/**
 * Contexto: um jeito de deixar um valor disponível para qualquer componente abaixo do provedor,
 * sem passar de pai para filho por props. Aqui, "quem está logado".
 */
export const ContextoSessao = createContext<ValorSessao | null>(null)

export function useSessao(): ValorSessao {
  const valor = useContext(ContextoSessao)
  if (!valor) throw new Error('useSessao precisa estar dentro de <ProvedorSessao>')
  return valor
}
