import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { cadastrar, entrar } from '../../api/auth'
import { ErroApi } from '../../api/cliente'
import { Respingo } from '../../componentes/Ilustracoes'
import { useSessao } from './contexto'
import './auth.css'

interface Props {
  modo: 'entrar' | 'cadastrar'
}

const NOMES_DOS_CAMPOS: Record<string, string> = { email: 'E-mail', nome: 'Nome', senha: 'Senha' }

/** Telas de entrar e de criar conta (o mesmo formulário, com o campo "nome" só no cadastro). */
export function PaginaAcesso({ modo }: Props) {
  const { usuario, iniciar } = useSessao()
  const local = useLocation()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  // Já logado: volta para onde ia (ou para a lista de quadros).
  const destino = (local.state as { de?: string } | null)?.de ?? '/'
  if (usuario) return <Navigate to={destino} replace />

  const cadastro = modo === 'cadastrar'

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    setEnviando(true)
    setErro(null)
    try {
      iniciar(cadastro ? await cadastrar(nome, email, senha) : await entrar(email, senha))
    } catch (e) {
      if (e instanceof ErroApi && e.erros.length > 0) {
        setErro(e.erros.map((c) => `${NOMES_DOS_CAMPOS[c.campo] ?? c.campo} ${c.mensagem}`).join(' · '))
      } else {
        setErro(e instanceof Error ? e.message : 'Erro inesperado.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <section className="pagina-acesso">
      <form className="cartao-acesso" onSubmit={enviar}>
        <Respingo className="respingo-acesso" />
        <p className="rotulo-acesso">Laboratório · acesso restrito</p>
        <h1>{cadastro ? 'Criar conta' : 'Entrar'}</h1>

        {cadastro && (
          <label>
            Nome
            <input className="campo" value={nome} onChange={(e) => setNome(e.target.value)} required maxLength={100} autoComplete="name" />
          </label>
        )}
        <label>
          E-mail
          <input
            className="campo"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            autoComplete="email"
            autoFocus
          />
        </label>
        <label>
          Senha
          <input
            className="campo"
            type="password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            required
            minLength={cadastro ? 8 : undefined}
            maxLength={72}
            autoComplete={cadastro ? 'new-password' : 'current-password'}
          />
          {cadastro && <small>Mínimo de 8 caracteres.</small>}
        </label>

        {erro && (
          <p className="erro" role="alert">
            {erro}
          </p>
        )}

        <button className="botao" disabled={enviando}>
          {enviando ? 'Aguarde…' : cadastro ? 'Criar conta' : 'Entrar'}
        </button>

        <p className="troca-modo">
          {cadastro ? (
            <>
              Já tem conta? <Link to="/entrar">Entrar</Link>
            </>
          ) : (
            <>
              Primeira vez aqui? <Link to="/cadastro">Criar conta</Link>
            </>
          )}
        </p>
      </form>
    </section>
  )
}
