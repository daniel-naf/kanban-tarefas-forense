<a id="top"></a>

<div align="center">

<img src="frontend/public/favicon.svg" alt="Gota, o logotipo do Kanban Forense" width="80">

# Kanban Forense

**Kanban pessoal de tarefas e provas com visual de laboratório forense: quadros com arrastar e soltar, prazos, histórico de tudo o que acontece e exportação para o Excel.**

[![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/25/)
[![Jakarta Servlet](https://img.shields.io/badge/Jakarta_Servlet-6.1-F8981D?style=for-the-badge&logo=eclipseide&logoColor=white)](https://jakarta.ee/specifications/servlet/6.1/)
[![Tomcat](https://img.shields.io/badge/Tomcat-11_embutido-D22128?style=for-the-badge&logo=apachetomcat&logoColor=white)](https://tomcat.apache.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![React](https://img.shields.io/badge/React-19-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Docker](https://img.shields.io/badge/Docker-imagem_única-2496ED?style=for-the-badge&logo=docker&logoColor=white)](Dockerfile)

[![Site no ar](https://img.shields.io/badge/site-kanban--forense.onrender.com-C3142D?style=flat-square&logo=render&logoColor=white)](https://kanban-forense.onrender.com)
[![Release](https://img.shields.io/github/v/release/daniel-naf/kanban-tarefas-forense?label=release&style=flat-square&color=C3142D)](https://github.com/daniel-naf/kanban-tarefas-forense/releases)
[![Manter acordado](https://img.shields.io/github/actions/workflow/status/daniel-naf/kanban-tarefas-forense/manter-acordado.yml?label=manter%20acordado&style=flat-square)](https://github.com/daniel-naf/kanban-tarefas-forense/actions/workflows/manter-acordado.yml)
[![Último commit](https://img.shields.io/github/last-commit/daniel-naf/kanban-tarefas-forense/develop?label=%C3%BAltimo%20commit%20(develop)&style=flat-square)](https://github.com/daniel-naf/kanban-tarefas-forense/commits/develop)
[![PRs mergeadas](https://img.shields.io/github/issues-pr-closed/daniel-naf/kanban-tarefas-forense?label=PRs%20mergeadas&style=flat-square&color=6FA8D6)](https://github.com/daniel-naf/kanban-tarefas-forense/pulls?q=is%3Apr+is%3Aclosed)

[Funcionalidades](#funcionalidades) ·
[Arquitetura](#arquitetura) ·
[Começando](#começando) ·
[Testes](#testes) ·
[Deploy](#deploy) ·
[Contribuindo](#contribuindo)

</div>

---

## Sumário

- [Sobre](#sobre)
- [Funcionalidades](#funcionalidades)
- [Telas e rotas](#telas-e-rotas)
- [Arquitetura](#arquitetura)
- [Como um cartão é movido](#como-um-cartão-é-movido)
- [Provas](#provas)
- [Segurança](#segurança)
- [Começando](#começando)
- [Testes](#testes)
- [Deploy](#deploy)
- [Automação (GitHub Actions)](#automação-github-actions)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Contribuindo](#contribuindo)
- [Versões](#versões)
- [Documentação](#documentação)

## Sobre

O **Kanban Forense** é um organizador pessoal de estudos: as tarefas andam por colunas num quadro kanban, cada uma com prazo e prioridade, e as provas ficam numa seção própria, com contagem regressiva até a data e espaço para a nota depois.

O visual é o de um laboratório de análise à noite: fundo escuro, vermelho-sangue, colunas como bandejas e cartões como lâminas de amostra (`AM-0008`). O tema é só estético e todos os desenhos são próprios do projeto; também há um tema claro.

Por trás, é um projeto de estudo de **back-end sem framework**: a API é Java com Jakarta Servlet puro sobre um Tomcat embutido, sem Spring. Roteador, tratamento de erro, transações, validação e autenticação foram escritos à mão, para entender o que um framework faz por baixo.

> [!NOTE]
> O site em [kanban-forense.onrender.com](https://kanban-forense.onrender.com) é de uso pessoal, com o cadastro fechado. Para experimentar, rode localmente (veja [Começando](#começando)). No plano grátis da hospedagem, o primeiro acesso depois de um tempo parado pode levar cerca de 1 minuto.

<p align="right"><a href="#top">voltar ao topo</a></p>

## Funcionalidades

| Área | O que o app faz |
|---|---|
| **Quadros e colunas** | Quadros nascem com *A fazer*, *Em andamento* e *Concluído*; colunas podem ser criadas, renomeadas (clicando no título) e excluídas quando vazias |
| **Tarefas** | Título, descrição, **prazo** e **prioridade** (Baixa, Média, Alta, Urgente) obrigatórios; edição num editor em janela |
| **Arrastar e soltar** | Entre colunas e dentro da coluna, com mouse, toque ou teclado (Espaço pega e solta, setas movem), com anúncios em português para leitores de tela |
| **Atualização otimista** | O cartão muda de lugar na hora; se outra aba mexeu antes, a API responde `409` e o quadro volta ao estado real |
| **Selos de prazo** | Atrasada, hoje, amanhã e esta semana, com cores próprias; a faixa lateral do cartão mostra a prioridade |
| **Provas** | Seção abaixo das colunas, fora do kanban: próximas com contagem regressiva, realizadas com a nota (0 a 10) |
| **Histórico** | Tudo o que acontece no quadro vira uma frase em português num painel lateral, com "Carregar mais" por cursor |
| **Exportação CSV** | Download em streaming, com BOM e `;` para abrir direto no Excel em português, protegido contra fórmulas maliciosas |
| **Contas** | Cadastro, login com JWT (8 h), sessão compartilhada entre abas e saída automática quando o token expira |
| **Temas** | Forense (escuro, padrão) e claro, com a escolha salva e sincronizada entre abas |

<p align="right"><a href="#top">voltar ao topo</a></p>

## Telas e rotas

| Tela | Rota | Acesso |
|---|---|---|
| Entrar | `/entrar` | público |
| Criar conta | `/cadastro` | público (pode ser fechado com `CADASTRO_ABERTO=false`) |
| Meus quadros | `/` | logado |
| Quadro, provas e histórico | `/quadros/:id` | logado |

<details>
<summary><b>Rotas da API</b></summary>

<br>

Todas sob `/api`, com JSON, erros em `application/problem+json` (RFC 9457) e o token em `Authorization: Bearer`. Recurso de outro usuário responde `404`, como se não existisse. O contrato completo, com exemplos, está em [docs/api.md](docs/api.md).

| Método | Rota | Ação |
|---|---|---|
| `GET` | `/saude` | Verifica a API e o banco (público) |
| `POST` | `/auth/registro` · `/auth/login` | Cria conta · entra (públicos) |
| `GET` | `/usuarios/me` | Usuário logado |
| `GET` `POST` | `/quadros` | Lista · cria (com as 3 colunas padrão) |
| `GET` `PUT` `DELETE` | `/quadros/{id}` | Detalha com colunas e tarefas · renomeia · exclui |
| `POST` | `/quadros/{id}/colunas` | Cria coluna no fim |
| `PATCH` `DELETE` | `/colunas/{id}` | Renomeia · exclui (só vazia) |
| `POST` | `/quadros/{id}/tarefas` | Cria tarefa no fim de uma coluna |
| `PATCH` `DELETE` | `/tarefas/{id}` | Edita · exclui (com `versao`) |
| `POST` | `/tarefas/{id}/mover` | Move para uma coluna, entre dois vizinhos |
| `GET` `POST` | `/quadros/{id}/provas` | Lista por data · agenda prova |
| `PATCH` `DELETE` | `/provas/{id}` | Edita (inclusive a nota) · exclui |
| `GET` | `/quadros/{id}/historico` | Histórico paginado por cursor |
| `GET` | `/quadros/{id}/exportar.csv` | Exporta as tarefas em CSV |

</details>

<p align="right"><a href="#top">voltar ao topo</a></p>

## Arquitetura

Uma imagem Docker com um Tomcat que serve a API em `/api` e o build do React em `/`. Mesma origem para os dois, então não há CORS.

```mermaid
flowchart TB
    B["Navegador<br/>React + TanStack Query + dnd-kit"]

    subgraph app["Tomcat 11 embutido (uma imagem Docker)"]
        direction TB
        SEG["FiltroSeguranca<br/>CSP, HSTS, nosniff"]
        JWT["FiltroJwt<br/>identifica o usuário pelo token"]
        API["ApiServlet + Roteador<br/>/api/*"]
        FRONT["FrontendServlet<br/>/ (build do React)"]
        REC["Recursos<br/>traduzem HTTP"]
        SVC["Services<br/>regras, validação, transação"]
        DAO["DAOs<br/>JDBC puro"]
    end

    DB[("PostgreSQL<br/>Neon em produção")]

    B --> SEG
    SEG --> JWT --> API --> REC --> SVC --> DAO --> DB
    SEG --> FRONT
```

| Pacote (`backend/.../laboratorio`) | Responsabilidade |
|---|---|
| `infra` | Configuração (variáveis de ambiente e `.env`), pool HikariCP, Flyway, `Transacao` e JSON |
| `infra/http` | `Servidor` (Tomcat), `ApiServlet` (front-controller), `Roteador`, `Requisicao`, `Resposta`, `FrontendServlet` e `FiltroSeguranca` |
| `erro` | `ApiException`, conversão para `problem+json` e `Validacao` (acumula erros por campo) |
| `seguranca` | `JwtService` (HS256), `SenhaService` (BCrypt) e `FiltroJwt` |
| `auth` / `usuario` | Cadastro, login, "quem sou eu" e acesso à tabela de usuários |
| `quadro` / `tarefa` | Quadros, colunas, tarefas e o `PosicaoService` (ordem dos cartões) |
| `prova` | Provas por quadro, fora do kanban |
| `historico` / `exportacao` | Eventos do histórico com paginação por cursor e o CSV em streaming |

> [!TIP]
> O `FiltroJwt` não bloqueia nada: só descobre quem é o usuário. Quem exige login é a própria rota, ao chamar `req.usuarioId()`. Assim não existe uma lista de "rotas públicas" que possa ficar desatualizada ([ADR 006](docs/adr/006-autenticacao-jwt-stateless.md)).

<p align="right"><a href="#top">voltar ao topo</a></p>

## Como um cartão é movido

Arrastar um cartão é a operação mais delicada do app: duas abas podem mexer no mesmo quadro ao mesmo tempo, e a ordem dos cartões não pode se perder. O front envia a coluna de destino, os **vizinhos** (o cartão de cima e o de baixo) e a **versão** que conhecia da tarefa.

```mermaid
sequenceDiagram
    autonumber
    actor U as Você
    participant F as Front (React)
    participant S as TarefaService
    participant DB as PostgreSQL

    U->>F: solta o cartão em outra posição
    F->>F: move na tela na hora (otimista)
    F->>S: POST /api/tarefas/{id}/mover<br/>coluna, vizinhos, versão
    activate S
    Note over S,DB: uma única transação
    S->>DB: trava a coluna de destino e depois a tarefa (FOR UPDATE)
    S->>S: confere a versão e se os vizinhos são adjacentes
    S->>DB: grava a posição do meio entre os vizinhos, versão + 1
    S->>DB: registra o evento TAREFA_MOVIDA
    deactivate S
    S-->>F: 200 com a tarefa atualizada

    alt outra aba mexeu antes
        S-->>F: 409 CONFLITO_VERSAO ou VIZINHOS_INVALIDOS
        F->>F: desfaz o movimento e recarrega o quadro
    end
```

| Peça | Como funciona |
|---|---|
| **Posição com espaço** | As posições vão de 1000 em 1000; um cartão entre outros dois recebe a média dos dois. Quando o espaço acaba (diferença menor que 0,000001), a coluna é renumerada ([ADR 001](docs/adr/001-posicao-com-espacamento.md)) |
| **Versão por tarefa** | Toda escrita confere a versão enviada; se mudou, `409` em vez de sobrescrever ([ADR 002](docs/adr/002-controle-otimista-por-versao.md)) |
| **Ordem dos bloqueios** | Sempre coluna de destino antes da tarefa, para duas operações não ficarem esperando uma pela outra (*deadlock*) |
| **Histórico junto** | O evento é gravado na mesma transação: ou a mudança e o registro entram juntos, ou nenhum dos dois |

<p align="right"><a href="#top">voltar ao topo</a></p>

## Provas

Provas não "andam" por colunas como tarefas: elas só têm uma data. Por isso ficam numa seção própria, abaixo do kanban de cada quadro.

| Parte | Detalhe |
|---|---|
| **Próximas** | Em ordem de data, com bloco de dia e mês e contagem regressiva: **HOJE** e **AMANHÃ** em vermelho, a semana em amarelo |
| **Realizadas** | Depois da data, vão para uma lista recolhível, mostrando `NOTA 8,5` ou `SEM NOTA` |
| **Editor** | Título, data, conteúdo (o que estudar) e nota de 0 a 10, com até duas casas (aceita vírgula) |
| **Histórico** | *Agendou a prova…*, *Lançou a nota de…*, *Excluiu a prova…* |

<p align="right"><a href="#top">voltar ao topo</a></p>

## Segurança

<details open>
<summary><b>Medidas implementadas</b></summary>

<br>

| Medida | Como funciona |
|---|---|
| **Senhas com BCrypt** | Custo 12, com sal aleatório; o limite de 72 bytes do algoritmo é validado em vez de cortar a senha em silêncio |
| **Login sem vazar e-mails** | E-mail inexistente e senha errada dão a mesma resposta, no mesmo tempo (o BCrypt roda mesmo sem usuário) |
| **Token JWT** | HS256 com emissor e expiração de 8 h; o segredo (`JWT_SEGREDO`) é obrigatório e a API não sobe sem ele |
| **Isolamento por usuário** | Toda consulta filtra pelo dono; recurso de outra pessoa responde `404`, sem revelar que existe |
| **Cadastro fechável** | `CADASTRO_ABERTO=false` recusa novas contas (`403`), mantendo o login de quem já tem |
| **Content Security Policy** | Scripts, estilos e conexões só do próprio site, sem `iframe` de terceiros; reduz o estrago de um XSS, já que o token fica no `localStorage` |
| **Outros cabeçalhos** | HSTS (só sob HTTPS), `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` e `Permissions-Policy` |
| **CSV seguro** | Campos que começam com `=`, `+`, `-` ou `@` ganham um `'` na frente para o Excel não executar como fórmula |
| **Arquivos estáticos** | O servidor do front recusa caminhos que tentam sair da pasta (`/../.env`) |
| **Container** | A imagem final roda sem root e leva só o Java, o JAR e o build do front |

</details>

> [!WARNING]
> Ainda **não** há limite de tentativas de login nem como revogar um token antes de ele expirar. Para um app pessoal com cadastro fechado o risco é baixo, mas são os próximos itens de segurança da lista.

<p align="right"><a href="#top">voltar ao topo</a></p>

## Começando

### Pré-requisitos

| Ferramenta | Versão |
|---|---|
| JDK | 25 |
| Docker Desktop | para o PostgreSQL local e os testes de integração |
| Node.js | 22 ou mais novo |
| Maven | não precisa instalar: o projeto usa o Maven Wrapper (`mvnw`) |

### 1. Clonar

```bash
git clone https://github.com/daniel-naf/kanban-tarefas-forense.git
cd kanban-tarefas-forense
```

### 2. Configurar o `.env`

Copie o [`.env.example`](.env.example) para `.env` na raiz e preencha o `JWT_SEGREDO`. O resto já vem com os valores do `docker-compose.yml`.

<table>
<tr><th>Windows (PowerShell)</th><th>Linux / macOS</th></tr>
<tr>
<td>

```powershell
Copy-Item .env.example .env
$b = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)   # cole no JWT_SEGREDO
```

</td>
<td>

```bash
cp .env.example .env
openssl rand -base64 32   # cole no JWT_SEGREDO
```

</td>
</tr>
</table>

| Variável | Obrigatória | Padrão | Para quê |
|---|:---:|---|---|
| `JWT_SEGREDO` | sim | | Chave dos tokens, em Base64, com pelo menos 32 bytes |
| `JWT_EXPIRACAO_MINUTOS` | não | `480` | Validade do login |
| `DB_URL` / `DB_USUARIO` / `DB_SENHA` | não | o banco do `docker-compose.yml` | Conexão JDBC com o PostgreSQL |
| `DATABASE_URL` | não | | URL no formato `postgres://usuario:senha@host/banco` (Render, Neon), usada se `DB_URL` não vier |
| `PORTA` / `PORT` | não | `8080` | Porta da API (`PORT` é a que o Render informa) |
| `CADASTRO_ABERTO` | não | `true` | `false` recusa novos cadastros |
| `FRONTEND_DIR` | não | | Pasta do build do front para o Tomcat servir em `/` (na imagem: `/app/frontend`) |

> [!CAUTION]
> Nunca faça commit do `.env`: ele já está no `.gitignore`. E nunca reaproveite o `JWT_SEGREDO` local em produção.

### 3. Subir o banco

```bash
docker compose up -d
```

Os dados ficam no volume `pgdata` e sobrevivem a `docker compose stop` e `down`. Só `docker compose down -v` apaga tudo.

### 4. Rodar a API

<table>
<tr><th>Windows (PowerShell)</th><th>Linux / macOS</th></tr>
<tr>
<td>

```powershell
cd backend
.\mvnw.cmd package -DskipTests
java -jar target\kanban-forense.jar
```

</td>
<td>

```bash
cd backend
./mvnw package -DskipTests
java -jar target/kanban-forense.jar
```

</td>
</tr>
</table>

Pronto quando aparecer `API ouvindo em http://localhost:8080/api`. As migrações do banco rodam sozinhas.

### 5. Rodar o front

Em outro terminal, com a API rodando:

<table>
<tr><th>Windows (PowerShell)</th><th>Linux / macOS</th></tr>
<tr>
<td>

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

</td>
<td>

```bash
cd frontend
npm install
npm run dev
```

</td>
</tr>
</table>

Abra <http://localhost:5173> e crie sua conta. O Vite repassa as chamadas `/api` para a porta 8080.

<details>
<summary><b>Problemas comuns no Windows</b></summary>

<br>

| Sintoma | Causa e solução |
|---|---|
| `npm.ps1 não pode ser carregado porque a execução de scripts foi desabilitada` | O PowerShell bloqueia scripts `.ps1`. Use `npm.cmd` (como acima) ou libere só para o seu usuário: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` |
| `Unable to establish loopback connection` ao subir o Java | O Java não consegue criar sockets internos na pasta Temp. No mesmo terminal: `New-Item -ItemType Directory -Force C:\temp\uds` e `$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:\temp\uds"` |
| `Port 5173 is already in use` ou `Found another Vite dev process` | Já existe um `npm run dev` aberto. Feche-o (Ctrl+C); se o processo já morreu, use `npm.cmd run dev -- --bypass-lock` |
| Login não funciona e o console mostra `502` | O front está no ar, mas a API não: suba o `java -jar` |

</details>

<details>
<summary><b>Rodando a imagem Docker (igual à produção)</b></summary>

<br>

Uma imagem só, com a API e o front:

```bash
docker build -t kanban-forense .
docker run -p 8080:8080 -e JWT_SEGREDO=... \
  -e DATABASE_URL=postgres://kanban:kanban@host.docker.internal:5432/kanban_forense \
  kanban-forense
```

Abra <http://localhost:8080>.

</details>

<p align="right"><a href="#top">voltar ao topo</a></p>

## Testes

A suíte tem **182 testes**: 95 unitários (`*Test`) e 87 de integração (`*IT`). Os de integração sobem um **PostgreSQL de verdade** com Testcontainers, iniciam o Tomcat numa porta livre e chamam a API por HTTP com tokens JWT reais, do jeito que o front chama.

<table>
<tr><th>Windows (PowerShell)</th><th>Linux / macOS</th></tr>
<tr>
<td>

```powershell
cd backend
.\mvnw.cmd verify
```

</td>
<td>

```bash
cd backend
./mvnw verify
```

</td>
</tr>
</table>

| O que é testado | Exemplos |
|---|---|
| Regras puras | Posição entre vizinhos e reindexação, escape do CSV, cursor do histórico, JWT, BCrypt, configuração |
| API de ponta a ponta | Cada rota, validação campo a campo, `404` para dados de outro usuário, `409` em conflito de versão, movimentos concorrentes |
| Infraestrutura | Roteador (`404` × `405`), servidor de arquivos do front, cabeçalhos de segurança, cadastro fechado |

> [!NOTE]
> Sem Docker aberto, os testes de integração são pulados. Para usar um PostgreSQL já existente, defina `TESTE_DB_URL` (com `TESTE_DB_USUARIO` e `TESTE_DB_SENHA`); **o schema `public` desse banco é apagado** antes dos testes.

No front, `npm run build` faz a checagem de tipos do TypeScript e `npm run lint` roda o oxlint.

<p align="right"><a href="#top">voltar ao topo</a></p>

## Deploy

```mermaid
flowchart LR
    DEV(["Você"]) -- "merge na main<br/>(release)" --> GH["GitHub<br/>daniel-naf/kanban-tarefas-forense"]
    GH -- "build do Dockerfile" --> R["Render<br/>Web Service Free"]
    R -- "JDBC + SSL" --> N[("Neon<br/>PostgreSQL Free")]
    GA["GitHub Actions<br/>a cada 10 min"] -- "GET /" --> R
    U(["Navegador"]) -- "HTTPS" --> R

    classDef destaque fill:#C3142D,stroke:#7a0f1d,color:#fff,font-weight:bold
    class R destaque
```

O app roda no [Render](https://render.com) e o banco no [Neon](https://neon.com), ambos no plano grátis. O PostgreSQL grátis do Render expira em 30 dias; o do Neon não. Cada merge na `main` gera um deploy novo, e as migrações rodam sozinhas quando a aplicação sobe.

<details>
<summary><b>Passo a passo para publicar</b></summary>

<br>

1. **Neon**: criar um projeto e copiar a *connection string* (`postgresql://...?sslmode=require`).
2. **Render**: *New → Web Service → Git Provider*, escolher este repositório e a branch `main`. Runtime **Docker**, plano **Free**, *Health Check Path* `/api/saude`.
3. Em *Environment*, criar:
   - `DATABASE_URL`: a connection string do Neon
   - `JWT_SEGREDO`: um segredo novo
   - `CADASTRO_ABERTO`: `true` até criar a própria conta; depois `false`
4. **GitHub**: em *Settings → Secrets and variables → Actions → Variables*, criar `URL_SITE` com o endereço do Render (sem barra no fim).

</details>

> [!IMPORTANT]
> O pool de conexões fecha as conexões paradas depois de 1 minuto. Sem isso, o banco do Neon nunca "dormiria" e gastaria as horas de processamento do plano grátis.

<p align="right"><a href="#top">voltar ao topo</a></p>

## Automação (GitHub Actions)

| Workflow | Quando roda | O que faz |
|---|---|---|
| [`manter-acordado.yml`](.github/workflows/manter-acordado.yml) | A cada 10 minutos e manualmente (*Run workflow*) | Acessa a página inicial para o Render não dormir; não toca no banco, para o Neon poder dormir |

O workflow usa a variável `URL_SITE` do repositório e não faz nada se ela não existir. O GitHub não garante o horário exato dos agendamentos e os pausa depois de 60 dias sem atividade no repositório (reative na aba *Actions*).

<p align="right"><a href="#top">voltar ao topo</a></p>

## Estrutura do projeto

<details>
<summary><b>Ver a árvore de pastas</b></summary>

<br>

```
kanban-tarefas-forense/
├── .github/
│   ├── workflows/manter-acordado.yml   ping a cada 10 min
│   └── pull_request_template.md
├── backend/
│   ├── src/main/java/com/danielnaf/laboratorio/
│   │   ├── Aplicacao.java              main: config, migrações, pool, rotas e Tomcat
│   │   ├── infra/                      Config, Banco, Transacao, Json
│   │   │   └── http/                   Servidor, ApiServlet, Roteador, FrontendServlet, FiltroSeguranca
│   │   ├── erro/                       ApiException, Problema, Validacao
│   │   ├── seguranca/                  JwtService, SenhaService, FiltroJwt
│   │   ├── auth/  usuario/             cadastro, login, /usuarios/me
│   │   ├── quadro/  tarefa/            quadros, colunas, tarefas, PosicaoService
│   │   ├── prova/                      provas por quadro
│   │   └── historico/  exportacao/     eventos com cursor e CSV em streaming
│   ├── src/main/resources/db/migration/   V1 (esquema), V2 (prazo e prioridade), V3 (provas)
│   ├── src/test/java/...               *Test (unitários) e *IT (integração)
│   └── pom.xml, mvnw, mvnw.cmd
├── frontend/
│   ├── src/
│   │   ├── api/                        cliente HTTP (único lugar que envia o token)
│   │   ├── features/                   auth, quadro, provas, historico
│   │   ├── componentes/                Dialogo, BotaoConfirmar, TituloEditavel, SeletorTema...
│   │   ├── temas/                      base.css, forense.css, claro.css, tema.ts
│   │   └── tipos/                      tipos TypeScript da API
│   └── package.json, vite.config.ts
├── docs/                               escopo, arquitetura, contrato da API e ADRs
├── Dockerfile                          front + API numa imagem
├── docker-compose.yml                  PostgreSQL local
└── .env.example
```

</details>

<p align="right"><a href="#top">voltar ao topo</a></p>

## Contribuindo

```mermaid
gitGraph
    commit id: "main"
    branch develop
    checkout develop
    commit id: "integração"
    branch feat/nova-funcionalidade
    checkout feat/nova-funcionalidade
    commit id: "feat: ..."
    commit id: "docs: ..."
    checkout develop
    merge feat/nova-funcionalidade id: "PR"
    checkout main
    merge develop id: "release vX.Y.Z" tag: "vX.Y.Z"
```

1. Parta da `develop` atualizada e crie uma branch `tipo/descricao-em-kebab-case`: `feat/`, `fix/`, `refactor/`, `test/`, `docs/`, `chore/`.
2. Escreva os commits em português, no padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/), por exemplo `feat(prova): adiciona nota às provas`.
3. Rode `./mvnw verify` (e `npm run build` se mexeu no front) antes de abrir a PR.
4. Abra a PR para a `develop` seguindo o [modelo](.github/pull_request_template.md). A `main` só recebe releases.

Os detalhes do fluxo estão em [CONTRIBUTING.md](CONTRIBUTING.md).

> [!TIP]
> Uma funcionalidade nova no back costuma ter um pacote próprio com `Recurso` (HTTP), `Service` (regras e transação), `Dao` (SQL) e DTOs, registrado em `Aplicacao.rotas()`, mais uma migração `V<n>__descricao.sql` se mudar o banco e um `*IT` cobrindo as rotas. Toda mudança de contrato vai também para o [docs/api.md](docs/api.md).

<p align="right"><a href="#top">voltar ao topo</a></p>

## Versões

Versões em [SemVer](https://semver.org/lang/pt-BR/). O que mudou em cada uma está no [CHANGELOG](CHANGELOG.md) e nas [releases](https://github.com/daniel-naf/kanban-tarefas-forense/releases).

| Versão | Destaques |
|---|---|
| [v1.0.1](https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v1.0.1) | Layout para celular e arrastar com o dedo |
| [v1.0.0](https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v1.0.0) | Tema forense e claro, provas, deploy no Render com banco no Neon |
| [v0.2.0](https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v0.2.0) | Contas com login, histórico e exportação CSV |
| [v0.1.0](https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v0.1.0) | Quadros, colunas e tarefas com arrastar e soltar |

Próximos passos: etiquetas por matéria, tempo real entre abas e estatísticas do quadro ([escopo](docs/escopo.md#próximos-passos-depois-da-v100)).

<p align="right"><a href="#top">voltar ao topo</a></p>

## Documentação

| Documento | Conteúdo |
|---|---|
| [Escopo e decisões](docs/escopo.md) | O que está dentro e fora do projeto e as decisões consolidadas |
| [Arquitetura](docs/arquitetura.md) | Modelo de dados, endpoints, configuração, temas e testes |
| [Contrato da API](docs/api.md) | Cada rota com exemplos de requisição, resposta e erros |
| [ADRs](docs/adr/) | Posição com espaçamento, controle por versão, CSV em streaming, Servlet sem framework, JDBC sem ORM e autenticação JWT |

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).

<p align="right"><a href="#top">voltar ao topo</a></p>
