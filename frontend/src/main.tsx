import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import App from './App.tsx'
import { ProvedorSessao } from './features/auth/ProvedorSessao'
import './temas/forense.css'
import './temas/claro.css'
import './temas/base.css'
import { aplicarTema, temaSalvo } from './temas/tema'

// Aplica o tema salvo antes do primeiro desenho da tela, para não piscar no tema errado.
aplicarTema(temaSalvo())

// Guarda em memória as respostas da API (cache) e sabe quando buscá-las de novo.
const queryClient = new QueryClient({
  defaultOptions: {
    queries: { retry: 1, staleTime: 5_000 },
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ProvedorSessao>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </ProvedorSessao>
    </QueryClientProvider>
  </StrictMode>,
)
