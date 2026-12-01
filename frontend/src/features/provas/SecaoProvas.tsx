import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { ErroApi } from '../../api/cliente'
import { criarProva, listarProvas } from '../../api/provas'
import { hojeIso } from '../quadro/prazoEPrioridade'
import { EditorProva } from './EditorProva'
import { ItemProva } from './ItemProva'
import './provas.css'

interface Props {
  quadroId: number
  avisar: (mensagem: string) => void
}

/**
 * Seção de provas abaixo das colunas. Provas não andam pelo kanban: só têm data.
 * "Próximas" vêm da mais perto para a mais longe; as que já passaram ficam em "Realizadas",
 * da mais recente para a mais antiga, recolhidas por padrão.
 */
export function SecaoProvas({ quadroId, avisar }: Props) {
  const queryClient = useQueryClient()
  const provas = useQuery({ queryKey: ['provas', quadroId], queryFn: () => listarProvas(quadroId) })
  const [abertaId, setAbertaId] = useState<number | null>(null)

  const recarregar = () => queryClient.invalidateQueries({ queryKey: ['provas', quadroId] })

  // Comparar texto AAAA-MM-DD funciona como comparar datas, sem converter nada.
  const hoje = hojeIso()
  const lista = provas.data ?? []
  const proximas = lista.filter((p) => p.data >= hoje)
  const realizadas = lista.filter((p) => p.data < hoje).reverse()
  const aberta = lista.find((p) => p.id === abertaId)

  return (
    <section className="secao-provas" aria-labelledby="titulo-provas">
      <header className="topo-provas">
        <h2 id="titulo-provas">Provas</h2>
        <span className="contador">{proximas.length}</span>
        <FormularioNovaProva aoCriar={(nova) => criarProva(quadroId, nova).then(recarregar)} />
      </header>

      {provas.isPending && <p className="aviso">Carregando…</p>}
      {provas.isError && <p className="erro">{provas.error.message}</p>}

      <div className="lista-provas">
        {provas.isSuccess && proximas.length === 0 && (
          <p className="aviso vazio-provas">Nenhuma prova marcada. Use “+ Adicionar prova” para agendar.</p>
        )}
        <ul>
          {proximas.map((p) => (
            <ItemProva key={p.id} prova={p} aoAbrir={setAbertaId} />
          ))}
        </ul>

        {realizadas.length > 0 && (
          // <details>: elemento nativo que abre e fecha sozinho, sem estado no React.
          <details className="provas-realizadas">
            <summary>Realizadas ({realizadas.length})</summary>
            <ul>
              {realizadas.map((p) => (
                <ItemProva key={p.id} prova={p} aoAbrir={setAbertaId} />
              ))}
            </ul>
          </details>
        )}
      </div>

      {aberta && (
        <EditorProva
          key={aberta.id}
          prova={aberta}
          aoFechar={() => setAbertaId(null)}
          aoMudar={() => {
            recarregar().catch(() => avisar('Não foi possível atualizar a lista de provas.'))
          }}
        />
      )}
    </section>
  )
}

/** "+ Adicionar prova": abre um formulário curto com título e data. Conteúdo e nota ficam no editor. */
function FormularioNovaProva({ aoCriar }: { aoCriar: (nova: { titulo: string; data: string }) => Promise<unknown> }) {
  const [aberto, setAberto] = useState(false)
  const [titulo, setTitulo] = useState('')
  const [data, setData] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  function fechar() {
    setAberto(false)
    setTitulo('')
    setData('')
    setErro(null)
  }

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    if (!titulo.trim() || !data) return
    setEnviando(true)
    setErro(null)
    try {
      await aoCriar({ titulo: titulo.trim(), data })
      fechar()
    } catch (e) {
      setErro(
        e instanceof ErroApi && e.erros.length > 0
          ? e.erros.map((c) => c.mensagem).join(' · ')
          : e instanceof Error
            ? e.message
            : 'Erro inesperado.',
      )
    } finally {
      setEnviando(false)
    }
  }

  if (!aberto) {
    return (
      <button type="button" className="botao-texto nova-prova-botao" onClick={() => setAberto(true)}>
        + Adicionar prova
      </button>
    )
  }

  return (
    <form className="nova-prova" onSubmit={enviar} onKeyDown={(e) => e.key === 'Escape' && fechar()}>
      <input
        className="campo"
        placeholder="Matéria ou nome da prova"
        aria-label="Título da prova"
        maxLength={200}
        autoFocus
        value={titulo}
        onChange={(e) => setTitulo(e.target.value)}
      />
      <input
        type="date"
        className="campo"
        aria-label="Data da prova"
        title="Data da prova"
        value={data}
        onChange={(e) => setData(e.target.value)}
      />
      <button type="button" className="botao-texto" onClick={fechar}>
        Cancelar
      </button>
      <button className="botao" disabled={enviando || !titulo.trim() || !data}>
        Agendar
      </button>
      {erro && <p className="erro">{erro}</p>}
    </form>
  )
}

