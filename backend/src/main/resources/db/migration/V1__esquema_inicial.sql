-- Esquema inicial. Ver docs/arquitetura.md (Modelo de dados) e docs/api.md.

CREATE TABLE usuario (
    id          bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email       varchar(254) NOT NULL,
    senha_hash  varchar(100) NOT NULL,
    nome        varchar(100) NOT NULL,
    criado_em   timestamptz  NOT NULL DEFAULT now()
);

-- A aplicação já grava em minúsculas; o índice garante unicidade mesmo assim.
CREATE UNIQUE INDEX uq_usuario_email ON usuario (lower(email));


CREATE TABLE quadro (
    id          bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id  bigint       NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    titulo      varchar(100) NOT NULL,
    criado_em   timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX ix_quadro_usuario ON quadro (usuario_id, criado_em DESC);


CREATE TABLE coluna (
    id          bigint         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quadro_id   bigint         NOT NULL REFERENCES quadro (id) ON DELETE CASCADE,
    nome        varchar(50)    NOT NULL,
    posicao     numeric(20,10) NOT NULL,
    criado_em   timestamptz    NOT NULL DEFAULT now(),
    -- Alvo da FK composta em tarefa (garante coluna do mesmo quadro).
    CONSTRAINT uq_coluna_id_quadro UNIQUE (id, quadro_id)
);

CREATE INDEX ix_coluna_quadro_posicao ON coluna (quadro_id, posicao);


CREATE TABLE tarefa (
    id             bigint         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quadro_id      bigint         NOT NULL REFERENCES quadro (id) ON DELETE CASCADE,
    coluna_id      bigint         NOT NULL,
    titulo         varchar(200)   NOT NULL,
    descricao      varchar(5000),
    posicao        numeric(20,10) NOT NULL,
    versao         integer        NOT NULL DEFAULT 0,
    criado_em      timestamptz    NOT NULL DEFAULT now(),
    atualizado_em  timestamptz    NOT NULL DEFAULT now(),
    -- NO ACTION (padrão), e não RESTRICT: a checagem fica para o fim do comando,
    -- então excluir um quadro (que apaga colunas e tarefas em cascata) funciona.
    -- Excluir uma coluna com tarefas falha, e a API responde 409 COLUNA_NAO_VAZIA.
    CONSTRAINT fk_tarefa_coluna FOREIGN KEY (coluna_id, quadro_id)
        REFERENCES coluna (id, quadro_id)
);

CREATE INDEX ix_tarefa_coluna_posicao ON tarefa (coluna_id, posicao);
CREATE INDEX ix_tarefa_quadro ON tarefa (quadro_id);


CREATE TABLE evento (
    id          bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quadro_id   bigint      NOT NULL REFERENCES quadro (id) ON DELETE CASCADE,
    usuario_id  bigint      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    -- O histórico sobrevive à exclusão da tarefa; o título fica copiado em "dados".
    tarefa_id   bigint      REFERENCES tarefa (id) ON DELETE SET NULL,
    tipo        varchar(40) NOT NULL,
    dados       jsonb       NOT NULL DEFAULT '{}'::jsonb,
    criado_em   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_evento_tipo CHECK (tipo IN (
        'QUADRO_CRIADO', 'QUADRO_RENOMEADO',
        'COLUNA_CRIADA', 'COLUNA_RENOMEADA', 'COLUNA_EXCLUIDA',
        'TAREFA_CRIADA', 'TAREFA_EDITADA', 'TAREFA_MOVIDA', 'TAREFA_EXCLUIDA'
    ))
);

-- Paginação por cursor: WHERE quadro_id = ? AND id < ? ORDER BY id DESC.
CREATE INDEX ix_evento_quadro_id ON evento (quadro_id, id DESC);
CREATE INDEX ix_evento_tarefa ON evento (tarefa_id);
