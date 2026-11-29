import { useState, type FormEvent } from 'react'
import { ErroApi } from '../../api/cliente'
import { editarTarefa, excluirTarefa, type Edicao } from '../../api/quadros'
import { BotaoConfirmar } from '../../componentes/BotaoConfirmar'
import { Dialogo } from '../../componentes/Dialogo'
import type { Prioridade, Tarefa } from '../../tipos/api'
import { PRIORIDADES } from './prazoEPrioridade'

interface Props {
  tarefa: Tarefa
  aoFechar: () => void
  /** Chamado depois de salvar ou excluir, para o quadro ser buscado de novo. */
  aoMudar: () => void
}

const formatoDataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/** Janela para editar título e descrição de uma tarefa, ou excluí-la. */
export function EditorTarefa({ tarefa, aoFechar, aoMudar }: Props) {
  const [titulo, setTitulo] = useState(tarefa.titulo)
  const [descricao, setDescricao] = useState(tarefa.descricao ?? '')
  const [prazo, setPrazo] = useState(tarefa.prazo)
  const [prioridade, setPrioridade] = useState<Prioridade>(tarefa.prioridade)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  /** Traduz o erro da API numa mensagem para a janela. */
  function tratar(e: unknown) {
    if (e instanceof ErroApi && e.codigo === 'CONFLITO_VERSAO') {
      setErro('Esta tarefa foi alterada em outro lugar. Feche a janela e abra de novo para ver a versão atual.')
      aoMudar()
    } else if (e instanceof ErroApi && e.erros.length > 0) {
      setErro(e.erros.map((c) => `${c.campo}: ${c.mensagem}`).join(' · '))
    } else {
      setErro(e instanceof Error ? e.message : 'Erro inesperado.')
    }
  }

  async function salvar(evento: FormEvent) {
    evento.preventDefault()
    // Envia só o que mudou: o PATCH da API trata campo ausente como "não alterar".
    const edicao: Edicao = { versao: tarefa.versao }
    if (titulo.trim() !== tarefa.titulo) edicao.titulo = titulo
    const novaDescricao = descricao.trim() === '' ? null : descricao
    if ((novaDescricao?.trim() ?? null) !== tarefa.descricao) edicao.descricao = novaDescricao
    if (prazo !== tarefa.prazo) edicao.prazo = prazo
    if (prioridade !== tarefa.prioridade) edicao.prioridade = prioridade
    if (Object.keys(edicao).length === 1) {
      // Só a versão: nada mudou.
      aoFechar()
      return
    }

    setSalvando(true)
    setErro(null)
    try {
      await editarTarefa(tarefa.id, edicao)
      aoMudar()
      aoFechar()
    } catch (e) {
      tratar(e)
    } finally {
      setSalvando(false)
    }
  }

  async function excluir() {
    setErro(null)
    try {
      await excluirTarefa(tarefa.id, tarefa.versao)
      aoMudar()
      aoFechar()
    } catch (e) {
      tratar(e)
    }
  }

  return (
    <Dialogo titulo="Tarefa" aoFechar={aoFechar}>
      <form className="editor-tarefa" onSubmit={salvar}>
        <label>
          Título
          <input className="campo" value={titulo} maxLength={200} required onChange={(e) => setTitulo(e.target.value)} />
        </label>
        <div className="linha-campos">
          <label>
            Prazo
            <input
              type="date"
              className="campo"
              required
              value={prazo}
              onChange={(e) => setPrazo(e.target.value)}
            />
          </label>
          <label>
            Prioridade
            <select
              className="campo"
              value={prioridade}
              onChange={(e) => setPrioridade(e.target.value as Prioridade)}
            >
              {PRIORIDADES.map((p) => (
                <option key={p.valor} value={p.valor}>
                  {p.rotulo}
                </option>
              ))}
            </select>
          </label>
        </div>
        <label>
          Descrição
          <textarea
            className="campo"
            rows={6}
            maxLength={5000}
            value={descricao}
            placeholder="Detalhes, links, anotações…"
            onChange={(e) => setDescricao(e.target.value)}
          />
        </label>

        <p className="metadados">
          Criada em {formatoDataHora.format(new Date(tarefa.criadoEm))} · atualizada em{' '}
          {formatoDataHora.format(new Date(tarefa.atualizadoEm))}
        </p>

        {erro && (
          <p className="erro" role="alert">
            {erro}
          </p>
        )}

        <footer className="acoes">
          <BotaoConfirmar rotulo="Excluir tarefa" aoConfirmar={excluir} />
          <button className="botao" disabled={salvando || !titulo.trim() || !prazo}>
            {salvando ? 'Salvando…' : 'Salvar'}
          </button>
        </footer>
      </form>
    </Dialogo>
  )
}
