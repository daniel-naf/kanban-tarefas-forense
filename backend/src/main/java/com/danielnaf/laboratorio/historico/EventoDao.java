package com.danielnaf.laboratorio.historico;

import com.danielnaf.laboratorio.infra.Json;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * Grava eventos do histórico. Sempre chamado dentro da transação da escrita que o originou,
 * para que evento e mudança sejam confirmados (ou desfeitos) juntos.
 */
public final class EventoDao {

    private final Json json;

    public EventoDao(Json json) {
        this.json = json;
    }

    /** @param tarefaId {@code null} para eventos de quadro e coluna. */
    public void registrar(Connection c, long quadroId, long usuarioId, Long tarefaId,
                          TipoEvento tipo, Map<String, ?> dados) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO evento (quadro_id, usuario_id, tarefa_id, tipo, dados)
                VALUES (?, ?, ?, ?, ?::jsonb)""")) {
            ps.setLong(1, quadroId);
            ps.setLong(2, usuarioId);
            if (tarefaId == null) {
                ps.setNull(3, Types.BIGINT);
            } else {
                ps.setLong(3, tarefaId);
            }
            ps.setString(4, tipo.name());
            ps.setString(5, json.paraTexto(dados));
            ps.executeUpdate();
        }
    }
}
