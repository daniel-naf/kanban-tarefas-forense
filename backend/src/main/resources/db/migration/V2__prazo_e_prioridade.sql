-- Toda tarefa passa a ter prazo (só a data) e prioridade obrigatórios.

ALTER TABLE tarefa
    ADD COLUMN prazo      date,
    ADD COLUMN prioridade varchar(10);

-- Tarefas que já existirem em algum ambiente recebem valores padrão antes de as colunas
-- virarem obrigatórias: prioridade média e prazo uma semana após a criação.
UPDATE tarefa
SET prazo      = (criado_em AT TIME ZONE 'America/Sao_Paulo')::date + 7,
    prioridade = 'MEDIA'
WHERE prazo IS NULL;

ALTER TABLE tarefa
    ALTER COLUMN prazo SET NOT NULL,
    ALTER COLUMN prioridade SET NOT NULL,
    ADD CONSTRAINT ck_tarefa_prioridade CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'URGENTE'));
