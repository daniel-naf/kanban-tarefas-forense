# Contrato da API

Base: `/api`. Corpo em JSON (`application/json; charset=UTF-8`), exceto a exportação CSV.

## Convenções

- **Autenticação**: todas as rotas, exceto `/api/auth/*`, exigem `Authorization: Bearer <token>`. Sem token ou com token inválido/expirado → `401`.
- **Posse**: recurso que não existe **ou** pertence a outro usuário → `404` (não revela existência).
- **IDs**: inteiros (`bigint`).
- **Datas**: ISO-8601 em UTC, ex.: `"2026-11-29T17:03:00Z"`.
- **Campos**: `camelCase` no JSON, `snake_case` no banco.
- **Texto**: `trim()` aplicado antes de validar; string vazia após o trim é inválida.

## Formato de erro

[RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), `Content-Type: application/problem+json`, com o campo extra `codigo` (estável, para o front tratar) e `erros` em falhas de validação.

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "codigo": "VALIDACAO",
  "detail": "Um ou mais campos são inválidos.",
  "erros": [{ "campo": "titulo", "mensagem": "deve ter entre 1 e 200 caracteres" }]
}
```

| Status | `codigo`               | Quando                                                       |
|--------|------------------------|--------------------------------------------------------------|
| 400    | `VALIDACAO`            | Campo ausente, vazio ou fora do limite                       |
| 400    | `JSON_INVALIDO`        | Corpo não é JSON válido ou tem tipo errado                   |
| 401    | `NAO_AUTENTICADO`      | Token ausente, inválido ou expirado                          |
| 401    | `CREDENCIAIS_INVALIDAS`| Login com e-mail ou senha errados (mesma resposta para ambos)|
| 403    | `CADASTRO_FECHADO`     | Registro com `CADASTRO_ABERTO=false`                         |
| 404    | `NAO_ENCONTRADO`       | Recurso inexistente ou de outro usuário                      |
| 404    | `ROTA_INEXISTENTE`     | Caminho não mapeado                                          |
| 405    | `METODO_NAO_PERMITIDO` | Caminho existe, método não                                   |
| 409    | `EMAIL_EM_USO`         | Registro com e-mail já cadastrado                            |
| 409    | `CONFLITO_VERSAO`      | `versao` enviada difere da atual                             |
| 409    | `VIZINHOS_INVALIDOS`   | Vizinhos do mover inexistentes, fora da coluna destino, fora de ordem ou não adjacentes |
| 409    | `COLUNA_NAO_VAZIA`     | Exclusão de coluna com tarefas                               |
| 415    | `TIPO_NAO_SUPORTADO`   | Corpo sem `Content-Type: application/json`                   |
| 500    | `ERRO_INTERNO`         | Falha inesperada (detalhe só no log)                         |
| 503    | `BANCO_INDISPONIVEL`   | `GET /api/saude` sem conexão com o banco                     |

## Limites de campos

| Campo                | Regra                                   |
|----------------------|-----------------------------------------|
| `usuario.email`      | formato de e-mail, até 254, salvo em minúsculas |
| `usuario.nome`       | 1–100                                   |
| `senha`              | 8–72 caracteres (limite do BCrypt)      |
| `quadro.titulo`      | 1–100                                   |
| `coluna.nome`        | 1–50                                    |
| `tarefa.titulo`      | 1–200                                   |
| `tarefa.descricao`   | opcional, até 5 000                     |
| `tarefa.prazo`       | obrigatório, data `AAAA-MM-DD`          |
| `tarefa.prioridade`  | obrigatória: `BAIXA`, `MEDIA`, `ALTA` ou `URGENTE` |

---

## Saúde

### `GET /api/saude` → `200`

Pública (não exige token). Confere a conexão com o banco; usada pelo deploy como health check.

```json
{ "status": "ok" }
```

Erro: `503 BANCO_INDISPONIVEL`.

---

## Autenticação

### `POST /api/auth/registro` → `201` + `Location: /api/usuarios/me`

Pública.

```json
{ "email": "ana@exemplo.com", "nome": "Ana", "senha": "segredo123" }
```

Já devolve a sessão (resposta igual à do login), para o usuário entrar direto. E-mail é gravado em minúsculas; a senha precisa ter de 8 caracteres a 72 bytes (limite do BCrypt). Erros: `400 VALIDACAO`, `409 EMAIL_EM_USO` (também com outras maiúsculas) e `403 CADASTRO_FECHADO` quando a aplicação roda com `CADASTRO_ABERTO=false`.

### `POST /api/auth/login` → `200`

```json
{ "email": "ana@exemplo.com", "senha": "segredo123" }
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiraEm": "2026-11-30T01:03:00Z",
  "usuario": { "id": 1, "email": "ana@exemplo.com", "nome": "Ana", "criadoEm": "2026-11-29T17:00:00Z" }
}
```

Pública. Erros: `400 VALIDACAO`, `401 CREDENCIAIS_INVALIDAS` (mesmo corpo para e-mail inexistente e senha errada).

Token: HS256, claims `sub` (id do usuário), `iss` = `kanban-forense`, `iat`, `exp`.

### `GET /api/usuarios/me` → `200`

```json
{ "id": 1, "email": "ana@exemplo.com", "nome": "Ana", "criadoEm": "2026-11-29T17:00:00Z" }
```

Exige token. Token válido de um usuário que não existe mais → `401 NAO_AUTENTICADO`.

---

## Quadros

### `GET /api/quadros` → `200`

Ordenado por `criadoEm` decrescente, sem paginação (uso pessoal).

```json
[{ "id": 7, "titulo": "Estudos", "criadoEm": "2026-11-29T17:03:00Z" }]
```

### `POST /api/quadros` → `201` + `Location: /api/quadros/7`

```json
{ "titulo": "Estudos" }
```

Cria as colunas *A fazer*, *Em andamento* e *Concluído*. Devolve o quadro completo (mesmo formato do `GET /api/quadros/{id}`). Evento: `QUADRO_CRIADO`.

### `GET /api/quadros/{id}` → `200`

Colunas e tarefas já ordenadas por posição. A `posicao` não é exposta: o front usa a ordem do array.

```json
{
  "id": 7,
  "titulo": "Estudos",
  "criadoEm": "2026-11-29T17:03:00Z",
  "colunas": [
    {
      "id": 21,
      "nome": "A fazer",
      "tarefas": [
        {
          "id": 101,
          "colunaId": 21,
          "titulo": "Ler sobre Servlet 6.1",
          "descricao": null,
          "prazo": "2026-12-04",
          "prioridade": "ALTA",
          "versao": 0,
          "criadoEm": "2026-11-29T17:05:00Z",
          "atualizadoEm": "2026-11-29T17:05:00Z"
        }
      ]
    },
    { "id": 22, "nome": "Em andamento", "tarefas": [] },
    { "id": 23, "nome": "Concluído", "tarefas": [] }
  ]
}
```

### `PUT /api/quadros/{id}` → `200`

```json
{ "titulo": "Estudos 2027" }
```

Devolve `{ id, titulo, criadoEm }`. Evento: `QUADRO_RENOMEADO` (só se o título mudou).

### `DELETE /api/quadros/{id}` → `204`

Remove colunas, tarefas e histórico em cascata.

---

## Colunas

### `POST /api/quadros/{id}/colunas` → `201`

```json
{ "nome": "Revisão" }
```

Entra no fim do quadro. Devolve `{ id, nome, tarefas: [] }`. Evento: `COLUNA_CRIADA`.

### `PATCH /api/colunas/{id}` → `200`

```json
{ "nome": "Em revisão" }
```

Devolve `{ id, nome }`. Evento: `COLUNA_RENOMEADA` (só se o nome mudou).

### `DELETE /api/colunas/{id}` → `204`

Erro: `409 COLUNA_NAO_VAZIA`. Evento: `COLUNA_EXCLUIDA`.

---

## Tarefas

### `POST /api/quadros/{id}/tarefas` → `201` + `Location: /api/tarefas/101`

```json
{ "colunaId": 21, "titulo": "Ler sobre Servlet 6.1", "descricao": null, "prazo": "2026-12-04", "prioridade": "ALTA" }
```

`prazo` (só a data, `AAAA-MM-DD`) e `prioridade` (`BAIXA`, `MEDIA`, `ALTA` ou `URGENTE`) são **obrigatórios**. A API aceita prazo no passado; o front só oferece datas a partir de hoje na criação. Entra no fim da coluna (`maior posição + 1000`). `colunaId` precisa ser do mesmo quadro, senão `404`. Devolve a tarefa. Evento: `TAREFA_CRIADA`.

### `PATCH /api/tarefas/{id}` → `200`

Campos opcionais, mas ao menos um entre `titulo`, `descricao`, `prazo` e `prioridade`; `versao` é obrigatória. `"descricao": null` limpa a descrição; `prazo` e `prioridade` não aceitam `null` (`400 VALIDACAO`).

```json
{ "titulo": "Ler a especificação Servlet 6.1", "versao": 0 }
```

Devolve a tarefa com `versao` incrementada. Se nada mudou de fato, devolve a tarefa como está, sem incrementar a versão nem gerar evento. Campo com tipo errado (ex.: `"titulo": 42`) → `400 JSON_INVALIDO`. Erros: `409 CONFLITO_VERSAO`. Evento: `TAREFA_EDITADA`.

### `POST /api/tarefas/{id}/mover` → `200`

```json
{ "colunaId": 22, "anteriorId": 130, "proximoId": null, "versao": 1 }
```

`anteriorId` e `proximoId` são as tarefas que ficarão imediatamente acima e abaixo na coluna destino (`null` = ponta; os dois `null` = coluna vazia). Eles precisam ser adjacentes na coluna destino, ignorando a própria tarefa; caso contrário, o cliente está desatualizado e recebe `409 VIZINHOS_INVALIDOS`. Regras em [ADR 001](adr/001-posicao-com-espacamento.md). Devolve a tarefa atualizada. Erros: `404`, `409 CONFLITO_VERSAO`, `409 VIZINHOS_INVALIDOS`. Evento: `TAREFA_MOVIDA`.

### `DELETE /api/tarefas/{id}?versao=3` → `204`

`versao` é obrigatória para não apagar uma tarefa editada em outra aba; ausente ou não numérica → `400 VALIDACAO`. Erro: `409 CONFLITO_VERSAO`. Evento: `TAREFA_EXCLUIDA`.

---

## Provas

Provas ficam fora do kanban: não têm coluna, posição nem `versao` (a última gravação vale). Recurso de outro usuário → `404`.

### `GET /api/quadros/{id}/provas` → `200`

Lista ordenada por `data` (e `id` no empate). O front separa "próximas" (data ≥ hoje) de "realizadas".

```json
[
  {
    "id": 3,
    "quadroId": 7,
    "titulo": "Anatomia",
    "data": "2027-04-10",
    "conteudo": "Sistema nervoso",
    "nota": null,
    "criadoEm": "2026-11-30T22:40:00Z",
    "atualizadoEm": "2026-11-30T22:40:00Z"
  }
]
```

### `POST /api/quadros/{id}/provas` → `201` + `Location: /api/provas/3`

```json
{ "titulo": "Anatomia", "data": "2027-04-10", "conteudo": "Sistema nervoso" }
```

`titulo` (1–200) e `data` (`AAAA-MM-DD`) obrigatórios; `conteudo` (até 5 000) e `nota` opcionais.

### `PATCH /api/provas/{id}` → `200`

Só os campos presentes mudam. `"conteudo": null` limpa o conteúdo e `"nota": null` apaga a nota; `titulo` e `data` não aceitam `null`. Corpo vazio → `400`.

```json
{ "nota": 8.5 }
```

`nota`: número de 0 a 10 com até duas casas decimais (texto → `400 JSON_INVALIDO`; fora da faixa → `400 VALIDACAO`). `8.5` e `8.50` são a mesma nota: não geram evento.

### `DELETE /api/provas/{id}` → `204`

---

## Histórico

### `GET /api/quadros/{id}/historico?limite=20&cursor=<opaco>` → `200`

Mais recentes primeiro. `limite` entre 1 e 100 (padrão 20). `cursor` vem da resposta anterior; ausente = primeira página.

```json
{
  "itens": [
    {
      "id": 512,
      "tipo": "TAREFA_MOVIDA",
      "tarefaId": 101,
      "criadoEm": "2026-11-29T17:20:00Z",
      "dados": { "titulo": "Ler sobre Servlet 6.1", "deColunaId": 21, "deColuna": "A fazer", "paraColunaId": 22, "paraColuna": "Em andamento" }
    }
  ],
  "proximoCursor": "NTEy"
}
```

`proximoCursor` é `null` quando não há mais páginas. Implementação: Base64 (URL-safe, sem `=`) do último `id`, consulta `WHERE quadro_id = ? AND id < ? ORDER BY id DESC LIMIT ?+1`. Eventos novos que chegam entre uma página e outra não deslocam as seguintes (não há `OFFSET`).

`dados` vem como objeto JSON. Erros: `limite` fora de 1–100 ou não numérico e `cursor` inválido → `400 VALIDACAO` com o campo correspondente; quadro de outro usuário → `404`.

### Tipos de evento

| `tipo`              | `tarefaId` | `dados`                                                                 |
|---------------------|------------|-------------------------------------------------------------------------|
| `QUADRO_CRIADO`     | —          | `{ "titulo" }`                                                          |
| `QUADRO_RENOMEADO`  | —          | `{ "de", "para" }`                                                      |
| `COLUNA_CRIADA`     | —          | `{ "colunaId", "nome" }`                                                |
| `COLUNA_RENOMEADA`  | —          | `{ "colunaId", "de", "para" }`                                          |
| `COLUNA_EXCLUIDA`   | —          | `{ "colunaId", "nome" }`                                                |
| `TAREFA_CRIADA`     | sim        | `{ "titulo", "colunaId", "coluna", "prazo", "prioridade" }`             |
| `TAREFA_EDITADA`    | sim        | `{ "titulo", "campos": [...], "tituloAnterior"?, "prazo"?, "prazoAnterior"?, "prioridade"?, "prioridadeAnterior"? }` (só os campos que mudaram) |
| `TAREFA_MOVIDA`     | sim        | `{ "titulo", "deColunaId", "deColuna", "paraColunaId", "paraColuna" }`  |
| `TAREFA_EXCLUIDA`   | vira `null`| `{ "titulo", "colunaId", "coluna" }`                                    |
| `PROVA_CRIADA`      | —          | `{ "provaId", "titulo", "data" }`                                       |
| `PROVA_EDITADA`     | —          | `{ "provaId", "titulo", "campos": [...], "tituloAnterior"?, "data"?, "dataAnterior"?, "nota"?, "notaAnterior"? }` (só os campos que mudaram; nota pode ser `null`) |
| `PROVA_EXCLUIDA`    | —          | `{ "provaId", "titulo", "data" }`                                       |

Nomes e títulos são copiados no evento para que o histórico continue legível após renomear ou excluir. Mover dentro da mesma coluna também gera `TAREFA_MOVIDA` (com `deColunaId == paraColunaId`).

---

## Exportação

### `GET /api/quadros/{id}/exportar.csv?separador=ponto-e-virgula&fuso=America/Sao_Paulo` → `200`

- `Content-Type: text/csv; charset=UTF-8`
- `Content-Disposition: attachment; filename="quadro-7-20261129.csv"`
- `separador`: `ponto-e-virgula` (padrão) ou `virgula`. `fuso`: qualquer ID IANA (padrão `America/Sao_Paulo`).

```
id;titulo;descricao;coluna;ordem;prazo;prioridade;criado_em;atualizado_em
101;Ler sobre Servlet 6.1;;A fazer;1;04/12/2026;Alta;29/11/2026 14:05;29/11/2026 14:05
```

Ordenação: colunas por posição, tarefas por posição; `ordem` é a posição 1-based dentro da coluna. `prioridade` sai com o rótulo em português (`Baixa`, `Média`, `Alta`, `Urgente`). O front envia `fuso` com o fuso do navegador. Detalhes de escape em [ADR 003](adr/003-exportacao-csv-em-streaming.md).

Erros são conferidos **antes** do primeiro byte do arquivo: `separador` ou `fuso` inválidos → `400 VALIDACAO` (com todos os campos errados); quadro de outro usuário → `404`. Nesses casos a resposta é `problem+json`, sem `Content-Disposition`.
