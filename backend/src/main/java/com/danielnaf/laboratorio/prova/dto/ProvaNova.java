package com.danielnaf.laboratorio.prova.dto;

import java.math.BigDecimal;

/**
 * Corpo de {@code POST /api/quadros/{id}/provas}. A data chega como texto ({@code AAAA-MM-DD}) para a
 * validação devolver erro por campo. A nota é opcional (serve para cadastrar uma prova que já aconteceu).
 */
public record ProvaNova(String titulo, String data, String conteudo, BigDecimal nota) {
}
