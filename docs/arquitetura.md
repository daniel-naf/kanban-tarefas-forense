# Arquitetura

Kanban pessoal de tarefas com visual inspirado em laboratório forense. O domínio é o de tarefas comuns; o tema é apenas estético. Escopo e decisões consolidadas em [escopo.md](escopo.md); contrato HTTP em [api.md](api.md).

## Visão geral

```mermaid
flowchart LR
    U[Usuário] --> F[Front-end React]
    F -- JSON + Bearer JWT --> T[Tomcat embutido]
    subgraph JAR executável
      T --> FJ[FiltroJwt]
      FJ --> AS[ApiServlet /api/*]
      AS --> RT[Roteador]
      RT --> RC[Recursos]
      RC --> SV[Services]
      SV --> DAO[DAOs JDBC]
      T --> ST[DefaultServlet / → build do front]
    end
    DAO --> HK[HikariCP] --> DB[(PostgreSQL)]
    FW[Flyway] -. migra na inicialização .-> DB
```

- **Servidor**: Tomcat 11 embutido (Jakarta Servlet 6.1), iniciado por `Aplicacao.main()`. Sem Spring ([ADR 004](adr/004-servlet-sem-framework.md)).
- **Entrada HTTP**: um único `ApiServlet` mapeado em `/api/*` recebe tudo e delega a um `Roteador` (método + padrão de caminho → handler). Erros viram `application/problem+json` num único ponto.
- **Segurança**: `FiltroJwt` em `/api/*` valida o token e, se válido, coloca o `usuarioId` como atributo da requisição. Rotas protegidas pedem `req.usuarioId()`, que responde `401` sem usuário; `/auth/*` e `/saude` são públicas.
- **Camadas**: recurso (HTTP, DTOs) → service (regras e transação) → DAO (SQL). Injeção de dependências manual, montada em `Aplicacao`.
- **Banco**: PostgreSQL 16, JDBC puro com HikariCP ([ADR 005](adr/005-jdbc-sem-orm.md)); esquema versionado com Flyway, aplicado ao subir a aplicação.
- **JSON**: Jackson 2 (o mesmo usado internamente pelo jjwt).
- **Front-end**: React + Vite + TypeScript, dnd-kit (arrastar e soltar), TanStack Query (cache e atualização otimista), React Router. Em desenvolvimento, o Vite faz proxy de `/api` para `localhost:8080`; em produção, o próprio Tomcat serve o `dist/`. Mesma origem nos dois casos, então não há CORS.

## Dependências

Versões estáveis conferidas no Maven Central e no npm em 29/11/2026.

### Back-end (`backend/pom.xml`)

| Artefato                                       | Versão  | Papel                                    |
|------------------------------------------------|---------|------------------------------------------|
| `org.apache.tomcat.embed:tomcat-embed-core`    | 11.0.29 | servidor + API Servlet 6.1               |
| `com.fasterxml.jackson:jackson-bom`            | 2.23.0  | JSON (`databind`, `datatype-jsr310`)     |
| `io.jsonwebtoken:jjwt-*`                       | 0.13.0  | emissão e validação de JWT               |
| `at.favre.lib:bcrypt`                          | 0.10.2  | hash de senha                            |
| `org.postgresql:postgresql`                    | 42.7.15 | driver JDBC                              |
| `com.zaxxer:HikariCP`                          | 7.1.0   | pool de conexões                         |
| `org.flywaydb:flyway-core` + `-database-postgresql` | 13.13.0 | migrações                           |
| `org.slf4j:slf4j-api` / `ch.qos.logback:logback-classic` | 2.0.20 / 1.6.8 | logs                     |
| `org.junit:junit-bom`                          | 6.1.3   | testes                                   |
| `org.assertj:assertj-core`                     | 3.27.7  | asserções                                |
| `org.testcontainers:testcontainers-bom`        | 2.0.5   | PostgreSQL real nos testes de integração |

### Front-end (`frontend/package.json`, semana 5)

| Pacote                                   | Versão   |
|------------------------------------------|----------|
| `react`, `react-dom`                     | 19.3.1   |
| `react-router`                           | 8.5.3    |
| `@tanstack/react-query`                  | 5.108.4  |
| `@dnd-kit/core` / `@dnd-kit/sortable`    | 6.3.1 / 10.0.0 |
| `vite` / `@vitejs/plugin-react`          | 8.4.0 / 6.3.0 |
| `typescript`                             | 7.0.2    |

`@dnd-kit/react` (0.5.x) é a nova API do dnd-kit, mas ainda está abaixo de 1.0; ficamos com `core` + `sortable`.

## Modelo de dados

Migrações: [`V1__esquema_inicial.sql`](../backend/src/main/resources/db/migration/V1__esquema_inicial.sql) , [`V2__prazo_e_prioridade.sql`](../backend/src/main/resources/db/migration/V2__prazo_e_prioridade.sql) e [`V3__provas.sql`](../backend/src/main/resources/db/migration/V3__provas.sql).

| Tabela    | Campos principais                                                                               | Observações                                                       |
|-----------|-------------------------------------------------------------------------------------------------|-------------------------------------------------------------------|
| `usuario` | id, email, senha_hash, nome, criado_em                                                          | E-mail único sem diferenciar maiúsculas; senha com BCrypt          |
| `quadro`  | id, usuario_id, titulo, criado_em                                                               | Isolamento por usuário                                            |
| `coluna`  | id, quadro_id, nome, posicao, criado_em                                                         | Nasce com A fazer, Em andamento, Concluído                        |
| `tarefa`  | id, quadro_id, coluna_id, titulo, descricao, prazo (date), prioridade, posicao, versao, criado_em, atualizado_em | FK composta garante que a coluna é do mesmo quadro; prazo e prioridade obrigatórios |
| `prova`   | id, quadro_id, titulo, data (date), conteudo, nota (numeric 0–10), criado_em, atualizado_em      | Fora do kanban: sem coluna nem posição; nota preenchida depois     |
| `evento`  | id, quadro_id, usuario_id, tarefa_id (nullable), tipo, dados (jsonb), criado_em                 | `tarefa_id` vira `NULL` se a tarefa for excluída; eventos de prova levam o id em `dados` |

```mermaid
erDiagram
    USUARIO ||--o{ QUADRO : possui
    QUADRO ||--o{ COLUNA : contem
    QUADRO ||--o{ TAREFA : contem
    COLUNA ||--o{ TAREFA : agrupa
    QUADRO ||--o{ PROVA : agenda
    QUADRO ||--o{ EVENTO : registra
    TAREFA |o--o{ EVENTO : referencia
```

Excluir um quadro remove colunas, tarefas, provas e eventos em cascata. Excluir um usuário remove seus quadros.

## Endpoints

Contrato completo, com corpos e erros, em [api.md](api.md).

| Método | Rota                               | Descrição                                   |
|--------|------------------------------------|---------------------------------------------|
| POST   | `/api/auth/registro`               | Cria usuário e devolve token                |
| POST   | `/api/auth/login`                  | Devolve token                               |
| GET    | `/api/usuarios/me`                 | Usuário autenticado                         |
| GET    | `/api/saude`                       | Health check (público)                      |
| GET    | `/api/quadros`                     | Lista quadros do usuário                    |
| POST   | `/api/quadros`                     | Cria quadro com 3 colunas padrão            |
| GET    | `/api/quadros/{id}`                | Quadro com colunas e tarefas                |
| PUT    | `/api/quadros/{id}`                | Renomeia quadro                             |
| DELETE | `/api/quadros/{id}`                | Remove quadro                               |
| POST   | `/api/quadros/{id}/colunas`        | Cria coluna no fim                          |
| PATCH  | `/api/colunas/{id}`                | Renomeia coluna                             |
| DELETE | `/api/colunas/{id}`                | Remove coluna vazia                         |
| POST   | `/api/quadros/{id}/tarefas`        | Cria tarefa no fim de uma coluna            |
| PATCH  | `/api/tarefas/{id}`                | Edita título/descrição                      |
| POST   | `/api/tarefas/{id}/mover`          | Move tarefa (coluna destino + vizinhos)     |
| DELETE | `/api/tarefas/{id}`                | Remove tarefa                               |
| GET    | `/api/quadros/{id}/provas`         | Provas do quadro, por data                  |
| POST   | `/api/quadros/{id}/provas`         | Agenda prova                                |
| PATCH  | `/api/provas/{id}`                 | Edita título/data/conteúdo/nota             |
| DELETE | `/api/provas/{id}`                 | Remove prova                                |
| GET    | `/api/quadros/{id}/historico`      | Histórico paginado por cursor               |
| GET    | `/api/quadros/{id}/exportar.csv`   | Exporta tarefas em CSV                      |

## Fluxo: mover uma tarefa

1. O front aplica a mudança na tela imediatamente (atualização otimista) e envia `colunaId`, `anteriorId`, `proximoId` e a `versao` que conhece.
2. A API abre uma transação e bloqueia, nesta ordem, a **coluna destino** e a **tarefa** com `SELECT ... FOR UPDATE`. A ordem fixa evita deadlock.
3. Se a `versao` enviada difere da atual → `409 CONFLITO_VERSAO`. Se os vizinhos não estão na coluna destino ou estão fora de ordem → `409 VIZINHOS_INVALIDOS`.
4. O `PosicaoService` calcula a nova posição (reindexando a coluna se necessário), a tarefa é atualizada com `versao = versao + 1` e um evento `TAREFA_MOVIDA` é inserido.
5. Commit e resposta com a tarefa atualizada. Em erro, o front restaura o estado anterior e recarrega o quadro.

## Estrutura de pastas

```
kanban-tarefas-forense/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/danielnaf/laboratorio/
│       │   │   ├── Aplicacao.java  main: Flyway, pool, Tomcat e montagem das dependências
│       │   │   ├── infra/          Config (variáveis de ambiente), Banco, Transacao, Json
│       │   │   │   └── http/       ApiServlet, Roteador, Requisicao, Resposta (JSON ou arquivo em streaming), Servidor
│       │   │   ├── erro/           ApiException e conversão para problem+json
│       │   │   ├── seguranca/      FiltroJwt, JwtService, SenhaService
│       │   │   ├── auth/           AuthRecurso (registro, login) e DTOs
│       │   │   ├── usuario/        Usuario, UsuarioDao, UsuarioRecurso (/me)
│       │   │   ├── quadro/         quadros e colunas: recurso, service, DAOs, DTOs
│       │   │   ├── tarefa/         tarefas e PosicaoService
│       │   │   ├── prova/          provas (fora do kanban): recurso, service, DAO, DTOs
│       │   │   ├── historico/      TipoEvento, EventoDao, HistoricoService (cursor), HistoricoRecurso
│       │   │   └── exportacao/     ExportacaoService, ExportacaoRecurso, CsvWriter
│       │   └── resources/
│       │       ├── db/migration/   migrações Flyway
│       │       └── logback.xml
│       └── test/java/com/danielnaf/laboratorio/
│           ├── **/*Test.java       unitários (surefire)
│           └── **/*IT.java         integração (failsafe + Testcontainers)
├── frontend/
│   └── src/
│       ├── api/           cliente HTTP (único ponto que conhece as URLs)
│       ├── features/      auth, quadro, provas, historico (o botão de exportar fica no quadro)
│       ├── temas/         base.css (estrutura), forense.css (padrão), claro.css e tema.ts (troca e persistência)
│       ├── componentes/   componentes genéricos
│       └── tipos/         tipos TypeScript da API
├── docs/
├── .env.example
└── docker-compose.yml
```

O código é organizado **por feature**, não por camada: tudo que pertence a tarefas fica em `tarefa/`.

## Temas

Nenhum componente usa cor fixa: tudo vem de variáveis CSS (`--cor-fundo`, `--cor-destaque`, `--prioridade-alta`...). `forense.css` define os valores do tema escuro (padrão, em `:root`) e `claro.css` os do claro (`[data-tema='claro']`). Trocar de tema é só mudar o atributo `data-tema` do `<html>`; o React não redesenha nada. A escolha fica no `localStorage` (`kanban-forense.tema`), é aplicada em `main.tsx` antes do primeiro desenho e acompanha outras abas pelo evento `storage`. O tema forense é só estético: os desenhos (gota, respingo, favicon) são próprios do projeto.

## Configuração

Lida de variáveis de ambiente (modelo em [`.env.example`](../.env.example)):

| Variável                 | Padrão                                         | Uso                              |
|--------------------------|------------------------------------------------|----------------------------------|
| `PORTA`                  | `8080`                                         | porta HTTP                       |
| `DB_URL`                 | `jdbc:postgresql://localhost:5432/kanban_forense` | conexão                       |
| `DB_USUARIO` / `DB_SENHA`| `kanban` / `kanban`                            | credenciais do banco             |
| `JWT_SEGREDO`            | — (obrigatória)                                | chave HS256, Base64, ≥ 32 bytes  |
| `JWT_EXPIRACAO_MINUTOS`  | `480`                                          | validade do token                |
| `FRONTEND_DIR`           | — (opcional; `/app/frontend` na imagem)        | pasta do `dist/` servida em `/`  |
| `CADASTRO_ABERTO`        | `true`                                         | `false` recusa novos cadastros   |
| `PORT`                   | —                                              | porta, se `PORTA` não vier (Render) |
| `DATABASE_URL`           | —                                              | `postgres://usuario:senha@host/banco`, usada se `DB_URL` não vier (Render, Neon) |

## Testes

- **Unitários** (`*Test`, `mvn test`): `PosicaoService`, `CsvWriter` (escape e proteção contra fórmula), cursor e limite do `HistoricoService`, `JwtService`, `SenhaService`, `Roteador`.
- **Integração** (`*IT`, `mvn verify`): PostgreSQL 16, Flyway aplicado, Tomcat embutido em porta aleatória e chamadas com `java.net.http.HttpClient`. Inclui o teste de isolamento entre dois usuários e o de conflito de versão. O banco vem do `BancoTeste`: se `TESTE_DB_URL` (e `TESTE_DB_USUARIO`/`TESTE_DB_SENHA`) estiver definida, usa esse PostgreSQL, **apagando o schema `public`**; senão, sobe um contêiner com Testcontainers; sem Docker, os testes são pulados.
- **Usuário nos testes**: os `*IT` usam o `FiltroJwt` real e tokens emitidos com um segredo de teste (`ApiTeste`); o BCrypt roda com custo 4 para ser rápido.

## Cronograma

| Etapa | Entrega                                                                   | Versão |
|-------|---------------------------------------------------------------------------|--------|
| 1     | `Aplicacao`, Roteador, tratamento de erro, migração V1, CRUD de quadros e colunas | 0.1.0 |
| 2     | Tarefas, mover com regra de posição e transação; prazo e prioridade       | 0.1.0  |
| 3     | Front-end do quadro com arrastar e soltar                                 | 0.1.0  |
| 4     | Autenticação JWT e isolamento por usuário                                 | 0.2.0  |
| 5     | Histórico de atividades e exportação CSV                                  | 0.2.0  |
| 6     | Tema forense e claro, provas, Dockerfile e deploy (Render + Neon)         | 1.0.0  |
| —     | Próximos: etiquetas por matéria, tempo real, estatísticas                 | —      |

O front-end acabou vindo antes da autenticação (etapa 3), para o quadro poder ser usado e avaliado cedo.

## Decisões

Ver [`docs/adr`](adr/).
