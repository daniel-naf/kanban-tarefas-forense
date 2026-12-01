package com.danielnaf.laboratorio.usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

/** Acesso à tabela {@code usuario}. O e-mail chega já normalizado (minúsculas, sem espaços). */
public final class UsuarioDao {

    private static final String COLUNAS = "id, email, senha_hash, nome, criado_em";

    /** @throws SQLException com SQLState {@code 23505} se o e-mail já existir (índice único em lower(email)). */
    public Usuario inserir(Connection c, String email, String senhaHash, String nome) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO usuario (email, senha_hash, nome) VALUES (?, ?, ?) RETURNING " + COLUNAS)) {
            ps.setString(1, email);
            ps.setString(2, senhaHash);
            ps.setString(3, nome);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    public Optional<Usuario> buscarPorEmail(Connection c, String email) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUNAS + " FROM usuario WHERE lower(email) = lower(?)")) {
            ps.setString(1, email);
            return primeiro(ps);
        }
    }

    public Optional<Usuario> buscarPorId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM usuario WHERE id = ?")) {
            ps.setLong(1, id);
            return primeiro(ps);
        }
    }

    private static Optional<Usuario> primeiro(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(ler(rs)) : Optional.empty();
        }
    }

    private static Usuario ler(ResultSet rs) throws SQLException {
        return new Usuario(rs.getLong("id"), rs.getString("email"), rs.getString("senha_hash"), rs.getString("nome"),
                rs.getObject("criado_em", OffsetDateTime.class).toInstant());
    }
}
