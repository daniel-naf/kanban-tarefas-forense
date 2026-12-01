# ADR 001: Posição de tarefas com espaçamento

**Status:** aceito (revisado em 29/11/2026 com as regras de cálculo)

## Contexto

Ao mover uma tarefa, a ordem dentro da coluna precisa ser mantida. Usar posições sequenciais (1, 2, 3...) obriga a reescrever todas as tarefas abaixo a cada movimento.

## Decisão

A coluna `posicao` é `numeric(20,10)` e as tarefas recebem valores espaçados de `ESPACO = 1000`. O cliente informa os vizinhos (`anteriorId`, `proximoId`) na coluna destino e o `PosicaoService` calcula:

| Vizinhos informados        | Nova posição                         |
|----------------------------|--------------------------------------|
| nenhum (coluna vazia)      | `ESPACO`                             |
| só `anteriorId` (fim)      | `anterior + ESPACO`                  |
| só `proximoId` (início)    | `proximo - ESPACO` (pode ser negativa)|
| ambos                      | `(anterior + proximo) / 2`           |

Validações (falha → `409 VIZINHOS_INVALIDOS`): os vizinhos existem, estão na coluna destino, não são a própria tarefa, `anterior < proximo` e são **adjacentes**: nenhuma outra tarefa da coluna fica entre eles (ou antes de `proximo`, ou depois de `anterior`, nas pontas; sem vizinhos, a coluna precisa estar vazia). Vizinhos não adjacentes significam que o cliente está com o quadro desatualizado; aceitar o pedido colocaria a tarefa num lugar diferente do que o usuário viu.

Reindexar não altera a `versao` das outras tarefas: a ordem que o usuário vê continua a mesma.

Se `proximo - anterior < LIMITE = 0,000001`, a coluna é **reindexada** (`ESPACO`, `2 × ESPACO`, … na ordem atual) dentro da mesma transação, e o cálculo é refeito. Com espaçamento 1000, isso exige cerca de 30 inserções seguidas no mesmo ponto.

Colunas usam a mesma regra; por enquanto só são criadas no fim.

## Consequências

- Mover uma tarefa normalmente atualiza uma única linha.
- A reindexação é rara e fica isolada no `PosicaoService`, que recebe e devolve `BigDecimal` e é testável sem banco.
- A posição nunca é exposta na API: o front só conhece a ordem.
