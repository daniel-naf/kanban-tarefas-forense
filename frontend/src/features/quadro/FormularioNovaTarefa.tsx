import { useState, type FormEvent } from 'react'
import { ErroApi } from '../../api/cliente'
import type { NovaTarefa } from '../../api/quadros'
import type { Prioridade } from '../../tipos/api'
import { hojeIso, PRIORIDADES } from './prazoEPrioridade'

interface Props {
  colunaId: number
  aoCriar: (nova: NovaTarefa) => Promise<unknown>
}

/** "+ Adicionar tarefa" que se abre num formulário com título, prazo e prioridade (todos obrigatórios). */
export function FormularioNovaTarefa({ colunaId, aoCriar }: Props) {
  const [aberto, setAberto] = useState(false)
  const [titulo, setTitulo] = useState('')
  const [prazo, setPrazo] = useState('')
  // '' = nada escolhido ainda: força o usuário a decidir a prioridade.
  const [prioridade, setPrioridade] = useState<Prioridade | ''>('')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  const completo = titulo.trim() !== '' && prazo !== '' && prioridade !== ''

  function fechar() {
    setAberto(false)
    setTitulo('')
    setPrazo('')
    setPrioridade('')
    setErro(null)
  }

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    // Checar a prioridade aqui também deixa o TypeScript saber que ela não é mais ''.
    if (prioridade === '' || !titulo.trim() || !prazo) return
    setEnviando(true)
    setErro(null)
    try {
      await aoCriar({ colunaId, titulo: titulo.trim(), prazo, prioridade })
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
      <button type="button" className="botao-texto" onClick={() => setAberto(true)}>
        + Adicionar tarefa
      </button>
    )
  }

  return (
    <form className="nova-tarefa" onSubmit={enviar} onKeyDown={(e) => e.key === 'Escape' && fechar()}>
      <input
        className="campo"
        placeholder="Título da tarefa"
        aria-label="Título da tarefa"
        maxLength={200}
        autoFocus
        value={titulo}
        onChange={(e) => setTitulo(e.target.value)}
      />
      <div className="linha-campos">
        <input
          type="date"
          className="campo"
          aria-label="Prazo"
          title="Prazo"
          min={hojeIso()}
          value={prazo}
          onChange={(e) => setPrazo(e.target.value)}
        />
        <select
          className="campo"
          aria-label="Prioridade"
          value={prioridade}
          onChange={(e) => setPrioridade(e.target.value as Prioridade)}
        >
          <option value="" disabled>
            Prioridade…
          </option>
          {PRIORIDADES.map((p) => (
            <option key={p.valor} value={p.valor}>
              {p.rotulo}
            </option>
          ))}
        </select>
      </div>
      {erro && <p className="erro">{erro}</p>}
      <div className="linha-botoes">
        <button type="button" className="botao-texto" onClick={fechar}>
          Cancelar
        </button>
        <button className="botao" disabled={enviando || !completo}>
          Adicionar
        </button>
      </div>
    </form>
  )
}
