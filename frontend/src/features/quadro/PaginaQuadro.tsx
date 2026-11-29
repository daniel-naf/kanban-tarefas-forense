import {
  closestCorners,
  DndContext,
  DragOverlay,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
  type DragEndEvent,
  type DragOverEvent,
  type DragStartEvent,
  type UniqueIdentifier,
} from '@dnd-kit/core'
import { arrayMove, sortableKeyboardCoordinates } from '@dnd-kit/sortable'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { buscarQuadro, criarColuna } from '../../api/quadros'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import type { Coluna } from '../../tipos/api'
import { ConteudoCartao } from './CartaoTarefa'
import { ColunaDoQuadro } from './ColunaDoQuadro'
import { localizar, moverTarefa, PREFIXO_COLUNA, vizinhos } from './movimento'
import { useMoverTarefa } from './useMoverTarefa'
import './quadro.css'

/** Um quadro: colunas lado a lado, com cartões que podem ser arrastados entre elas. */
export function PaginaQuadro() {
  const id = Number(useParams().id)
  const queryClient = useQueryClient()
  const quadro = useQuery({ queryKey: ['quadro', id], queryFn: () => buscarQuadro(id) })

  // Enquanto um cartão é arrastado, a tela mostra este rascunho em vez do que veio da API.
  const [rascunho, setRascunho] = useState<Coluna[] | null>(null)
  const [arrastandoId, setArrastandoId] = useState<number | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const mover = useMoverTarefa(id, setAviso)

  // O aviso some sozinho depois de alguns segundos.
  useEffect(() => {
    if (!aviso) return
    const timer = setTimeout(() => setAviso(null), 6000)
    return () => clearTimeout(timer)
  }, [aviso])

  // Mouse/toque: só começa a arrastar depois de 5 px, para um clique continuar sendo clique.
  // Teclado: Tab até o cartão, Espaço para pegar, setas para mover, Espaço para soltar.
  const sensores = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  )

  const recarregar = () => queryClient.invalidateQueries({ queryKey: ['quadro', id] })

  if (quadro.isPending) return <p className="aviso">Carregando…</p>
  if (quadro.isError) {
    return (
      <p className="erro">
        {quadro.error.message} <Link to="/">Voltar aos quadros</Link>
      </p>
    )
  }

  const colunas = rascunho ?? quadro.data.colunas
  const tarefaArrastada = colunas.flatMap((c) => c.tarefas).find((t) => t.id === arrastandoId)

  /** Textos lidos por leitores de tela durante o arraste (o padrão do dnd-kit é em inglês). */
  const nomeDe = (alvoId: UniqueIdentifier) => {
    if (typeof alvoId === 'string' && alvoId.startsWith(PREFIXO_COLUNA)) {
      return `coluna ${colunas.find((c) => c.id === Number(alvoId.slice(PREFIXO_COLUNA.length)))?.nome ?? ''}`
    }
    return `tarefa ${colunas.flatMap((c) => c.tarefas).find((t) => t.id === Number(alvoId))?.titulo ?? ''}`
  }
  const acessibilidade = {
    screenReaderInstructions: {
      draggable: 'Para pegar uma tarefa, pressione Espaço. Use as setas para mover e Espaço de novo para soltar. Esc cancela.',
    },
    announcements: {
      onDragStart: ({ active }: DragStartEvent) => `Pegou a ${nomeDe(active.id)}.`,
      onDragOver: ({ active, over }: DragOverEvent) =>
        over ? `${nomeDe(active.id)} está sobre ${nomeDe(over.id)}.` : `${nomeDe(active.id)} fora de uma coluna.`,
      onDragEnd: ({ active, over }: DragEndEvent) =>
        over ? `${nomeDe(active.id)} solta junto de ${nomeDe(over.id)}.` : `${nomeDe(active.id)} solta fora do quadro.`,
      onDragCancel: ({ active }: DragEndEvent) => `Arraste cancelado. ${nomeDe(active.id)} voltou ao lugar.`,
    },
  }

  /** Coluna e índice de destino para o elemento sob o cursor (um cartão ou a área vazia de uma coluna). */
  function destino(cols: Coluna[], sobId: UniqueIdentifier) {
    if (typeof sobId === 'string' && sobId.startsWith(PREFIXO_COLUNA)) {
      const colunaId = Number(sobId.slice(PREFIXO_COLUNA.length))
      const coluna = cols.find((c) => c.id === colunaId)
      return coluna ? { colunaIndice: cols.indexOf(coluna), tarefaIndice: coluna.tarefas.length } : null
    }
    return localizar(cols, Number(sobId))
  }

  function aoComecar({ active }: DragStartEvent) {
    setArrastandoId(Number(active.id))
    setRascunho(quadro.data!.colunas)
  }

  /** Ao passar sobre OUTRA coluna, o cartão já muda de coluna no rascunho (a coluna abre espaço). */
  function aoPassar({ active, over }: DragOverEvent) {
    if (!over || !rascunho) return
    const origem = localizar(rascunho, Number(active.id))
    const alvo = destino(rascunho, over.id)
    if (!origem || !alvo || origem.colunaIndice === alvo.colunaIndice) return
    setRascunho(moverTarefa(rascunho, Number(active.id), rascunho[alvo.colunaIndice].id, alvo.tarefaIndice))
  }

  function aoSoltar({ active, over }: DragEndEvent) {
    const tarefaId = Number(active.id)
    let final = rascunho
    setArrastandoId(null)
    setRascunho(null)
    if (!over || !final) return

    // Reordenação dentro da mesma coluna.
    const origem = localizar(final, tarefaId)
    const alvo = destino(final, over.id)
    if (origem && alvo && origem.colunaIndice === alvo.colunaIndice && origem.tarefaIndice !== alvo.tarefaIndice) {
      const coluna = final[origem.colunaIndice]
      const tarefas = arrayMove(coluna.tarefas, origem.tarefaIndice, Math.min(alvo.tarefaIndice, coluna.tarefas.length - 1))
      final = final.map((c) => (c.id === coluna.id ? { ...c, tarefas } : c))
    }

    // Se terminou exatamente onde começou, não há nada para enviar.
    const antes = vizinhos(quadro.data!.colunas, tarefaId)
    const depois = vizinhos(final, tarefaId)
    const original = quadro.data!.colunas.flatMap((c) => c.tarefas).find((t) => t.id === tarefaId)
    if (!depois || !original || JSON.stringify(antes) === JSON.stringify(depois)) return

    mover.mutate({ tarefaId, movimento: { ...depois, versao: original.versao }, colunasNovas: final })
  }

  return (
    <section className="pagina-quadro">
      <div className="topo-quadro">
        <Link to="/" className="botao-texto">
          ← Quadros
        </Link>
        <h1>{quadro.data.titulo}</h1>
      </div>

      {aviso && (
        <p className="faixa-aviso" role="alert">
          {aviso}
        </p>
      )}

      <DndContext
        sensors={sensores}
        accessibility={acessibilidade}
        collisionDetection={closestCorners}
        onDragStart={aoComecar}
        onDragOver={aoPassar}
        onDragEnd={aoSoltar}
        onDragCancel={() => {
          setArrastandoId(null)
          setRascunho(null)
        }}
      >
        <div className="colunas">
          {colunas.map((coluna) => (
            <ColunaDoQuadro key={coluna.id} quadroId={id} coluna={coluna} aoMudar={recarregar} />
          ))}

          <div className="coluna coluna-nova">
            <FormularioRapido
              recolhido="+ Adicionar coluna"
              placeholder="Nome da coluna"
              rotuloBotao="Adicionar"
              aoEnviar={(nome) => criarColuna(id, nome).then(recarregar)}
            />
          </div>
        </div>

        {/* O cartão que "voa" sob o cursor enquanto é arrastado. */}
        <DragOverlay>
          {tarefaArrastada && (
            <div className="cartao cartao-arrastando">
              <ConteudoCartao tarefa={tarefaArrastada} />
            </div>
          )}
        </DragOverlay>
      </DndContext>
    </section>
  )
}
