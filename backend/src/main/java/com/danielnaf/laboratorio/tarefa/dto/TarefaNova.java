package com.danielnaf.laboratorio.tarefa.dto;

/** Corpo de {@code POST /api/quadros/{id}/tarefas}. */
public record TarefaNova(Long colunaId, String titulo, String descricao) {
}
