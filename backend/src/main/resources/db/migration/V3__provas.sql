-- Provas: ficam no quadro, mas fora do kanban. Não têm coluna nem posição: só uma data.
-- Depois da data, o front as mostra como "realizadas"; a nota (0 a 10) é preenchida depois.

CREATE TABLE prova (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quadro_id     bigint        NOT NULL REFERENCES quadro (id) ON DELETE CASCADE,
    titulo        varchar(200)  NOT NULL,
    data          date          NOT NULL,
    conteudo      varchar(5000),
    nota          numeric(4, 2),
    criado_em     timestamptz   NOT NULL DEFAULT now(),
    atualizado_em timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_prova_nota CHECK (nota IS NULL OR nota BETWEEN 0 AND 10)
);

-- A lista do quadro sai sempre por data.
CREATE INDEX ix_prova_quadro_data ON prova (quadro_id, data, id);

-- Novos tipos no histórico. O id da prova vai em "dados" (a coluna tarefa_id fica nula).
ALTER TABLE evento DROP CONSTRAINT ck_evento_tipo;
ALTER TABLE evento ADD CONSTRAINT ck_evento_tipo CHECK (tipo IN (
    'QUADRO_CRIADO', 'QUADRO_RENOMEADO',
    'COLUNA_CRIADA', 'COLUNA_RENOMEADA', 'COLUNA_EXCLUIDA',
    'TAREFA_CRIADA', 'TAREFA_EDITADA', 'TAREFA_MOVIDA', 'TAREFA_EXCLUIDA',
    'PROVA_CRIADA', 'PROVA_EDITADA', 'PROVA_EXCLUIDA'
));
