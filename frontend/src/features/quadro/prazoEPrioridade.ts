import type { Prioridade } from '../../tipos/api'

/** Da menor para a maior: é a ordem em que aparecem no seletor. */
export const PRIORIDADES: { valor: Prioridade; rotulo: string }[] = [
  { valor: 'BAIXA', rotulo: 'Baixa' },
  { valor: 'MEDIA', rotulo: 'Média' },
  { valor: 'ALTA', rotulo: 'Alta' },
  { valor: 'URGENTE', rotulo: 'Urgente' },
]

export const rotuloPrioridade = (p: Prioridade) => PRIORIDADES.find((x) => x.valor === p)?.rotulo ?? p

export type SituacaoPrazo = 'atrasada' | 'hoje' | 'amanha' | 'semana' | 'futura'

/**
 * "2027-03-15" vira uma data LOCAL. Cuidado: new Date("2027-03-15") seria meia-noite em UTC,
 * que no Brasil ainda é o dia 14, e o prazo apareceria um dia antes.
 */
export function dataLocal(iso: string): Date {
  const [ano, mes, dia] = iso.split('-').map(Number)
  return new Date(ano, mes - 1, dia)
}

/** Hoje no formato AAAA-MM-DD, pelo relógio do computador (usado como mínimo/valor no campo de data). */
export function hojeIso(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** Dias de hoje até a data (negativo se já passou). Conta dias do calendário, não 24 h corridas. */
export function diasAte(iso: string, hoje = new Date()): number {
  const inicioDeHoje = new Date(hoje.getFullYear(), hoje.getMonth(), hoje.getDate())
  return Math.round((dataLocal(iso).getTime() - inicioDeHoje.getTime()) / 86_400_000)
}

export function situacaoPrazo(prazo: string, hoje = new Date()): SituacaoPrazo {
  const dias = diasAte(prazo, hoje)
  if (dias < 0) return 'atrasada'
  if (dias === 0) return 'hoje'
  if (dias === 1) return 'amanha'
  if (dias <= 7) return 'semana'
  return 'futura'
}

const formatoCurto = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit' })
const formatoComAno = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' })

/** Texto do selo de prazo no cartão: "Hoje", "Amanhã", "15/03" ou "15/03/2028". */
export function textoPrazo(prazo: string, hoje = new Date()): string {
  const situacao = situacaoPrazo(prazo, hoje)
  if (situacao === 'hoje') return 'Hoje'
  if (situacao === 'amanha') return 'Amanhã'
  const data = dataLocal(prazo)
  return data.getFullYear() === hoje.getFullYear() ? formatoCurto.format(data) : formatoComAno.format(data)
}
