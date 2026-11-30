# kanban-tarefas-forense
Kanban pessoal de tarefas com visual inspirado em laboratório forense, em Jakarta Servlet (sem framework), PostgreSQL e React. Inclui histórico de atividades e exportação em CSV.

## Stack

- **Back-end:** Java 25, Jakarta Servlet 6.1 sobre Tomcat 11 embutido, JDBC + HikariCP, Flyway, JWT (jjwt) e BCrypt, Jackson
- **Banco:** PostgreSQL 16
- **Front-end:** React, Vite, TypeScript, React Router, dnd-kit, TanStack Query
- **Testes:** JUnit 6, AssertJ, Testcontainers

## Estrutura

```
backend/    API em Servlet (JAR executável com Tomcat embutido)
frontend/   Aplicação React
docs/       Escopo, arquitetura, contrato da API e ADRs
```

## Documentação

- [Escopo e decisões](docs/escopo.md)
- [Arquitetura](docs/arquitetura.md)
- [Contrato da API](docs/api.md)
- [Decisões técnicas (ADRs)](docs/adr/)

## Rodando localmente

Pré-requisitos: JDK 25, Docker e, para o front, Node.js 22+. O Maven vem pelo wrapper (`mvnw`).

```bash
cp .env.example .env              # e preencha JWT_SEGREDO (obrigatório): openssl rand -base64 32
docker compose up -d              # sobe o PostgreSQL
cd backend
./mvnw verify                     # unitários + integração (sem Docker nem TESTE_DB_URL, os de integração são pulados)
java -jar target/kanban-forense.jar
curl http://localhost:8080/api/saude
```

Front-end, em outro terminal (com a API rodando):

```bash
cd frontend
npm install
npm run dev                       # abre em http://localhost:5173, com /api repassado para a porta 8080
```

No Windows, use `mvnw.cmd`. Se aparecer `Unable to establish loopback connection`, o Java não está conseguindo criar sockets internos na pasta Temp. Aponte-o para uma pasta curta e sem espaços:

```powershell
New-Item -ItemType Directory -Force C:\temp\uds
```

```powershell
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:\temp\uds"
```

> Projeto em desenvolvimento.
