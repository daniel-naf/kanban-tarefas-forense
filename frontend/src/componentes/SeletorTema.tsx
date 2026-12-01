import { useEffect, useState } from 'react'
import { acompanharOutrasAbas, salvarTema, temaSalvo, type Tema } from '../temas/tema'

/** Botão do cabeçalho que alterna entre o tema forense (escuro) e o claro. */
export function SeletorTema() {
  const [tema, setTema] = useState<Tema>(temaSalvo)

  useEffect(() => acompanharOutrasAbas(setTema), [])

  const proximo: Tema = tema === 'forense' ? 'claro' : 'forense'

  function alternar() {
    salvarTema(proximo)
    setTema(proximo)
  }

  return (
    <button
      type="button"
      className="botao-texto seletor-tema"
      onClick={alternar}
      aria-label={`Usar tema ${proximo}`}
      title={`Usar tema ${proximo}`}
    >
      {proximo === 'claro' ? <IconeSol /> : <IconeLua />}
      <span className="rotulo-tema">{proximo === 'claro' ? 'Claro' : 'Forense'}</span>
    </button>
  )
}

function IconeSol() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
      <circle cx="12" cy="12" r="4" />
      <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
    </svg>
  )
}

function IconeLua() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" aria-hidden="true">
      <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z" />
    </svg>
  )
}
