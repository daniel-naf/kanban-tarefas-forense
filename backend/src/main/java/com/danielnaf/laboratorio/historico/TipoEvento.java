package com.danielnaf.laboratorio.historico;

/** Tipos de evento do histórico. Precisam bater com o CHECK {@code ck_evento_tipo} da migração V1. */
public enum TipoEvento {
    QUADRO_CRIADO,
    QUADRO_RENOMEADO,
    COLUNA_CRIADA,
    COLUNA_RENOMEADA,
    COLUNA_EXCLUIDA,
    TAREFA_CRIADA,
    TAREFA_EDITADA,
    TAREFA_MOVIDA,
    TAREFA_EXCLUIDA
}
