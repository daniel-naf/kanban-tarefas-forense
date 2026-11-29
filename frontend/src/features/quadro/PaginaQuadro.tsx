import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { buscarQuadro, criarColuna } from '../../api/quadros'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import { ColunaDoQuadro } from './ColunaDoQuadro'
import './quadro.css'

/** Um quadro: colunas lado a lado, cada uma com seus cartões. */
export function PaginaQuadro() {
  const id = Number(useParams().id)
  const queryClient = useQueryClient()
  const quadro = useQuery({ queryKey: ['quadro', id], queryFn: () => buscarQuadro(id) })

  /** Busca o quadro de novo depois de qualquer escrita. */
  const recarregar = () => queryClient.invalidateQueries({ queryKey: ['quadro', id] })

  if (quadro.isPending) return <p className="aviso">Carregando…</p>
  if (quadro.isError) {
    return (
      <p className="erro">
        {quadro.error.message} <Link to="/">Voltar aos quadros</Link>
      </p>
    )
  }

  return (
    <section className="pagina-quadro">
      <div className="topo-quadro">
        <Link to="/" className="botao-texto">
          ← Quadros
        </Link>
        <h1>{quadro.data.titulo}</h1>
      </div>

      <div className="colunas">
        {quadro.data.colunas.map((coluna) => (
          <ColunaDoQuadro key={coluna.id} quadroId={id} coluna={coluna} aoMudar={recarregar} />
        ))}

        <div className="coluna coluna-nova">
          <FormularioRapido
            recolhido="+ Adicionar coluna"
            placeholder="Nome da coluna"
            rotuloBotao="Adicionar"
            aoEnviar={(nome) => criarColuna(id, nome).then(recarregar)}
          />
        </div>
      </div>
    </section>
  )
}
