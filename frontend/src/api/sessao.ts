import type { Sessao } from '../tipos/api'

/**
 * Onde a sessão fica guardada: localStorage, que vale para todas as abas do mesmo site e
 * sobrevive a fechar o navegador (ADR 006). O token expira sozinho em 8 h.
 */
const CHAVE = 'kanban-forense.sessao'

/** Avisado quando a API responde 401: o token venceu ou foi recusado. */
export const EVENTO_SESSAO_ENCERRADA = 'kanban-forense:sessao-encerrada'

export function lerSessao(): Sessao | null {
  try {
    const sessao = JSON.parse(localStorage.getItem(CHAVE) ?? 'null') as Sessao | null
    if (!sessao || new Date(sessao.expiraEm).getTime() <= Date.now()) return null
    return sessao
  } catch {
    return null
  }
}

export function salvarSessao(sessao: Sessao) {
  localStorage.setItem(CHAVE, JSON.stringify(sessao))
}

export function limparSessao() {
  localStorage.removeItem(CHAVE)
}

/** Para a tela reagir quando outra aba entra ou sai. */
export const chaveDaSessao = CHAVE
