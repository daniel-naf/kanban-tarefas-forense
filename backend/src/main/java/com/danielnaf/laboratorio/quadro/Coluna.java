package com.danielnaf.laboratorio.quadro;

/** Coluna lida do banco junto com o quadro a que pertence. */
public record Coluna(long id, long quadroId, String nome) {
}
