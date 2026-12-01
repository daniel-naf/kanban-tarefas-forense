package com.danielnaf.laboratorio.prova.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Prova como exposta na API. {@code data} sai como {@code "AAAA-MM-DD"}; {@code nota} é nula até ser lançada. */
public record ProvaResposta(long id, long quadroId, String titulo, LocalDate data, String conteudo,
                            BigDecimal nota, Instant criadoEm, Instant atualizadoEm) {
}
