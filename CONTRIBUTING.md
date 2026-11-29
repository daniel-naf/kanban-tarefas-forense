# Guia de contribuição

Padrões de branch, commit e pull request seguidos do início ao fim do projeto.

## Fluxo de branches

```mermaid
gitGraph
    commit id: "inicial"
    branch develop
    checkout develop
    branch feat/esqueleto-backend
    checkout feat/esqueleto-backend
    commit id: "feat(infra): ..."
    checkout develop
    merge feat/esqueleto-backend
    branch feat/crud-quadros
    checkout feat/crud-quadros
    commit id: "feat(quadro): ..."
    checkout develop
    merge feat/crud-quadros
    checkout main
    merge develop tag: "v0.1.0"
```

| Branch    | Papel                                                     | Recebe merge de                  |
|-----------|-----------------------------------------------------------|----------------------------------|
| `main`    | Versão estável, publicada. Cada merge recebe uma tag.     | `develop` (release), `fix/` urgente |
| `develop` | Integração: tudo que está pronto e revisado.              | branches de trabalho             |
| `tipo/...`| Trabalho em andamento, uma entrega por branch.            | —                                |

Regras:

1. Toda branch de trabalho **sai de `develop`** e volta para `develop` por PR.
2. Ninguém faz push direto em `main` nem em `develop`.
3. Quando um conjunto de entregas está pronto, abre-se um PR `develop → main` (release).
4. Correção urgente em produção: branch `fix/...` saindo de `main`, PR para `main` e, em seguida, o mesmo commit levado para `develop`.

### Nome da branch

```
<tipo>/<descricao-em-kebab-case>
```

- `tipo` é um dos tipos de commit abaixo.
- Descrição curta, em português, sem acentos, só minúsculas, números e hífen.

| Exemplo                        | Quando                            |
|--------------------------------|-----------------------------------|
| `feat/crud-quadros`            | nova funcionalidade               |
| `fix/conflito-ao-mover-tarefa` | correção de bug                   |
| `refactor/roteador-por-prefixo`| mudança interna                   |
| `test/isolamento-entre-usuarios`| só testes                        |
| `docs/contrato-historico`      | só documentação                   |
| `chore/atualiza-dependencias`  | build, dependências, configuração |

## Commits

Seguimos [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/):

```
<tipo>(<escopo opcional>): <descrição>

<corpo opcional: o porquê da mudança>

<rodapé opcional: BREAKING CHANGE, Closes #N>
```

### Tipos

| Tipo       | Uso                                                       |
|------------|-----------------------------------------------------------|
| `feat`     | nova funcionalidade para o usuário ou para a API          |
| `fix`      | correção de bug                                           |
| `refactor` | mudança de código que não altera comportamento            |
| `perf`     | melhoria de desempenho                                    |
| `test`     | testes novos ou corrigidos                                |
| `docs`     | documentação                                              |
| `style`    | formatação, sem mudança de lógica                         |
| `chore`    | build, dependências, configuração, tarefas de manutenção  |
| `ci`       | pipelines de integração contínua                          |

### Escopos

Os mesmos nomes das features do código: `auth`, `usuario`, `quadro`, `coluna`, `tarefa`, `historico`, `exportacao`, `seguranca`, `infra`, `banco`, `backend`, `frontend`, `tema`. Use o escopo quando a mudança se concentra numa área; omita quando é transversal.

### Regras da mensagem

- Descrição em português, no presente do indicativo, começando em minúscula, sem ponto final: `adiciona`, `corrige`, `remove` (e não "adicionado" ou "Adicionar").
- Primeira linha com até 72 caracteres.
- Corpo explica **por que**, não repete o diff.
- Mudança que quebra compatibilidade: `!` após o tipo (`feat(tarefa)!: ...`) e rodapé `BREAKING CHANGE: ...`.
- Um commit por mudança lógica; nada de "ajustes" ou "wip" em branch que vai para revisão.
- **Sem linhas de coautoria** (`Co-Authored-By`) ou atribuição a ferramentas.

Exemplos:

```
feat(tarefa): adiciona endpoint para mover tarefas entre colunas
fix(exportacao): escapa aspas duplas em descrições no CSV
chore(backend): atualiza Tomcat para 11.0.30
docs(api): documenta paginação do histórico
```

### Identidade

Os commits devem sair com o e-mail vinculado à conta dona do repositório no GitHub. Confira antes do primeiro commit numa máquina nova:

```bash
git config user.name
git config user.email
```

Se a configuração global for de outra conta, defina só para este repositório (sem `--global`).

## Pull requests

- **Base:** `develop`. Apenas o PR de release usa `main`.
- **Título:** no formato de commit, porque vira a mensagem do squash: `feat(quadro): adiciona CRUD de quadros e colunas`.
- **Descrição:** o [template](.github/pull_request_template.md) é preenchido automaticamente. Marque o que se aplica e apague as seções que não se aplicam.
- **Tamanho:** uma entrega por PR. Se a descrição precisa de "e também", provavelmente são dois PRs.
- **Antes de pedir revisão:** `./mvnw verify` passando, `docs/api.md` atualizado se a API mudou, ADR criado se houve decisão técnica relevante.
- **Banco:** migração Flyway já mergeada nunca é editada; mudanças vão numa nova `V<n>__descricao.sql`.

### Estratégia de merge

| PR                         | Estratégia            | Por quê                                                       |
|----------------------------|-----------------------|---------------------------------------------------------------|
| branch de trabalho → `develop` | **Squash and merge** | `develop` fica com um commit convencional por entrega         |
| `develop` → `main` (release)   | **Create a merge commit** | preserva o histórico da `develop` e marca o ponto da versão |

Depois do merge, a branch de trabalho é apagada.

## Versões

Versionamento semântico ([SemVer](https://semver.org/lang/pt-BR/)) a partir de `0.1.0`, com tag em cada merge na `main`:

- `MINOR` (`0.2.0`): conjunto de `feat`.
- `PATCH` (`0.2.1`): só `fix`.
- `MAJOR` (`1.0.0`): MVP completo e publicado.

PR de release: título `chore(release): v0.2.0`, descrição listando os PRs incluídos.
