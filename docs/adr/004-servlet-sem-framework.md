# ADR 004: Jakarta Servlet sem framework, com Tomcat embutido

**Status:** aceito (29/11/2026). Substitui a escolha inicial de Spring Boot.

## Contexto

O objetivo do projeto inclui entender o que um framework faz por baixo: ciclo de vida da requisição, filtros, roteamento, transações e tratamento de erro. Spring Boot esconde tudo isso. A API tem poucos endpoints, o que torna viável fazer à mão.

## Decisão

- **Jakarta Servlet 6.1** sobre **Tomcat 11 embutido** (`tomcat-embed-core`). `Aplicacao.main()` lê a configuração, roda o Flyway, cria o pool, monta as dependências manualmente e inicia o Tomcat. O artefato é um JAR executável (`maven-shade-plugin`), em vez de um WAR implantado num Tomcat externo.
- **Front-controller**: um único `ApiServlet` em `/api/*` sobrescreve `service()` e delega a um `Roteador` com rotas declaradas como `rotas.get("/quadros/{id}", quadros::detalhar)`. O roteador extrai os parâmetros de caminho e diferencia `404 ROTA_INEXISTENTE` de `405 METODO_NAO_PERMITIDO`. O Servlet 6.1 já tem `doPatch`, mas como o roteamento é por tabela isso não faz diferença.
- **Tratamento de erro**: `ApiServlet` captura `ApiException` (status + código) e exceções inesperadas, e escreve `application/problem+json`.
- **Filtro**: `FiltroJwt` registrado em `/api/*`; só identifica o usuário, quem exige login é a rota (ver ADR 006).
- **Estáticos**: se `FRONTEND_DIR` estiver definido, o `DefaultServlet` serve o build do front em `/`, com fallback para `index.html` nas rotas do React.
- **Injeção de dependências**: manual, por construtor. Sem contêiner de DI.

## Consequências

- Inicialização em poucas centenas de milissegundos, JAR pequeno e nenhuma "mágica" de anotações.
- Escrevemos nós mesmos: roteador, conversão de JSON, validação, transação e respostas de erro. É mais código, mas código testável e pequeno.
- Integração com Tomcat embutido em porta aleatória deixa os testes de ponta a ponta simples.
- O `maven-shade-plugin` precisa do `ServicesResourceTransformer`: Flyway e jjwt carregam implementações via `ServiceLoader`, e sem ele o JAR final falha em tempo de execução.
