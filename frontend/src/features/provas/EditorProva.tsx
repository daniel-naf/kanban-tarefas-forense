import { useState, type FormEvent } from 'react'
import { ErroApi } from '../../api/cliente'
import { editarProva, excluirProva, type EdicaoProva } from '../../api/provas'
import { BotaoConfirmar } from '../../componentes/BotaoConfirmar'
import { Dialogo } from '../../componentes/Dialogo'
import type { Prova } from '../../tipos/api'

interface Props {
  prova: Prova
  aoFechar: () => void
  aoMudar: () => void
}

/** Nota como o usuário digita ("8,5" ou "8.5") → número. Vazio = sem nota. undefined = inválida. */
function lerNota(texto: string): number | null | undefined {
  const limpo = texto.trim().replace(',', '.')
  if (limpo === '') return null
  if (!/^\d{1,2}(\.\d{1,2})?$/.test(limpo)) return undefined
  const valor = Number(limpo)
  return valor >= 0 && valor <= 10 ? valor : undefined
}

const notaComoTexto = (nota: number | null) => (nota == null ? '' : String(nota).replace('.', ','))

/** Janela para editar uma prova: título, data, conteúdo e nota (que normalmente entra depois da prova). */
export function EditorProva({ prova, aoFechar, aoMudar }: Props) {
  const [titulo, setTitulo] = useState(prova.titulo)
  const [data, setData] = useState(prova.data)
  const [conteudo, setConteudo] = useState(prova.conteudo ?? '')
  const [nota, setNota] = useState(notaComoTexto(prova.nota))
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  const notaLida = lerNota(nota)

  function tratar(e: unknown) {
    if (e instanceof ErroApi && e.erros.length > 0) {
      setErro(e.erros.map((c) => `${c.campo}: ${c.mensagem}`).join(' · '))
    } else {
      setErro(e instanceof Error ? e.message : 'Erro inesperado.')
    }
  }

  async function salvar(evento: FormEvent) {
    evento.preventDefault()
    if (notaLida === undefined) return
    // Envia só o que mudou.
    const edicao: EdicaoProva = {}
    if (titulo.trim() !== prova.titulo) edicao.titulo = titulo
    if (data !== prova.data) edicao.data = data
    const novoConteudo = conteudo.trim() === '' ? null : conteudo
    if ((novoConteudo?.trim() ?? null) !== prova.conteudo) edicao.conteudo = novoConteudo
    if (notaLida !== prova.nota) edicao.nota = notaLida
    if (Object.keys(edicao).length === 0) {
      aoFechar()
      return
    }

    setSalvando(true)
    setErro(null)
    try {
      await editarProva(prova.id, edicao)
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
      await excluirProva(prova.id)
      aoMudar()
      aoFechar()
    } catch (e) {
      tratar(e)
    }
  }

  return (
    <Dialogo titulo="Prova" aoFechar={aoFechar}>
      <form className="editor-tarefa" onSubmit={salvar}>
        <label>
          Título
          <input className="campo" value={titulo} maxLength={200} required onChange={(e) => setTitulo(e.target.value)} />
        </label>
        <div className="linha-campos">
          <label>
            Data
            <input type="date" className="campo" required value={data} onChange={(e) => setData(e.target.value)} />
          </label>
          <label>
            {/* Num <span> só, para a dica ficar na mesma linha e o campo alinhar com o de Data. */}
            <span>
              Nota <small className="dica-campo">(0 a 10)</small>
            </span>
            <input
              className="campo"
              inputMode="decimal"
              placeholder="ex.: 8,5"
              value={nota}
              aria-invalid={notaLida === undefined}
              onChange={(e) => setNota(e.target.value)}
            />
          </label>
        </div>
        {notaLida === undefined && <p className="erro">A nota deve ser um número de 0 a 10, com até duas casas.</p>}
        <label>
          Conteúdo
          <textarea
            className="campo"
            rows={6}
            maxLength={5000}
            value={conteudo}
            placeholder="O que cai, capítulos, listas de exercícios…"
            onChange={(e) => setConteudo(e.target.value)}
          />
        </label>

        {erro && (
          <p className="erro" role="alert">
            {erro}
          </p>
        )}

        <footer className="acoes">
          <BotaoConfirmar rotulo="Excluir prova" aoConfirmar={excluir} />
          <button className="botao" disabled={salvando || !titulo.trim() || !data || notaLida === undefined}>
            {salvando ? 'Salvando…' : 'Salvar'}
          </button>
        </footer>
      </form>
    </Dialogo>
  )
}
