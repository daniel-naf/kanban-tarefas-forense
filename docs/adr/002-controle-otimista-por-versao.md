# ADR 002: Controle de concorrência otimista por versão

**Status:** aceito (revisado em 29/11/2026 para conciliar com o bloqueio no mover)

## Contexto

Duas abas (ou dois dispositivos) podem editar ou mover a mesma tarefa ao mesmo tempo, e a última escrita sobrescreveria a anterior sem aviso. Além disso, dois movimentos simultâneos para a mesma coluna podem calcular a mesma posição.

## Decisão

A tabela `tarefa` tem a coluna `versao`, e **o cliente envia a versão que conhece em toda escrita** (`PATCH`, `mover`, `DELETE`).

- **Editar e excluir**: `UPDATE/DELETE ... WHERE id = ? AND versao = ?`. Nenhuma linha afetada → verifica se a tarefa existe: se sim, `409 CONFLITO_VERSAO`; se não, `404`.
- **Mover**: precisa ler posições antes de escrever, então usa bloqueio curto dentro da transação, sempre nesta ordem:
  1. `SELECT ... FROM coluna WHERE id = :destino FOR UPDATE` — serializa cálculos de posição na coluna destino;
  2. `SELECT ... FROM tarefa WHERE id = :id FOR UPDATE` — confere `versao`, senão `409 CONFLITO_VERSAO`;
  3. lê os vizinhos, calcula a posição e faz `UPDATE ... SET versao = versao + 1`.

O bloqueio protege a consistência das posições; a versão detecta que o cliente agiu sobre um estado antigo. Um não substitui o outro.

## Consequências

- Conflitos são detectados sem bloqueios longos: os locks duram só a transação do mover.
- A ordem fixa (coluna, depois tarefa) evita deadlock entre movimentos concorrentes.
- O front precisa guardar a `versao` de cada tarefa, tratar o `409`, desfazer a atualização otimista e recarregar o quadro.
