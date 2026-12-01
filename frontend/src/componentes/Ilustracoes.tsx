/*
 * Desenhos próprios do tema, em SVG (vetor: fica nítido em qualquer tamanho).
 * A cor vem de "currentColor", ou seja, da propriedade CSS color de quem usa o desenho.
 */

/** Gota em forma de lágrima, usada no logotipo. */
export function Gota({ className }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 24 24" aria-hidden="true">
      <path fill="currentColor" d="M12 2.5c0 0-7 8.2-7 12.8a7 7 0 0 0 14 0C19 10.7 12 2.5 12 2.5Z" />
      {/* Reflexo de luz, para dar volume. */}
      <ellipse cx="9.4" cy="14.6" rx="1.4" ry="2.4" fill="#fff" opacity="0.35" transform="rotate(20 9.4 14.6)" />
    </svg>
  )
}

/**
 * Respingo: uma mancha principal, gotas satélites em volta e alguns rastros alongados,
 * como os que se formam quando uma gota cai em ângulo. Puramente decorativo.
 */
export function Respingo({ className }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 160 160" aria-hidden="true">
      <g fill="currentColor">
        {/* mancha principal, com bordas irregulares */}
        <path d="M80 54c9 0 13 6 19 7 7 1 12 6 10 13-2 6 3 10 1 16-3 8-11 9-17 13-7 5-15 6-22 2-6-3-14-3-17-10-3-6 1-11-1-17-2-7 2-14 9-17 6-3 10-7 18-7Z" />
        {/* rastros alongados, apontando para fora */}
        <ellipse cx="121" cy="52" rx="10" ry="3.2" transform="rotate(-32 121 52)" />
        <ellipse cx="40" cy="118" rx="9" ry="2.8" transform="rotate(-48 40 118)" />
        <ellipse cx="128" cy="104" rx="7" ry="2.4" transform="rotate(28 128 104)" />
        <ellipse cx="44" cy="46" rx="6" ry="2.2" transform="rotate(38 44 46)" />
        {/* gotas satélites */}
        <circle cx="134" cy="42" r="3.6" />
        <circle cx="143" cy="35" r="1.8" />
        <circle cx="28" cy="128" r="3.2" />
        <circle cx="19" cy="136" r="1.6" />
        <circle cx="138" cy="112" r="2.6" />
        <circle cx="34" cy="38" r="2.4" />
        <circle cx="102" cy="134" r="3" />
        <circle cx="110" cy="146" r="1.5" />
        <circle cx="62" cy="24" r="2.2" />
        <circle cx="148" cy="78" r="1.6" />
        <circle cx="14" cy="84" r="2" />
        <circle cx="92" cy="20" r="1.3" />
      </g>
    </svg>
  )
}
