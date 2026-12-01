package com.danielnaf.laboratorio.prova.dto;

import java.math.BigDecimal;

/**
 * Corpo de {@code PATCH /api/provas/{id}}. Os flags distinguem campo ausente (não altera) de campo presente
 * com {@code null}: {@code "conteudo": null} limpa o conteúdo e {@code "nota": null} apaga a nota;
 * título e data não aceitam {@code null}.
 */
public record EdicaoProva(boolean alterarTitulo, String titulo,
                          boolean alterarData, String data,
                          boolean alterarConteudo, String conteudo,
                          boolean alterarNota, BigDecimal nota) {

    public boolean alteraAlgo() {
        return alterarTitulo || alterarData || alterarConteudo || alterarNota;
    }
}
