package com.danielnaf.laboratorio.historico;

import com.danielnaf.laboratorio.historico.dto.EventoResposta;
import com.danielnaf.laboratorio.infra.Json;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Grava e lê eventos do histórico. A gravação é sempre chamada dentro da transação da escrita
 * que a originou, para que evento e mudança sejam confirmados (ou desfeitos) juntos.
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

    /**
     * Eventos do quadro com id menor que {@code antesDe}, do mais recente para o mais antigo.
     * Paginação por chave (keyset): usa o índice {@code (quadro_id, id DESC)} e não pula nem repete
     * itens quando eventos novos chegam entre uma página e outra, ao contrário de {@code OFFSET}.
     */
    public List<EventoResposta> listar(Connection c, long quadroId, long antesDe, int limite) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT id, tipo, tarefa_id, criado_em, dados::text AS dados FROM evento
                WHERE quadro_id = ? AND id < ? ORDER BY id DESC LIMIT ?""")) {
            ps.setLong(1, quadroId);
            ps.setLong(2, antesDe);
            ps.setInt(3, limite);
            try (ResultSet rs = ps.executeQuery()) {
                List<EventoResposta> itens = new ArrayList<>();
                while (rs.next()) {
                    Long tarefaId = rs.getObject("tarefa_id", Long.class);
                    itens.add(new EventoResposta(
                            rs.getLong("id"),
                            rs.getString("tipo"),
                            tarefaId,
                            rs.getObject("criado_em", OffsetDateTime.class).toInstant(),
                            json.arvore(rs.getString("dados"))));
                }
                return itens;
            }
        }
    }
}
