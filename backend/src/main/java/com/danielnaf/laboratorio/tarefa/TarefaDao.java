package com.danielnaf.laboratorio.tarefa;

import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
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

/** Acesso à tabela {@code tarefa}. Quem chama é responsável pela transação e pelos bloqueios (ADR 002). */
public final class TarefaDao {

    private static final String COLUNAS = "t.id, t.quadro_id, t.coluna_id, t.titulo, t.descricao, t.prazo, "
            + "t.prioridade, t.posicao, t.versao, t.criado_em, t.atualizado_em";

    /** Tarefas do quadro ordenadas por posição dentro de cada coluna. */
    public List<TarefaResposta> listarPorQuadro(Connection c, long quadroId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUNAS + " FROM tarefa t WHERE t.quadro_id = ? ORDER BY t.coluna_id, t.posicao, t.id")) {
            ps.setLong(1, quadroId);
            try (ResultSet rs = ps.executeQuery()) {
                List<TarefaResposta> tarefas = new ArrayList<>();
                while (rs.next()) {
                    tarefas.add(ler(rs).resposta());
                }
                return tarefas;
            }
        }
    }

    public long contarPorColuna(Connection c, long colunaId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM tarefa WHERE coluna_id = ?")) {
            ps.setLong(1, colunaId);
            return contar(ps);
        }
    }

    /** Insere no fim da coluna ({@code maior posição + ESPACO}). A coluna já deve estar travada. */
    public Tarefa inserirNoFim(Connection c, long quadroId, long colunaId, String titulo, String descricao,
                               LocalDate prazo, Prioridade prioridade) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO tarefa (quadro_id, coluna_id, titulo, descricao, prazo, prioridade, posicao)
                SELECT ?, ?, ?, ?, ?, ?, COALESCE(MAX(posicao), 0) + ? FROM tarefa WHERE coluna_id = ?
                RETURNING id, quadro_id, coluna_id, titulo, descricao, prazo, prioridade, posicao, versao,
                          criado_em, atualizado_em""")) {
            ps.setLong(1, quadroId);
            ps.setLong(2, colunaId);
            ps.setString(3, titulo);
            ps.setString(4, descricao);
            ps.setObject(5, prazo);
            ps.setString(6, prioridade.name());
            ps.setBigDecimal(7, PosicaoService.ESPACO);
            ps.setLong(8, colunaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    /**
     * Busca a tarefa somente se o quadro dela pertence ao usuário.
     * @param bloquear {@code true} trava a linha da tarefa ({@code FOR UPDATE OF t}).
     */
    public Optional<Tarefa> buscarDoUsuario(Connection c, long id, long usuarioId, boolean bloquear)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS
                + " FROM tarefa t JOIN quadro q ON q.id = t.quadro_id WHERE t.id = ? AND q.usuario_id = ?"
                + (bloquear ? " FOR UPDATE OF t" : ""))) {
            ps.setLong(1, id);
            ps.setLong(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(ler(rs)) : Optional.empty();
            }
        }
    }

    /** Busca por id sem checar dono (usado para vizinhos, que são validados contra a coluna destino). */
    public Optional<Tarefa> buscar(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM tarefa t WHERE t.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(ler(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Quantas tarefas da coluna estão estritamente entre {@code depoisDe} e {@code antesDe}
     * ({@code null} = sem limite), ignorando {@code ignorarId}. Zero significa que os vizinhos são adjacentes.
     */
    public long contarEntre(Connection c, long colunaId, long ignorarId, BigDecimal depoisDe, BigDecimal antesDe)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT count(*) FROM tarefa
                WHERE coluna_id = ? AND id <> ?
                  AND (?::numeric IS NULL OR posicao > ?::numeric)
                  AND (?::numeric IS NULL OR posicao < ?::numeric)""")) {
            ps.setLong(1, colunaId);
            ps.setLong(2, ignorarId);
            ps.setBigDecimal(3, depoisDe);
            ps.setBigDecimal(4, depoisDe);
            ps.setBigDecimal(5, antesDe);
            ps.setBigDecimal(6, antesDe);
            return contar(ps);
        }
    }

    /** Ids da coluna na ordem atual, sem {@code ignorarId}. */
    public List<Long> listarIdsDaColuna(Connection c, long colunaId, long ignorarId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM tarefa WHERE coluna_id = ? AND id <> ? ORDER BY posicao, id")) {
            ps.setLong(1, colunaId);
            ps.setLong(2, ignorarId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
                return ids;
            }
        }
    }

    /** Grava novas posições sem alterar versão (reindexação não é mudança feita pelo usuário). */
    public void atualizarPosicoes(Connection c, List<Long> ids, List<BigDecimal> posicoes) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE tarefa SET posicao = ? WHERE id = ?")) {
            for (int i = 0; i < ids.size(); i++) {
                ps.setBigDecimal(1, posicoes.get(i));
                ps.setLong(2, ids.get(i));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public Tarefa mover(Connection c, long id, long colunaId, BigDecimal posicao) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE tarefa SET coluna_id = ?, posicao = ?, versao = versao + 1, atualizado_em = now()
                WHERE id = ?
                RETURNING id, quadro_id, coluna_id, titulo, descricao, prazo, prioridade, posicao, versao,
                          criado_em, atualizado_em""")) {
            ps.setLong(1, colunaId);
            ps.setBigDecimal(2, posicao);
            ps.setLong(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    public Tarefa editar(Connection c, long id, String titulo, String descricao, LocalDate prazo,
                         Prioridade prioridade) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE tarefa SET titulo = ?, descricao = ?, prazo = ?, prioridade = ?,
                                  versao = versao + 1, atualizado_em = now()
                WHERE id = ?
                RETURNING id, quadro_id, coluna_id, titulo, descricao, prazo, prioridade, posicao, versao,
                          criado_em, atualizado_em""")) {
            ps.setString(1, titulo);
            ps.setString(2, descricao);
            ps.setObject(3, prazo);
            ps.setString(4, prioridade.name());
            ps.setLong(5, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return ler(rs);
            }
        }
    }

    public void excluir(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM tarefa WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private static long contar(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static Tarefa ler(ResultSet rs) throws SQLException {
        return new Tarefa(
                rs.getLong("id"),
                rs.getLong("quadro_id"),
                rs.getLong("coluna_id"),
                rs.getString("titulo"),
                rs.getString("descricao"),
                rs.getObject("prazo", LocalDate.class),
                Prioridade.valueOf(rs.getString("prioridade")),
                rs.getBigDecimal("posicao"),
                rs.getInt("versao"),
                rs.getObject("criado_em", OffsetDateTime.class).toInstant(),
                rs.getObject("atualizado_em", OffsetDateTime.class).toInstant());
    }
}
