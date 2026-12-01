import type { Prova } from '../../tipos/api'
import { dataLocal, diasAte } from '../quadro/prazoEPrioridade'

const formatoMes = new Intl.DateTimeFormat('pt-BR', { month: 'short' })
const formatoDiaSemana = new Intl.DateTimeFormat('pt-BR', { weekday: 'short' })
const formatoNota = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 2 })

/** "Hoje", "Amanhã", "Em 5 dias", "Ontem", "Há 12 dias". */
function contagem(dias: number): string {
  if (dias === 0) return 'Hoje'
  if (dias === 1) return 'Amanhã'
  if (dias === -1) return 'Ontem'
  return dias > 0 ? `Em ${dias} dias` : `Há ${-dias} dias`
}

/** Classe da contagem: hoje/amanhã em destaque, a semana em alerta, o resto neutro. */
function urgencia(dias: number): string {
  if (dias < 0) return 'passada'
  if (dias <= 1) return 'iminente'
  if (dias <= 7) return 'semana'
  return 'futura'
}

interface Props {
  prova: Prova
  aoAbrir: (id: number) => void
}

/** Uma linha da lista: bloco de data à esquerda, título e conteúdo no meio, contagem ou nota à direita. */
export function ItemProva({ prova, aoAbrir }: Props) {
  const data = dataLocal(prova.data)
  const dias = diasAte(prova.data)
  const passada = dias < 0

  return (
    <li>
      <button type="button" className={`item-prova ${passada ? 'item-prova-passada' : ''}`} onClick={() => aoAbrir(prova.id)}>
        <span className="data-prova" aria-hidden="true">
          <span className="dia">{String(data.getDate()).padStart(2, '0')}</span>
          <span className="mes">{formatoMes.format(data).replace('.', '')}</span>
        </span>

        <span className="corpo-prova">
          <span className="titulo-prova">{prova.titulo}</span>
          <span className="detalhe-prova">
            {formatoDiaSemana.format(data).replace('.', '')}, {data.toLocaleDateString('pt-BR')}
            {prova.conteudo && <> · {prova.conteudo}</>}
          </span>
        </span>

        {passada ? (
          <span className={`selo nota-prova ${prova.nota == null ? 'sem-nota' : ''}`}>
            {prova.nota == null ? 'Sem nota' : `Nota ${formatoNota.format(prova.nota)}`}
          </span>
        ) : (
          <span className={`selo contagem-${urgencia(dias)}`}>{contagem(dias)}</span>
        )}
      </button>
    </li>
  )
}
