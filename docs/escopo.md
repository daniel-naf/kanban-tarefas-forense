# Escopo

Kanban **pessoal** de tarefas com visual inspirado em laboratório forense. O domínio é o de tarefas comuns; o tema forense é **apenas estético** — não há regras de perícia (laudos, cadeia de custódia, evidências).

Back-end em **Jakarta Servlet puro** (Tomcat embutido, sem Spring), PostgreSQL e front-end React.

## Dentro do escopo (MVP, entregue na v1.0.0)

| Módulo          | Entrega                                                                                                               |
|-----------------|-----------------------------------------------------------------------------------------------------------------------|
| Autenticação    | Registro, login, `GET /api/usuarios/me`. Senha com BCrypt, token JWT. Cada usuário só enxerga os próprios dados.      |
| Quadros         | Criar (já com 3 colunas padrão), listar, detalhar com colunas e tarefas, renomear, excluir.                           |
| Colunas         | Criar, renomear, excluir (somente vazia).                                                                             |
| Tarefas         | Criar e editar título, descrição, **prazo** e **prioridade** (os dois obrigatórios); mover entre colunas e dentro da coluna; excluir. |
| Ordenação       | Posição numérica com espaçamento e reindexação ([ADR 001](adr/001-posicao-com-espacamento.md)).                       |
| Concorrência    | Versão por tarefa, conflito vira `409` ([ADR 002](adr/002-controle-otimista-por-versao.md)).                          |
| Histórico       | Evento gravado na mesma transação de cada escrita; listagem paginada por cursor.                                      |
| Exportação      | CSV em streaming, pronto para Excel pt-BR ([ADR 003](adr/003-exportacao-csv-em-streaming.md)).                        |
| Front-end       | Login/registro, lista de quadros, quadro com arrastar e soltar, painel de histórico, botão de exportar, tema forense.  |
| Provas          | Seção por quadro, fora do kanban: data, conteúdo e nota (decisão 16). Entrou no MVP a pedido, durante o desenvolvimento. |
| Testes          | Unitários (posição, CSV, JWT) e integração com PostgreSQL real via Testcontainers.                                    |
| Entrega         | Uma imagem Docker servindo API e front, publicada em https://kanban-forense.onrender.com (decisão 13).              |

## Fora do escopo

- Compartilhar quadros, convidar usuários, papéis e permissões.
- Recuperação de senha, confirmação de e-mail, login social, refresh token.
- Anexos, comentários, responsáveis, checklists.
- Reordenar colunas, arquivar tarefas, lixeira/desfazer exclusão.
- Importar CSV ou exportar em outros formatos.
- Notificações, app mobile, limite de tentativas de login.

## Próximos passos (depois da v1.0.0)

- **Etiquetas por matéria** (prioridade para 2027): etiquetas com nome e cor, várias por tarefa, e filtro do quadro por etiqueta.
- Tempo real entre abas (SSE).
- Estatísticas do quadro (tarefas por coluna, concluídas por semana).
- ~~Tema alternativo~~: entregue junto com o tema forense (tema claro, com alternância no cabeçalho).
- Reordenar colunas.

## Decisões consolidadas

| #  | Tema                         | Decisão                                                                                                                                                       |
|----|------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1  | Framework do back-end        | Jakarta Servlet 6.1 sobre **Tomcat 11 embutido**, sem Spring. Um único servlet front-controller em `/api/*` com roteador próprio ([ADR 004](adr/004-servlet-sem-framework.md)). |
| 2  | Acesso a dados               | **JDBC puro** + HikariCP, sem JPA. Transações explícitas ([ADR 005](adr/005-jdbc-sem-orm.md)).                                                                |
| 3  | Endpoints que faltavam       | Adicionados `DELETE /api/tarefas/{id}`, `PATCH /api/colunas/{id}`, `DELETE /api/colunas/{id}`, `GET /api/usuarios/me`. Reordenar colunas fica para os extras. |
| 4  | Colunas padrão               | Todo quadro nasce com *A fazer*, *Em andamento* e *Concluído*. Colunas podem ser criadas, renomeadas e excluídas depois.                                      |
| 5  | Bloqueio × versão            | Convivem: o cliente envia `versao` em toda escrita de tarefa. Toda escrita trava a tarefa (`FOR UPDATE`) e confere a versão; mover trava antes a coluna destino ([ADR 002](adr/002-controle-otimista-por-versao.md)). |
| 6  | Tipos de evento              | 12 tipos fixos (9 de quadro, coluna e tarefa; 3 de prova), com `dados` definidos em [api.md](api.md#tipos-de-evento). O título da tarefa é copiado no evento para o histórico sobreviver à exclusão.     |
| 7  | Colunas do CSV               | `id; titulo; descricao; coluna; ordem; prazo; prioridade; criado_em; atualizado_em`. Separador `;` por padrão (Excel pt-BR), datas no fuso `America/Sao_Paulo`.                  |
| 8  | Exclusões                    | Exclusão física. Quadro remove colunas, tarefas e eventos em cascata. Coluna só é excluída se vazia (`409`). Tarefa excluída mantém seus eventos (`tarefa_id` vira `NULL`). |
| 9  | JWT                          | HS256, expiração de 8 h, sem refresh. Enviado em `Authorization: Bearer`. Front guarda em `localStorage` (compartilhado entre abas) ([ADR 006](adr/006-autenticacao-jwt-stateless.md)). |
| 10 | Formato de erro              | `application/problem+json` (RFC 9457) com campo extra `codigo`.                                                                                               |
| 11 | Build                        | Maven, gerando um JAR executável (`maven-shade-plugin`).                                                                                                      |
| 12 | Java                         | **Java 25 (LTS)** — é o JDK instalado e a LTS atual.                                                                                                          |
| 13 | Deploy                       | Uma imagem Docker: Tomcat serve a API em `/api` e o build do front em `/`. Mesma origem, sem CORS. App no **Render** (plano grátis, deploy pelo Dockerfile) e banco no **Neon** (o PostgreSQL grátis do Render expira em 30 dias; o do Neon não). Um workflow do GitHub acessa o site a cada 10 min para o Render não dormir. |
| 14 | IDs                          | `bigint` identity. A posse é sempre verificada; recurso de outro usuário responde `404`.                                                                     |
| 15 | Prazo e prioridade           | Obrigatórios em toda tarefa. Prazo é só a data (`date`); prioridade é `BAIXA`, `MEDIA`, `ALTA` ou `URGENTE`. O cartão mostra a prioridade e o prazo (atrasada, hoje, amanhã, esta semana). A ordem dentro da coluna continua manual (arrastar). |
| 16 | Provas                       | Ficam **fora do kanban**, numa seção abaixo das colunas de cada quadro: título, data, conteúdo opcional e nota opcional (0 a 10, até duas casas). Sem coluna, posição nem versão. Depois da data, aparecem em "Realizadas". Criar, editar e excluir geram eventos no histórico. |

## Pré-requisitos da máquina

| Ferramenta     | Uso                                                        |
|----------------|------------------------------------------------------------|
| JDK 25         | compilar e rodar o back-end                                |
| Docker Desktop | PostgreSQL local (`docker compose`) e testes de integração |
| Node.js 22+    | front-end (Vite)                                           |

O Maven não precisa ser instalado: vem pelo wrapper (`mvnw`) do repositório.

## Critérios de pronto do MVP

- Todos os endpoints de [api.md](api.md) implementados e cobertos por teste de integração.
- Dois usuários não conseguem ler nem alterar dados um do outro (teste dedicado).
- Mover com versão desatualizada devolve `409` e o front restaura o estado.
- Exportar um quadro com 10 000 tarefas não aumenta o uso de memória de forma proporcional.
- Aplicação publicada e acessível por URL.
