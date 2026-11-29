<!--
Título do PR no padrão Conventional Commits: tipo(escopo): resumo no imperativo
  ex.: feat(tarefa): adiciona endpoint para mover tarefas
Tipos: feat, fix, refactor, test, docs, chore, ci, perf, style
Base: develop (só develop → main no fechamento de uma versão)
-->

## Resumo

<!-- Uma ou duas frases: o que este PR entrega e por quê. -->

## Tipo de mudança

- [ ] `feat`: nova funcionalidade
- [ ] `fix`: correção de bug
- [ ] `refactor`: mudança interna sem alterar comportamento
- [ ] `test`: testes novos ou ajustados
- [ ] `docs`: documentação
- [ ] `chore` / `ci`: build, dependências, configuração

## O que mudou

<!-- Lista objetiva, agrupada por área (back-end, banco, front, docs). -->

-

## Contrato da API

<!-- Endpoints criados ou alterados, e se docs/api.md foi atualizado. Apague se não se aplica. -->

- [ ] Não altera a API
- [ ] Altera a API e `docs/api.md` foi atualizado

## Banco de dados

<!-- Migrações Flyway novas (nunca editar uma já mergeada). Apague se não se aplica. -->

- [ ] Sem migração
- [ ] Nova migração: `V__`

## Como testar

<!-- Passos para quem revisa reproduzir. -->

```bash
cd backend
./mvnw verify
```

## Testes

- [ ] Testes unitários (`*Test`) adicionados ou ajustados
- [ ] Testes de integração (`*IT`) adicionados ou ajustados
- [ ] `./mvnw verify` passa localmente
- [ ] `*IT` executados com Docker (se não, explique abaixo)

## Checklist

- [ ] Título e commits seguem Conventional Commits
- [ ] Branch no padrão `tipo/descricao-em-kebab-case`, saindo de `develop`
- [ ] Sem segredos, `.env` ou credenciais no diff
- [ ] Decisão técnica relevante registrada em `docs/adr/`
- [ ] Escopo de acordo com `docs/escopo.md`

## Observações para revisão

<!-- Pontos de atenção, trade-offs, o que ficou para depois. Issues relacionadas: Closes #N -->
