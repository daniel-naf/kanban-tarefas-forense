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

Pré-requisitos: JDK 25, Maven 3.9+, Docker e Node.js 22+.

```bash
cp .env.example .env              # e preencha JWT_SEGREDO
docker compose up -d              # sobe o PostgreSQL
cd backend && mvn package         # gera target/kanban-forense.jar
java -jar target/kanban-forense.jar
```

> Projeto em desenvolvimento.
