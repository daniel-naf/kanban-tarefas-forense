import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useSessao } from './contexto'

/** Só mostra o conteúdo para quem está logado; os outros vão para /entrar e voltam depois. */
export function RotaProtegida({ children }: { children: ReactNode }) {
  const { usuario } = useSessao()
  const local = useLocation()
  if (!usuario) return <Navigate to="/entrar" replace state={{ de: local.pathname }} />
  return children
}
