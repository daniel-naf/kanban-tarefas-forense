package com.danielnaf.laboratorio.tarefa.dto;

/**
 * Corpo de {@code PATCH /api/tarefas/{id}}. Os flags distinguem campo ausente (não altera)
 * de campo presente com {@code null} ({@code "descricao": null} limpa a descrição;
 * prazo e prioridade não aceitam {@code null}).
 */
public record EdicaoTarefa(boolean alterarTitulo, String titulo,
                           boolean alterarDescricao, String descricao,
                           boolean alterarPrazo, String prazo,
                           boolean alterarPrioridade, String prioridade,
                           Integer versao) {

    public boolean alteraAlgo() {
        return alterarTitulo || alterarDescricao || alterarPrazo || alterarPrioridade;
    }
}
