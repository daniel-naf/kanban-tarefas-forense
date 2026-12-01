package com.danielnaf.laboratorio.prova;

import com.danielnaf.laboratorio.prova.dto.ProvaResposta;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acesso à tabela {@code prova}. Quem chama cuida da transação. */
public final class ProvaDao {

    private static final String COLUNAS =
            "p.id, p.quadro_id, p.titulo, p.data, p.conteudo, p.nota, p.criado_em, p.atualizado_em";

    /** Provas do quadro, da data mais próxima para a mais distante. */
    public List<ProvaResposta> listarPorQuadro(Connection c, long quadroId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUNAS + " FROM prova p WHERE p.quadro_id = ? ORDER BY p.data, p.id")) {
            ps.setLong(1, quadroId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ProvaResposta> provas = new ArrayList<>();
                while (rs.next()) {
                    provas.add(ler(rs));
                }
                return provas;
            }
        }
    }

    public ProvaResposta inserir(Connection c, long quadroId, String titulo, LocalDate data, String conteudo,
                                 BigDecimal nota) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO prova AS p (quadro_id, titulo, data, conteudo, nota) VALUES (?, ?, ?, ?, ?)"
                        + " RETURNING " + COLUNAS)) {
            ps.setLong(1, quadroId);
            ps.setString(2, titulo);
            ps.setObject(3, data);
            ps.setString(4, conteudo);
            ps.setBigDecimal(5, nota);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    /** Só devolve a prova se o quadro dela for do usuário; trava a linha para a edição que vem em seguida. */
    public Optional<ProvaResposta> buscarDoUsuario(Connection c, long id, long usuarioId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS
                + " FROM prova p JOIN quadro q ON q.id = p.quadro_id WHERE p.id = ? AND q.usuario_id = ?"
                + " FOR UPDATE OF p")) {
            ps.setLong(1, id);
            ps.setLong(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(ler(rs)) : Optional.empty();
            }
        }
    }

    public ProvaResposta editar(Connection c, long id, String titulo, LocalDate data, String conteudo,
                                BigDecimal nota) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE prova p SET titulo = ?, data = ?, conteudo = ?, nota = ?, atualizado_em = now()"
                        + " WHERE p.id = ? RETURNING " + COLUNAS)) {
            ps.setString(1, titulo);
            ps.setObject(2, data);
            ps.setString(3, conteudo);
            ps.setBigDecimal(4, nota);
            ps.setLong(5, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    public void excluir(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM prova WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private static ProvaResposta ler(ResultSet rs) throws SQLException {
        return new ProvaResposta(
                rs.getLong("id"),
                rs.getLong("quadro_id"),
                rs.getString("titulo"),
                rs.getObject("data", LocalDate.class),
                rs.getString("conteudo"),
                rs.getBigDecimal("nota"),
                rs.getObject("criado_em", OffsetDateTime.class).toInstant(),
                rs.getObject("atualizado_em", OffsetDateTime.class).toInstant());
    }
}
