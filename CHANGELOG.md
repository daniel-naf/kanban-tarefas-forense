# Changelog

Mudanças relevantes de cada versão. Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/); versões seguem [SemVer](https://semver.org/lang/pt-BR/) (ver [CONTRIBUTING.md](CONTRIBUTING.md#versões)).

## [Não lançado]

## [1.0.1] - 2026-12-01

Uso no celular.

### Corrigido

- **Layout no celular**: o topo do quadro estourava a largura da tela (o título era espremido até sumir e "Excluir quadro" ficava fora da tela); agora quebra em duas linhas, o cabeçalho mostra só os ícones, as colunas ocupam quase a tela toda e os campos lado a lado se empilham.
- **Arrastar com o dedo**: segurar o cartão por um instante inicia o arraste; deslizar continua rolando o quadro, sem arrastar cartão sem querer.
- **Excluir coluna** visível em telas de toque (antes só aparecia com o mouse em cima).

### Alterado

- README reorganizado, com diagramas, tabelas, guia para Windows e Linux e problemas comuns; escopo e cronograma atualizados após a v1.0.0.

## [1.0.0] - 2026-11-30

MVP completo e publicado: tema forense, provas por quadro e deploy no Render com banco no Neon.

### Adicionado

- **Tema forense** (padrão): laboratório escuro com vermelho-sangue, grade milimetrada, colunas como bandejas, cartões com código de amostra e faixa na cor da prioridade, selos como etiquetas; gota no logotipo, respingo na tela de acesso e favicon novo.
- **Tema claro** alternativo, com botão no cabeçalho; a escolha fica salva e vale para todas as abas.
- **Deploy**: `Dockerfile` com API e front numa imagem só (o Tomcat serve o React em `/`), cabeçalhos de segurança (CSP, HSTS e outros), `CADASTRO_ABERTO` para fechar cadastros, suporte a `PORT` e `DATABASE_URL` (Render e Neon) e workflow que mantém o site acordado.
- **Provas**: seção abaixo das colunas de cada quadro, fora do kanban. Próximas em ordem de data com contagem regressiva ("Hoje", "Amanhã", "Em 5 dias") e realizadas numa lista recolhível, com a nota (0 a 10). API em `/api/quadros/{id}/provas` e `/api/provas/{id}`, migração V3 e eventos `PROVA_CRIADA`, `PROVA_EDITADA` e `PROVA_EXCLUIDA` no histórico.

## [0.2.0] - 2026-11-30

Contas de usuário com login, histórico de atividades e exportação em CSV. Cada pessoa vê só os próprios quadros.

### Adicionado

- **Contas de usuário**: cadastro, login e `GET /api/usuarios/me`; senha com BCrypt (custo 12, até 72 bytes) e sessão por token JWT de 8 h (ADR 006).
- **Front-end**: telas de entrar e criar conta, rotas protegidas, saída automática quando o token expira e sincronização da sessão entre abas.
- **Histórico**: `GET /api/quadros/{id}/historico`, paginado por cursor, e painel lateral no quadro com as ações em português e "Carregar mais".
- **Exportação CSV**: `GET /api/quadros/{id}/exportar.csv` em streaming (BOM UTF-8, escape RFC 4180, proteção contra fórmula, separador e fuso configuráveis) e botão "Exportar CSV" no quadro.
- **Testes**: 79 unitários e 75 de integração, incluindo autenticação de ponta a ponta, paginação do histórico e o conteúdo exato do CSV.

### Alterado

- Cada quadro pertence a uma conta real; o usuário fixo de desenvolvimento foi removido.
- A API exige `JWT_SEGREDO` (Base64, ao menos 32 bytes) para subir.

## [0.1.0] - 2026-11-30

Primeira versão: quadros, colunas e tarefas pela API e pela tela, ainda sem autenticação (todas as requisições usam um usuário de desenvolvimento).

### Adicionado

- **Back-end** em Jakarta Servlet 6.1 sobre Tomcat 11 embutido, sem framework: roteador próprio, erros em `application/problem+json` (RFC 9457), JDBC com HikariCP e migrações Flyway.
- **Quadros e colunas**: criar (com *A fazer*, *Em andamento* e *Concluído*), listar, detalhar, renomear e excluir; coluna só é excluída vazia.
- **Tarefas**: criar, editar, mover entre colunas e dentro da coluna, excluir; **prazo** (data) e **prioridade** (Baixa, Média, Alta, Urgente) obrigatórios.
- **Ordenação** por posição com espaçamento e reindexação automática (ADR 001).
- **Concorrência**: versão por tarefa e `409 CONFLITO_VERSAO`; bloqueio de coluna e tarefa ao mover (ADR 002).
- **Histórico**: evento gravado na mesma transação de cada escrita (a leitura chega numa próxima versão).
- **Front-end** em React + Vite + TypeScript: lista de quadros, quadro com arrastar e soltar (mouse, toque e teclado), atualização otimista com desfazer no conflito, editor de tarefa, renomear e excluir colunas e quadros, selos de prioridade e prazo.
- **Testes**: 43 unitários e 48 de integração com PostgreSQL real (Testcontainers).
- **Documentação**: escopo, arquitetura, contrato da API, ADRs 001 a 006, guia de contribuição e template de PR.

### Corrigido

- Ordem dos métodos no header `Allow` das respostas `405` agora é sempre alfabética.

[Não lançado]: https://github.com/daniel-naf/kanban-tarefas-forense/compare/v1.0.1...develop
[1.0.1]: https://github.com/daniel-naf/kanban-tarefas-forense/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/daniel-naf/kanban-tarefas-forense/compare/v0.2.0...v1.0.0
[0.2.0]: https://github.com/daniel-naf/kanban-tarefas-forense/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/daniel-naf/kanban-tarefas-forense/releases/tag/v0.1.0
