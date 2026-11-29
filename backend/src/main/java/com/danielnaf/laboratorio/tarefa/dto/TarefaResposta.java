package com.danielnaf.laboratorio.tarefa.dto;

import com.danielnaf.laboratorio.tarefa.Prioridade;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Tarefa como exposta na API. A posição não é exposta: o front usa a ordem da lista.
 * {@code prazo} sai como {@code "AAAA-MM-DD"}.
 */
public record TarefaResposta(long id, long colunaId, String titulo, String descricao, LocalDate prazo,
                             Prioridade prioridade, int versao, Instant criadoEm, Instant atualizadoEm) {
}
