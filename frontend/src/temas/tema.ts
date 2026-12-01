export type Tema = 'forense' | 'claro'

const CHAVE = 'kanban-forense.tema'

/** Tema escolhido antes, ou o forense na primeira visita. */
export function temaSalvo(): Tema {
  return localStorage.getItem(CHAVE) === 'claro' ? 'claro' : 'forense'
}

/**
 * Liga o tema no <html data-tema="...">: as variáveis CSS de forense.css ou claro.css passam a valer
 * e a página inteira troca de cor, sem o React precisar redesenhar nada.
 */
export function aplicarTema(tema: Tema) {
  document.documentElement.dataset.tema = tema
}

export function salvarTema(tema: Tema) {
  localStorage.setItem(CHAVE, tema)
  aplicarTema(tema)
}

/** Quando outra aba troca o tema, esta acompanha (o evento "storage" só dispara nas OUTRAS abas). */
export function acompanharOutrasAbas(aoMudar: (tema: Tema) => void): () => void {
  const ouvir = (e: StorageEvent) => {
    if (e.key !== CHAVE) return
    const tema = temaSalvo()
    aplicarTema(tema)
    aoMudar(tema)
  }
  window.addEventListener('storage', ouvir)
  return () => window.removeEventListener('storage', ouvir)
}
