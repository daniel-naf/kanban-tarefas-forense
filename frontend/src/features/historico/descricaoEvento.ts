import type { Evento, Prioridade } from '../../tipos/api'
import { rotuloPrioridade } from '../quadro/prazoEPrioridade'

export interface Descricao {
  /** Frase principal, ex.: Moveu “Analisar amostra”. */
  texto: string
  /** Complemento opcional, ex.: A fazer → Em andamento. */
  detalhe?: string
}

const NOMES_CAMPOS: Record<string, string> = {
  titulo: 'título',
  descricao: 'descrição',
  prazo: 'prazo',
  prioridade: 'prioridade',
}

// `dados` vem como JSON livre; estes atalhos leem um campo já com o tipo certo.
const txt = (e: Evento, campo: string) => String(e.dados[campo] ?? '')
const entre = (valor: string) => `“${valor}”`
/** "2027-03-15" → "15/03/2027" (sem passar por Date, para não sofrer com fuso). */
const data = (iso: string) => iso.split('-').reverse().join('/')

/** Transforma um evento do histórico numa frase em português. */
export function descreverEvento(e: Evento): Descricao {
  switch (e.tipo) {
    case 'QUADRO_CRIADO':
      return { texto: `Criou o quadro ${entre(txt(e, 'titulo'))}` }
    case 'QUADRO_RENOMEADO':
      return { texto: 'Renomeou o quadro', detalhe: `${entre(txt(e, 'de'))} → ${entre(txt(e, 'para'))}` }
    case 'COLUNA_CRIADA':
      return { texto: `Criou a coluna ${entre(txt(e, 'nome'))}` }
    case 'COLUNA_RENOMEADA':
      return { texto: 'Renomeou uma coluna', detalhe: `${entre(txt(e, 'de'))} → ${entre(txt(e, 'para'))}` }
    case 'COLUNA_EXCLUIDA':
      return { texto: `Excluiu a coluna ${entre(txt(e, 'nome'))}` }
    case 'TAREFA_CRIADA':
      return { texto: `Criou ${entre(txt(e, 'titulo'))}`, detalhe: `em ${txt(e, 'coluna')}` }
    case 'TAREFA_MOVIDA':
      return e.dados.deColunaId === e.dados.paraColunaId
        ? { texto: `Reordenou ${entre(txt(e, 'titulo'))}`, detalhe: `em ${txt(e, 'paraColuna')}` }
        : { texto: `Moveu ${entre(txt(e, 'titulo'))}`, detalhe: `${txt(e, 'deColuna')} → ${txt(e, 'paraColuna')}` }
    case 'TAREFA_EXCLUIDA':
      return { texto: `Excluiu ${entre(txt(e, 'titulo'))}`, detalhe: `de ${txt(e, 'coluna')}` }
    case 'TAREFA_EDITADA':
      return descreverEdicao(e)
    case 'PROVA_CRIADA':
      return { texto: `Agendou a prova ${entre(txt(e, 'titulo'))}`, detalhe: `para ${data(txt(e, 'data'))}` }
    case 'PROVA_EDITADA':
      return descreverEdicaoProva(e)
    case 'PROVA_EXCLUIDA':
      return { texto: `Excluiu a prova ${entre(txt(e, 'titulo'))}`, detalhe: `de ${data(txt(e, 'data'))}` }
  }
}

const formatoNota = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 })
const nota = (valor: unknown) => (typeof valor === 'number' ? formatoNota.format(valor) : 'sem nota')

function descreverEdicaoProva(e: Evento): Descricao {
  const campos = Array.isArray(e.dados.campos) ? (e.dados.campos as string[]) : []
  const mudancas: string[] = []
  if (campos.includes('titulo')) mudancas.push(`título: ${entre(txt(e, 'tituloAnterior'))} → ${entre(txt(e, 'titulo'))}`)
  if (campos.includes('data')) mudancas.push(`data: ${data(txt(e, 'dataAnterior'))} → ${data(txt(e, 'data'))}`)
  if (campos.includes('conteudo')) mudancas.push('conteúdo alterado')
  // Lançar a nota é o caso mais comum: merece uma frase própria.
  if (campos.length === 1 && campos[0] === 'nota') {
    return e.dados.nota == null
      ? { texto: `Apagou a nota de ${entre(txt(e, 'titulo'))}` }
      : { texto: `Lançou a nota de ${entre(txt(e, 'titulo'))}`, detalhe: nota(e.dados.nota) }
  }
  if (campos.includes('nota')) mudancas.push(`nota: ${nota(e.dados.notaAnterior)} → ${nota(e.dados.nota)}`)
  return { texto: `Editou a prova ${entre(txt(e, 'titulo'))}`, detalhe: mudancas.join(' · ') || undefined }
}

/** Edição: diz o que mudou e, quando dá, o valor anterior e o novo. */
function descreverEdicao(e: Evento): Descricao {
  const campos = Array.isArray(e.dados.campos) ? (e.dados.campos as string[]) : []
  const mudancas: string[] = []
  if (campos.includes('titulo')) {
    mudancas.push(`título: ${entre(txt(e, 'tituloAnterior'))} → ${entre(txt(e, 'titulo'))}`)
  }
  if (campos.includes('prazo')) {
    mudancas.push(`prazo: ${data(txt(e, 'prazoAnterior'))} → ${data(txt(e, 'prazo'))}`)
  }
  if (campos.includes('prioridade')) {
    const de = rotuloPrioridade(txt(e, 'prioridadeAnterior') as Prioridade)
    const para = rotuloPrioridade(txt(e, 'prioridade') as Prioridade)
    mudancas.push(`prioridade: ${de} → ${para}`)
  }
  if (campos.includes('descricao')) {
    mudancas.push('descrição alterada')
  }
  const lista = campos.map((c) => NOMES_CAMPOS[c] ?? c).join(', ')
  return {
    texto: `Editou ${entre(txt(e, 'titulo'))}${lista ? ` (${lista})` : ''}`,
    detalhe: mudancas.join(' · ') || undefined,
  }
}

const relativo = new Intl.RelativeTimeFormat('pt-BR', { numeric: 'auto' })
const completo = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/** "agora", "há 5 minutos", "ontem"... e, depois de uma semana, a data. */
export function quando(iso: string, agora = new Date()): string {
  const momento = new Date(iso)
  const segundos = Math.round((momento.getTime() - agora.getTime()) / 1000)
  const abs = Math.abs(segundos)
  if (abs < 45) return 'agora'
  if (abs < 3600) return relativo.format(Math.round(segundos / 60), 'minute')
  if (abs < 86_400) return relativo.format(Math.round(segundos / 3600), 'hour')
  if (abs < 7 * 86_400) return relativo.format(Math.round(segundos / 86_400), 'day')
  return completo.format(momento)
}

export const dataHoraCompleta = (iso: string) => completo.format(new Date(iso))
