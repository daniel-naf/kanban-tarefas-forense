import { useInfiniteQuery } from '@tanstack/react-query'
import { buscarHistorico } from '../../api/quadros'
import { Dialogo } from '../../componentes/Dialogo'
import type { TipoEvento } from '../../tipos/api'
import { dataHoraCompleta, descreverEvento, quando } from './descricaoEvento'
import './historico.css'

interface Props {
  quadroId: number
  aoFechar: () => void
}

/** Ícone curto por tipo de evento, só para bater o olho. */
const MARCA: Record<TipoEvento, string> = {
  QUADRO_CRIADO: '＋',
  QUADRO_RENOMEADO: '✎',
  COLUNA_CRIADA: '＋',
  COLUNA_RENOMEADA: '✎',
  COLUNA_EXCLUIDA: '✕',
  TAREFA_CRIADA: '＋',
  TAREFA_EDITADA: '✎',
  TAREFA_MOVIDA: '→',
  TAREFA_EXCLUIDA: '✕',
  PROVA_CRIADA: '＋',
  PROVA_EDITADA: '✎',
  PROVA_EXCLUIDA: '✕',
}

/**
 * Painel lateral com o histórico do quadro, do mais recente para o mais antigo.
 * useInfiniteQuery guarda as páginas já carregadas e sabe pedir a próxima usando o cursor
 * que a própria API devolveu, em vez de calcularmos "página 2, página 3".
 */
export function PainelHistorico({ quadroId, aoFechar }: Props) {
  const historico = useInfiniteQuery({
    queryKey: ['historico', quadroId],
    queryFn: ({ pageParam }) => buscarHistorico(quadroId, pageParam),
    initialPageParam: null as string | null,
    getNextPageParam: (ultima) => ultima.proximoCursor,
    // Sempre busca de novo ao abrir o painel, para mostrar o que acabou de acontecer no quadro.
    gcTime: 0,
  })

  const eventos = historico.data?.pages.flatMap((p) => p.itens) ?? []

  return (
    <Dialogo titulo="Histórico" aoFechar={aoFechar} classe="dialogo-lateral">
      {historico.isPending && <p className="aviso">Carregando…</p>}
      {historico.isError && <p className="erro">{historico.error.message}</p>}
      {historico.isSuccess && eventos.length === 0 && <p className="aviso">Nada registrado ainda.</p>}

      <ol className="linha-do-tempo">
        {eventos.map((evento) => {
          const { texto, detalhe } = descreverEvento(evento)
          return (
            <li key={evento.id} className={`evento evento-${evento.tipo.toLowerCase().split('_')[1]}`}>
              <span className="marca-evento" aria-hidden="true">
                {MARCA[evento.tipo]}
              </span>
              <div>
                <p className="texto-evento">{texto}</p>
                {detalhe && <p className="detalhe-evento">{detalhe}</p>}
                <time dateTime={evento.criadoEm} title={dataHoraCompleta(evento.criadoEm)}>
                  {quando(evento.criadoEm)}
                </time>
              </div>
            </li>
          )
        })}
      </ol>

      {historico.hasNextPage && (
        <button
          type="button"
          className="botao-secundario carregar-mais"
          disabled={historico.isFetchingNextPage}
          onClick={() => historico.fetchNextPage()}
        >
          {historico.isFetchingNextPage ? 'Carregando…' : 'Carregar mais'}
        </button>
      )}
    </Dialogo>
  )
}
