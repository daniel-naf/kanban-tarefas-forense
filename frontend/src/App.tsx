import { Link, Route, Routes } from 'react-router'
import { ListaQuadros } from './features/quadro/ListaQuadros'
import { PaginaQuadro } from './features/quadro/PaginaQuadro'

/** Moldura do app (cabeçalho) e as rotas: cada URL mostra um componente. */
export default function App() {
  return (
    <div className="app">
      <header className="cabecalho">
        <Link to="/" className="marca">
          Kanban <span>Forense</span>
        </Link>
      </header>
      <main className="conteudo">
        <Routes>
          <Route path="/" element={<ListaQuadros />} />
          <Route path="/quadros/:id" element={<PaginaQuadro />} />
          <Route path="*" element={<p className="aviso">Página não encontrada.</p>} />
        </Routes>
      </main>
    </div>
  )
}
