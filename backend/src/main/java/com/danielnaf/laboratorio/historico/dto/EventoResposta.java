package com.danielnaf.laboratorio.historico.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/** Um item do histórico. {@code dados} varia por tipo (ver docs/api.md, "Tipos de evento"). */
public record EventoResposta(long id, String tipo, Long tarefaId, Instant criadoEm, JsonNode dados) {
}
