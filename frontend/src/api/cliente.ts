import type { ErroCampo, Problema } from '../tipos/api'
import { EVENTO_SESSAO_ENCERRADA, limparSessao, lerSessao } from './sessao'

/** Erro devolvido pela API, já com o `codigo` estável para a tela decidir o que fazer. */
export class ErroApi extends Error {
  readonly status: number
  readonly codigo: string
  readonly erros: ErroCampo[]

  constructor(status: number, codigo: string, mensagem: string, erros: ErroCampo[] = []) {
    super(mensagem)
    this.status = status
    this.codigo = codigo
    this.erros = erros
  }
}

interface Opcoes {
  metodo?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  corpo?: unknown
}

/**
 * Único ponto do front que faz chamadas HTTP: é só aqui que o token entra no header Authorization.
 * Um 401 numa rota protegida encerra a sessão e avisa o app, que volta para a tela de entrar.
 */
export async function requisitar<T>(caminho: string, { metodo = 'GET', corpo }: Opcoes = {}): Promise<T> {
  const cabecalhos: Record<string, string> = {}
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json'
  const sessao = lerSessao()
  if (sessao) cabecalhos.Authorization = `Bearer ${sessao.token}`

  const resposta = await fetch(`/api${caminho}`, {
    method: metodo,
    headers: cabecalhos,
    body: corpo === undefined ? undefined : JSON.stringify(corpo),
  })

  if (resposta.status === 401 && !caminho.startsWith('/auth/')) {
    limparSessao()
    window.dispatchEvent(new Event(EVENTO_SESSAO_ENCERRADA))
  }

  if (!resposta.ok) {
    const problema = (await resposta.json().catch(() => null)) as Problema | null
    throw new ErroApi(
      resposta.status,
      problema?.codigo ?? 'ERRO_DESCONHECIDO',
      problema?.detail ?? 'Não foi possível falar com o servidor.',
      problema?.erros ?? [],
    )
  }
  if (resposta.status === 204) {
    return undefined as T
  }
  return (await resposta.json()) as T
}
