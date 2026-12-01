# ADR 005: JDBC puro, sem ORM

**Status:** aceito (29/11/2026). Substitui Spring Data JPA.

## Contexto

Sem Spring, usar JPA exigiria configurar Hibernate à mão. As regras centrais do projeto dependem de SQL específico: `SELECT ... FOR UPDATE`, `UPDATE ... WHERE versao = ?`, `jsonb`, paginação por cursor e leitura em streaming. Tudo isso fica mais claro e previsível em SQL explícito.

## Decisão

- **JDBC** com `PreparedStatement` em DAOs por feature (`QuadroDao`, `TarefaDao`, ...), e **HikariCP** como pool.
- **Transações** explícitas por um utilitário `Transacao`: `transacao.executar(conn -> ...)` desliga o auto-commit, faz commit no sucesso e rollback em qualquer exceção. DAOs recebem a `Connection` e nunca abrem ou fecham transação.
- Os services são donos da transação: um caso de uso equivale a uma transação, incluindo a gravação do evento de histórico.
- `jsonb` é gravado com `?::jsonb` e uma string serializada pelo Jackson.
- Sem SQL concatenado com entrada do usuário; tudo por parâmetro.

## Consequências

- Controle total sobre consultas, locks e índices; nenhuma consulta N+1 escondida.
- Mapeamento `ResultSet` → objeto é escrito à mão (`record`s Java ajudam a manter isso curto).
- Os testes de DAO são de integração (Testcontainers), já que o SQL é a lógica.
