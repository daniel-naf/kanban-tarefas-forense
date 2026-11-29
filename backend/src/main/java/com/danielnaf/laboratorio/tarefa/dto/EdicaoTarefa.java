package com.danielnaf.laboratorio.tarefa.dto;

/**
 * Corpo de {@code PATCH /api/tarefas/{id}}. Os flags distinguem campo ausente (não altera)
 * de campo presente com {@code null} ({@code "descricao": null} limpa a descrição).
 */
public record EdicaoTarefa(boolean alterarTitulo, String titulo, boolean alterarDescricao, String descricao,
                           Integer versao) {
}
