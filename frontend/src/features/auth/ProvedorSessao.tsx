import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { chaveDaSessao, EVENTO_SESSAO_ENCERRADA, lerSessao, limparSessao, salvarSessao } from '../../api/sessao'
import type { Sessao, Usuario } from '../../tipos/api'
import { ContextoSessao } from './contexto'

/** Guarda quem está logado e mantém isso em sincronia com o localStorage e com as outras abas. */
export function ProvedorSessao({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(() => lerSessao()?.usuario ?? null)
  const queryClient = useQueryClient()

  const iniciar = useCallback(
    (sessao: Sessao) => {
      salvarSessao(sessao)
      queryClient.clear() // nada do usuário anterior fica no cache
      setUsuario(sessao.usuario)
    },
    [queryClient],
  )

  const sair = useCallback(() => {
    limparSessao()
    queryClient.clear()
    setUsuario(null)
  }, [queryClient])

  useEffect(() => {
    // A API respondeu 401 (token vencido): volta para a tela de entrar.
    const aoEncerrar = () => {
      queryClient.clear()
      setUsuario(null)
    }
    // Outra aba entrou ou saiu: o evento "storage" só dispara nas OUTRAS abas.
    const aoMudarEmOutraAba = (e: StorageEvent) => {
      if (e.key === chaveDaSessao) {
        queryClient.clear()
        setUsuario(lerSessao()?.usuario ?? null)
      }
    }
    window.addEventListener(EVENTO_SESSAO_ENCERRADA, aoEncerrar)
    window.addEventListener('storage', aoMudarEmOutraAba)
    return () => {
      window.removeEventListener(EVENTO_SESSAO_ENCERRADA, aoEncerrar)
      window.removeEventListener('storage', aoMudarEmOutraAba)
    }
  }, [queryClient])

  // useMemo: o objeto só muda quando algo dentro dele muda, para não redesenhar o app à toa.
  const valor = useMemo(() => ({ usuario, iniciar, sair }), [usuario, iniciar, sair])
  return <ContextoSessao.Provider value={valor}>{children}</ContextoSessao.Provider>
}
