package com.danielnaf.laboratorio.quadro;

import com.danielnaf.laboratorio.quadro.dto.ColunaResumo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acesso à tabela {@code coluna}. */
public final class ColunaDao {

    /** Espaçamento entre posições (ADR 001). */
    public static final int ESPACO = 1000;

    public List<ColunaResumo> listarPorQuadro(Connection c, long quadroId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, nome FROM coluna WHERE quadro_id = ? ORDER BY posicao, id")) {
            ps.setLong(1, quadroId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ColunaResumo> colunas = new ArrayList<>();
                while (rs.next()) {
                    colunas.add(new ColunaResumo(rs.getLong("id"), rs.getString("nome")));
                }
                return colunas;
            }
        }
    }

    /** Insere a coluna depois da última do quadro ({@code maior posição + ESPACO}). */
    public ColunaResumo inserirNoFim(Connection c, long quadroId, String nome) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO coluna (quadro_id, nome, posicao)
                SELECT ?, ?, COALESCE(MAX(posicao), 0) + ? FROM coluna WHERE quadro_id = ?
                RETURNING id, nome""")) {
            ps.setLong(1, quadroId);
            ps.setString(2, nome);
            ps.setInt(3, ESPACO);
            ps.setLong(4, quadroId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ColunaResumo(rs.getLong("id"), rs.getString("nome"));
            }
        }
    }

    /**
     * Busca a coluna somente se o quadro dela pertence ao usuário.
     * @param bloquear {@code true} trava a linha da coluna ({@code FOR UPDATE OF co}).
     */
    public Optional<Coluna> buscarDoUsuario(Connection c, long colunaId, long usuarioId, boolean bloquear)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT co.id, co.quadro_id, co.nome
                FROM coluna co JOIN quadro q ON q.id = co.quadro_id
                WHERE co.id = ? AND q.usuario_id = ?""" + (bloquear ? " FOR UPDATE OF co" : ""))) {
            ps.setLong(1, colunaId);
            ps.setLong(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new Coluna(rs.getLong("id"), rs.getLong("quadro_id"), rs.getString("nome")))
                        : Optional.empty();
            }
        }
    }

    public void renomear(Connection c, long colunaId, String nome) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE coluna SET nome = ? WHERE id = ?")) {
            ps.setString(1, nome);
            ps.setLong(2, colunaId);
            ps.executeUpdate();
        }
    }

    public void excluir(Connection c, long colunaId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM coluna WHERE id = ?")) {
            ps.setLong(1, colunaId);
            ps.executeUpdate();
        }
    }
}
