import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { criarQuadro, listarQuadros } from '../../api/quadros'
import { FormularioRapido } from '../../componentes/FormularioRapido'
import './quadro.css'

const formatoData = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short' })

/** Tela inicial: os quadros do usuário e o formulário para criar um novo. */
export function ListaQuadros() {
  // useQuery busca a lista na API e guarda no cache com a chave ['quadros'].
  const quadros = useQuery({ queryKey: ['quadros'], queryFn: listarQuadros })
  const queryClient = useQueryClient()
  const navegar = useNavigate()

  // useMutation representa uma escrita. Ao terminar, invalida a lista para buscá-la de novo.
  const criar = useMutation({
    mutationFn: criarQuadro,
    onSuccess: (quadro) => {
      queryClient.invalidateQueries({ queryKey: ['quadros'] })
      navegar(`/quadros/${quadro.id}`)
    },
  })

  return (
    <section className="lista-quadros">
      <h1>Meus quadros</h1>

      <FormularioRapido placeholder="Nome do novo quadro" rotuloBotao="Criar quadro" aoEnviar={criar.mutateAsync} />

      {quadros.isPending && <p className="aviso">Carregando…</p>}
      {quadros.isError && <p className="erro">{quadros.error.message}</p>}
      {quadros.data?.length === 0 && <p className="aviso">Nenhum quadro ainda. Crie o primeiro acima.</p>}

      <ul className="grade-quadros">
        {quadros.data?.map((q) => (
          <li key={q.id}>
            <Link to={`/quadros/${q.id}`} className="cartao-quadro">
              <span className="codigo-caso">Caso {String(q.id).padStart(3, '0')}</span>
              <strong>{q.titulo}</strong>
              <small>Criado em {formatoData.format(new Date(q.criadoEm))}</small>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
