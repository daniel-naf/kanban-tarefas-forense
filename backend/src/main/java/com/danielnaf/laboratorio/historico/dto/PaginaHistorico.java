package com.danielnaf.laboratorio.historico.dto;

import java.util.List;

/** {@code proximoCursor} é {@code null} na última página. */
public record PaginaHistorico(List<EventoResposta> itens, String proximoCursor) {
}
