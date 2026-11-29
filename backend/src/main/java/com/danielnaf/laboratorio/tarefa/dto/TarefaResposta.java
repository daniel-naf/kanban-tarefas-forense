package com.danielnaf.laboratorio.tarefa.dto;

import java.time.Instant;

/** Tarefa como exposta na API. A posição não é exposta: o front usa a ordem da lista. */
public record TarefaResposta(long id, long colunaId, String titulo, String descricao, int versao,
                             Instant criadoEm, Instant atualizadoEm) {
}
