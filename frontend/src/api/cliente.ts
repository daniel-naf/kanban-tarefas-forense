import type { ErroCampo, Problema } from '../tipos/api'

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
 * Único ponto do front que faz chamadas HTTP. Quando a autenticação chegar,
 * é só aqui que o header Authorization será acrescentado.
 */
export async function requisitar<T>(caminho: string, { metodo = 'GET', corpo }: Opcoes = {}): Promise<T> {
  const resposta = await fetch(`/api${caminho}`, {
    method: metodo,
    headers: corpo === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: corpo === undefined ? undefined : JSON.stringify(corpo),
  })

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
