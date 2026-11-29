package com.danielnaf.laboratorio.tarefa.dto;

/**
 * Corpo de {@code POST /api/tarefas/{id}/mover}. {@code anteriorId} e {@code proximoId} são as tarefas
 * que ficarão imediatamente acima e abaixo na coluna destino ({@code null} = ponta).
 */
public record MoverTarefa(Long colunaId, Long anteriorId, Long proximoId, Integer versao) {
}
