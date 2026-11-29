package com.danielnaf.laboratorio.tarefa;

import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Acesso à tabela {@code tarefa}. Escritas entram com o módulo de tarefas (semana 2). */
public final class TarefaDao {

    /** Tarefas do quadro ordenadas por posição dentro de cada coluna. */
    public List<TarefaResposta> listarPorQuadro(Connection c, long quadroId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT id, coluna_id, titulo, descricao, versao, criado_em, atualizado_em
                FROM tarefa WHERE quadro_id = ? ORDER BY coluna_id, posicao, id""")) {
            ps.setLong(1, quadroId);
            try (ResultSet rs = ps.executeQuery()) {
                List<TarefaResposta> tarefas = new ArrayList<>();
                while (rs.next()) {
                    tarefas.add(new TarefaResposta(
                            rs.getLong("id"),
                            rs.getLong("coluna_id"),
                            rs.getString("titulo"),
                            rs.getString("descricao"),
                            rs.getInt("versao"),
                            rs.getObject("criado_em", OffsetDateTime.class).toInstant(),
                            rs.getObject("atualizado_em", OffsetDateTime.class).toInstant()));
                }
                return tarefas;
            }
        }
    }

    public long contarPorColuna(Connection c, long colunaId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM tarefa WHERE coluna_id = ?")) {
            ps.setLong(1, colunaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
