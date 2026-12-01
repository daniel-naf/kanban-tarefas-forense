# Kanban Forense

Kanban pessoal de tarefas e provas com visual de **laboratório forense**: fundo escuro, vermelho-sangue, cartões como lâminas de amostra. Back-end em **Java com Jakarta Servlet puro** (sem Spring), PostgreSQL e front-end em **React**.

**No ar:** https://kanban-forense.onrender.com (uso pessoal, cadastro fechado) · **Versão:** [v1.0.0](https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v1.0.0)

> No plano grátis da hospedagem, o primeiro acesso depois de um tempo parado pode levar cerca de 1 minuto.

## O que dá para fazer

- **Quadros** com colunas livres (nascem com *A fazer*, *Em andamento* e *Concluído*), renomear e excluir.
- **Tarefas** com prazo e prioridade obrigatórios, arrastadas entre colunas com mouse, toque ou teclado. Selos mostram atrasadas, hoje, amanhã e a semana.
- **Provas** fora do kanban, numa seção abaixo das colunas: contagem regressiva até a data e, depois dela, a nota (0 a 10).
- **Histórico** de tudo o que aconteceu no quadro, em português, com paginação.
- **Exportação em CSV**, pronta para abrir no Excel.
- **Tema forense** (escuro) ou **claro**, com a escolha salva.
- **Contas** com senha (BCrypt) e sessão por token JWT; cada pessoa só vê os próprios quadros.

## Stack

| Parte | Tecnologias |
|---|---|
| Back-end | Java 25, Jakarta Servlet 6.1 sobre Tomcat 11 embutido, JDBC + HikariCP, Flyway, Jackson, jjwt, BCrypt |
| Banco | PostgreSQL 16 |
| Front-end | React 19, TypeScript, Vite, React Router, TanStack Query, dnd-kit |
| Testes | JUnit 6, AssertJ, Testcontainers (PostgreSQL de verdade) |
| Entrega | Docker (imagem única), Render (app), Neon (banco), GitHub Actions |

Sem framework de propósito: roteador, tratamento de erro, transações e validação são feitos à mão para entender o que um framework faz por baixo ([ADR 004](docs/adr/004-servlet-sem-framework.md), [ADR 005](docs/adr/005-jdbc-sem-orm.md)).

## Como funciona

```
Navegador ──► Tomcat (uma imagem Docker)
               ├── /api/*  ApiServlet ─► Roteador ─► Recurso ─► Service ─► DAO ─► PostgreSQL
               └── /*      FrontendServlet (build do React; rotas do React caem no index.html)
```

Em desenvolvimento, o Vite (porta 5173) serve o front e repassa `/api` para a API na porta 8080. Em produção, o próprio Tomcat serve os dois. Nos dois casos é uma origem só, sem CORS. Detalhes em [arquitetura.md](docs/arquitetura.md).

## Estrutura

```
backend/     API (JAR executável com Tomcat embutido), migrações e testes
frontend/    Aplicação React
docs/        Escopo, arquitetura, contrato da API e ADRs
Dockerfile   Imagem de produção (front + API)
```

## Rodando localmente

Pré-requisitos: **JDK 25**, **Docker Desktop** e **Node.js 22+**. O Maven vem pelo wrapper (`mvnw`), não precisa instalar.

**1. Configuração e banco** (uma vez):

```bash
cp .env.example .env     # preencha JWT_SEGREDO (veja como gerar dentro do arquivo)
docker compose up -d     # sobe o PostgreSQL; os dados ficam no volume pgdata
```

**2. API** (num terminal):

```bash
cd backend
./mvnw package -DskipTests       # Windows: .\mvnw.cmd package -DskipTests
java -jar target/kanban-forense.jar
```

Pronto quando aparecer `API ouvindo em http://localhost:8080/api`. As migrações rodam sozinhas.

**3. Front** (em outro terminal, com a API rodando):

```bash
cd frontend
npm install
npm run dev      # http://localhost:5173
```

### Dicas para Windows

- **`npm` bloqueado** ("a execução de scripts foi desabilitada"): use `npm.cmd install` e `npm.cmd run dev`, ou libere scripts só para o seu usuário com `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.
- **`Unable to establish loopback connection`** ao subir o Java: ele não consegue criar sockets internos na pasta Temp. Aponte para uma pasta curta e sem espaços, no mesmo terminal em que vai rodar o `java`:

  ```powershell
  New-Item -ItemType Directory -Force C:\temp\uds
  $env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:\temp\uds"
  ```

- **`Port 5173 is already in use`** ou **`Found another Vite dev process`**: já existe um `npm run dev` aberto. Feche-o (Ctrl+C) antes de abrir outro.

## Testes

```bash
cd backend
./mvnw verify
```

Roda os unitários (`*Test`) e os de integração (`*IT`). Os de integração sobem um PostgreSQL real com Testcontainers (precisam do Docker aberto) e chamam a API por HTTP, com tokens JWT de verdade. Sem Docker, eles são pulados. Hoje são 182 testes.

No front, `npm run build` faz a checagem de tipos (TypeScript) e `npm run lint` roda o oxlint.

## Rodando com Docker (igual à produção)

Uma imagem só, com a API e o front:

```bash
docker build -t kanban-forense .
docker run -p 8080:8080 -e JWT_SEGREDO=... -e DATABASE_URL=postgres://kanban:kanban@host.docker.internal:5432/kanban_forense kanban-forense
```

## Deploy

App no [Render](https://render.com) e banco no [Neon](https://neon.com), ambos no plano grátis. O PostgreSQL grátis do Render expira em 30 dias; o do Neon não.

1. **Neon**: criar um projeto e copiar a *connection string* (`postgresql://...?sslmode=require`).
2. **Render**: *New → Web Service*, conectar este repositório (branch `main`), runtime **Docker**, plano **Free**, *Health Check Path* `/api/saude`. Em *Environment*:
   - `DATABASE_URL`: a connection string do Neon
   - `JWT_SEGREDO`: um segredo novo (nunca reaproveitar o do `.env` local)
   - `CADASTRO_ABERTO`: `true` até criar a própria conta; depois `false`
3. **GitHub**: em *Settings → Secrets and variables → Actions → Variables*, criar `URL_SITE` com o endereço do Render. O workflow [`manter-acordado.yml`](.github/workflows/manter-acordado.yml) acessa o site a cada 10 min para ele não dormir.

Cada merge na `main` (uma release) gera um deploy novo, e as migrações rodam sozinhas quando a aplicação sobe. Todas as variáveis estão em [arquitetura.md](docs/arquitetura.md#configuração).

## Como o projeto é tocado

- Branches `tipo/descricao` saindo de `develop`, Conventional Commits em português e PRs para `develop`; a `main` só recebe releases. Tudo em [CONTRIBUTING.md](CONTRIBUTING.md).
- Versões em [SemVer](https://semver.org/lang/pt-BR/), com o que mudou em cada uma no [CHANGELOG](CHANGELOG.md) e nas [releases](https://github.com/daniel-naf/kanban-tarefas-forense/releases).

## Documentação

- [Escopo e decisões](docs/escopo.md)
- [Arquitetura](docs/arquitetura.md)
- [Contrato da API](docs/api.md)
- [Decisões técnicas (ADRs)](docs/adr/): posição com espaçamento, controle por versão, CSV em streaming, Servlet sem framework, JDBC sem ORM e autenticação JWT.

## Licença

[MIT](LICENSE)
