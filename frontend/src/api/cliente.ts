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
 * Respostas de erro viram ErroApi; quem chama recebe só respostas de sucesso.
 */
async function chamar(caminho: string, { metodo = 'GET', corpo }: Opcoes = {}): Promise<Response> {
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
  return resposta
}

/** Chamada com resposta JSON (ou nenhuma, no 204). */
export async function requisitar<T>(caminho: string, opcoes: Opcoes = {}): Promise<T> {
  const resposta = await chamar(caminho, opcoes)
  if (resposta.status === 204) {
    return undefined as T
  }
  return (await resposta.json()) as T
}

/**
 * Baixa um arquivo da API e entrega ao navegador como download.
 * Um simples <a href> não serviria: ele não manda o header Authorization. Por isso buscamos o arquivo
 * com fetch, criamos um endereço temporário para ele na memória (blob:) e clicamos num link invisível.
 */
export async function baixar(caminho: string, nomePadrao: string): Promise<void> {
  const resposta = await chamar(caminho)
  const nome = /filename="([^"]+)"/.exec(resposta.headers.get('Content-Disposition') ?? '')?.[1] ?? nomePadrao
  const endereco = URL.createObjectURL(await resposta.blob())
  const link = document.createElement('a')
  link.href = endereco
  link.download = nome
  link.click()
  // Dá um tempo para o navegador começar o download antes de liberar a memória.
  setTimeout(() => URL.revokeObjectURL(endereco), 1000)
}
