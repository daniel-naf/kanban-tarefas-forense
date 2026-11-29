package com.danielnaf.laboratorio.quadro.dto;

import java.time.Instant;
import java.util.List;

/** Quadro com colunas e tarefas, já ordenadas por posição. */
public record QuadroDetalhe(long id, String titulo, Instant criadoEm, List<ColunaDetalhe> colunas) {
}
