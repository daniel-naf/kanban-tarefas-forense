# ADR 003: Exportação CSV em streaming

**Status:** aceito (revisado em 29/11/2026 para Servlet/JDBC e Excel pt-BR)

## Contexto

A exportação de um quadro com muitas tarefas não deve carregar tudo na memória antes de responder. O arquivo será aberto principalmente no Excel em português, que usa `;` como separador de lista.

## Decisão

- **Streaming de ponta a ponta**: a rota devolve uma `Resposta.arquivo(...)` com uma `Escrita`, que o `ApiServlet` chama passando o `response.getWriter()`; as linhas vão saindo conforme são lidas. Parâmetros e posse do quadro são conferidos antes (`ExportacaoService.preparar`), para ainda dar para responder `400`/`404` em JSON. Na leitura, a conexão fica com `autoCommit = false` e `setFetchSize(500)`; sem isso, o driver do PostgreSQL carrega o resultado inteiro na memória.
- **Formato**: regras de escape da RFC 4180 — campo com separador, aspas, `\r` ou `\n` vai entre aspas, e aspas internas são duplicadas. Linhas terminam em `\r\n`. O arquivo começa com BOM UTF-8 para o Excel exibir acentos.
- **Separador**: `;` por padrão, `,` com `?separador=virgula`. Não usamos a linha `sep=;`, porque ela faz o Excel ignorar o BOM.
- **Injeção de fórmula**: campos de texto que começam com `=`, `+`, `-`, `@`, tab ou `\r` recebem um `'` na frente (recomendação OWASP para CSV injection).
- **Datas**: `dd/MM/yyyy HH:mm` no fuso informado em `?fuso=` (padrão `America/Sao_Paulo`).
- **Cabeçalhos**: os headers HTTP são definidos antes da primeira escrita. Se a escrita falhar antes de qualquer byte sair (a resposta ainda não foi "comprometida"), o `ApiServlet` descarta tudo e responde `problem+json`; se falhar no meio, o erro só vai para o log, porque a resposta já foi enviada.

## Consequências

- Uso de memória constante, independente do tamanho do quadro.
- A lógica de escape, separador e proteção contra fórmula fica no `CsvWriter`, que recebe um `Writer` e tem testes unitários próprios.
- O arquivo não é RFC 4180 estrito quando o separador é `;`, mas abre corretamente no Excel pt-BR, que é o caso de uso principal.
