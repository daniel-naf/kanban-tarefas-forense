package com.danielnaf.laboratorio.usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Acesso à tabela {@code usuario}. */
public final class UsuarioDao {

    /** E-mail do usuário fixo usado até a autenticação existir. */
    public static final String EMAIL_DEV = "dev@kanban.local";

    /**
     * Cria (se ainda não existir) o usuário de desenvolvimento e devolve o id.
     * O hash {@code !} não corresponde a nenhuma senha BCrypt, então ninguém faz login com ele.
     */
    public long garantirUsuarioDev(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO usuario (email, senha_hash, nome) VALUES (?, '!', 'Desenvolvimento')
                ON CONFLICT ((lower(email))) DO NOTHING""")) {
            ps.setString(1, EMAIL_DEV);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM usuario WHERE lower(email) = lower(?)")) {
            ps.setString(1, EMAIL_DEV);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
