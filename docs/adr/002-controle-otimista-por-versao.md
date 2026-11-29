# ADR 002: Controle de concorrência otimista por versão

**Status:** aceito (revisado em 29/11/2026 para conciliar com o bloqueio no mover e, na implementação, para usar o mesmo padrão em todas as escritas)

## Contexto

Duas abas (ou dois dispositivos) podem editar ou mover a mesma tarefa ao mesmo tempo, e a última escrita sobrescreveria a anterior sem aviso. Além disso, dois movimentos simultâneos para a mesma coluna podem calcular a mesma posição.

## Decisão

A tabela `tarefa` tem a coluna `versao`, e **o cliente envia a versão que conhece em toda escrita** (`PATCH`, `mover`, `DELETE`).

Toda escrita em tarefa segue o mesmo padrão, numa transação curta:

1. `SELECT ... FROM tarefa t JOIN quadro q ... WHERE t.id = ? AND q.usuario_id = ? FOR UPDATE OF t`: não achou → `404`;
2. compara a `versao` lida com a enviada: diferente → `409 CONFLITO_VERSAO`;
3. escreve com `versao = versao + 1` (exceto exclusão) e grava o evento de histórico.

Ler antes de escrever (em vez de um `UPDATE ... WHERE versao = ?` condicional) permite distinguir `404` de `409` sem uma segunda consulta e guardar os valores antigos no evento (`tituloAnterior`, `deColuna`).

**Mover** precisa ainda ler posições de outras tarefas da coluna destino, então trava **antes** a coluna destino. A ordem é sempre: coluna destino → tarefa. Criar tarefa e excluir coluna também travam a coluna, o que serializa tudo que mexe na ordem ou no conteúdo de uma coluna.

Editar sem mudança real (mesmo título e descrição) devolve a tarefa sem incrementar a versão nem gerar evento.

O bloqueio protege a consistência das posições; a versão detecta que o cliente agiu sobre um estado antigo. Um não substitui o outro.

## Consequências

- Conflitos são detectados sem bloqueios longos: os locks duram só a transação do mover.
- A ordem fixa (coluna, depois tarefa) evita deadlock entre movimentos concorrentes.
- O front precisa guardar a `versao` de cada tarefa, tratar o `409`, desfazer a atualização otimista e recarregar o quadro.
