package com.danielnaf.laboratorio.quadro;

import com.danielnaf.laboratorio.quadro.dto.QuadroResumo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acesso à tabela {@code quadro}. Toda leitura e escrita filtra pelo dono. */
public final class QuadroDao {

    public List<QuadroResumo> listar(Connection c, long usuarioId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT id, titulo, criado_em FROM quadro
                WHERE usuario_id = ? ORDER BY criado_em DESC, id DESC""")) {
            ps.setLong(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                List<QuadroResumo> quadros = new ArrayList<>();
                while (rs.next()) {
                    quadros.add(ler(rs));
                }
                return quadros;
            }
        }
    }

    public QuadroResumo inserir(Connection c, long usuarioId, String titulo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO quadro (usuario_id, titulo) VALUES (?, ?) RETURNING id, titulo, criado_em")) {
            ps.setLong(1, usuarioId);
            ps.setString(2, titulo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    /** @param bloquear {@code true} para {@code SELECT ... FOR UPDATE} (leitura seguida de escrita). */
    public Optional<QuadroResumo> buscar(Connection c, long id, long usuarioId, boolean bloquear) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, titulo, criado_em FROM quadro WHERE id = ? AND usuario_id = ?"
                        + (bloquear ? " FOR UPDATE" : ""))) {
            ps.setLong(1, id);
            ps.setLong(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(ler(rs)) : Optional.empty();
            }
        }
    }

    public void atualizarTitulo(Connection c, long id, String titulo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE quadro SET titulo = ? WHERE id = ?")) {
            ps.setString(1, titulo);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** Remove o quadro; colunas, tarefas e eventos saem em cascata. */
    public boolean excluir(Connection c, long id, long usuarioId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM quadro WHERE id = ? AND usuario_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, usuarioId);
            return ps.executeUpdate() == 1;
        }
    }

    private static QuadroResumo ler(ResultSet rs) throws SQLException {
        return new QuadroResumo(rs.getLong("id"), rs.getString("titulo"),
                rs.getObject("criado_em", OffsetDateTime.class).toInstant());
    }
}
