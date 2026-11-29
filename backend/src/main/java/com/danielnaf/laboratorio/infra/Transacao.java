package com.danielnaf.laboratorio.infra;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * Executa um trabalho numa transação: commit no sucesso, rollback em qualquer exceção.
 * DAOs recebem a {@link Connection} e nunca abrem nem fecham transação (ver ADR 005).
 */
public final class Transacao {

    @FunctionalInterface
    public interface Trabalho<T> {
        T executar(Connection conexao) throws SQLException;
    }

    private final DataSource dataSource;

    public Transacao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Exceções de negócio ({@code RuntimeException}) são relançadas como estão;
     * {@link SQLException} vira {@link ErroBanco}.
     */
    public <T> T executar(Trabalho<T> trabalho) {
        try (Connection conexao = dataSource.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                T resultado = trabalho.executar(conexao);
                conexao.commit();
                return resultado;
            } catch (RuntimeException | Error | SQLException e) {
                desfazer(conexao, e);
                throw e;
            } finally {
                conexao.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ErroBanco(e);
        }
    }

    private static void desfazer(Connection conexao, Throwable causa) {
        try {
            conexao.rollback();
        } catch (SQLException e) {
            causa.addSuppressed(e);
        }
    }
}
