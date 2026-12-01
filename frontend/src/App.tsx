import { Link, Route, Routes } from 'react-router'
import { useSessao } from './features/auth/contexto'
import { PaginaAcesso } from './features/auth/PaginaAcesso'
import { RotaProtegida } from './features/auth/RotaProtegida'
import { ListaQuadros } from './features/quadro/ListaQuadros'
import { PaginaQuadro } from './features/quadro/PaginaQuadro'

/** Moldura do app (cabeçalho) e as rotas: cada URL mostra um componente. */
export default function App() {
  const { usuario, sair } = useSessao()

  return (
    <div className="app">
      <header className="cabecalho">
        <Link to="/" className="marca">
          Kanban <span>Forense</span>
        </Link>
        {usuario && (
          <div className="usuario-logado">
            <span>{usuario.nome}</span>
            <button type="button" className="botao-texto" onClick={sair}>
              Sair
            </button>
          </div>
        )}
      </header>
      <main className="conteudo">
        <Routes>
          <Route path="/entrar" element={<PaginaAcesso modo="entrar" />} />
          <Route path="/cadastro" element={<PaginaAcesso modo="cadastrar" />} />
          <Route
            path="/"
            element={
              <RotaProtegida>
                <ListaQuadros />
              </RotaProtegida>
            }
          />
          <Route
            path="/quadros/:id"
            element={
              <RotaProtegida>
                <PaginaQuadro />
              </RotaProtegida>
            }
          />
          <Route path="*" element={<p className="aviso">Página não encontrada.</p>} />
        </Routes>
      </main>
    </div>
  )
}
