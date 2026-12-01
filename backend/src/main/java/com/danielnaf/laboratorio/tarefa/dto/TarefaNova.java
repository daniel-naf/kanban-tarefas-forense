package com.danielnaf.laboratorio.tarefa.dto;

/**
 * Corpo de {@code POST /api/quadros/{id}/tarefas}. Prazo ({@code AAAA-MM-DD}) e prioridade chegam como texto
 * para a validação devolver erro por campo em vez de um JSON inválido genérico.
 */
public record TarefaNova(Long colunaId, String titulo, String descricao, String prazo, String prioridade) {
}
