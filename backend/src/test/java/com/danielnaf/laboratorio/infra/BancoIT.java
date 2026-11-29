package com.danielnaf.laboratorio.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Migração V1 e Transacao contra PostgreSQL real. Pulado se não houver Docker. */
@Testcontainers(disabledWithoutDocker = true)
class BancoIT {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static HikariDataSource dataSource;
    private static Transacao transacao;

    @BeforeAll
    static void migrar() {
        dataSource = Banco.criarPool(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        Banco.migrar(dataSource);
        transacao = new Transacao(dataSource);
    }

    @AfterAll
    static void fechar() {
        dataSource.close();
    }

    @BeforeEach
    void limpar() throws SQLException {
        executar("TRUNCATE usuario RESTART IDENTITY CASCADE");
    }

    @Test
    void criaAsCincoTabelas() throws SQLException {
        long total = numero("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name IN ('usuario','quadro','coluna','tarefa','evento')""");

        assertThat(total).isEqualTo(5);
    }

    @Test
    void commitPersiste() throws SQLException {
        transacao.executar(c -> atualizar(c, "INSERT INTO usuario (email, senha_hash, nome) VALUES ('a@x.com','h','A')"));

        assertThat(numero("SELECT count(*) FROM usuario")).isEqualTo(1);
    }

    @Test
    void excecaoFazRollback() throws SQLException {
        assertThatThrownBy(() -> transacao.executar(c -> {
            atualizar(c, "INSERT INTO usuario (email, senha_hash, nome) VALUES ('a@x.com','h','A')");
            throw new IllegalStateException("falhou no meio");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(numero("SELECT count(*) FROM usuario")).isZero();
    }

    @Test
    void erroDeSqlViraErroBanco() {
        assertThatThrownBy(() -> transacao.executar(c -> atualizar(c, "INSERT INTO tabela_que_nao_existe VALUES (1)")))
                .isInstanceOf(ErroBanco.class);
    }

    @Test
    void emailUnicoSemDiferenciarMaiusculas() throws SQLException {
        executar("INSERT INTO usuario (email, senha_hash, nome) VALUES ('Ana@X.com','h','A')");

        assertThatThrownBy(() -> executar("INSERT INTO usuario (email, senha_hash, nome) VALUES ('ana@x.com','h','B')"))
                .isInstanceOf(SQLException.class)
                .satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23505"));
    }

    @Test
    void excluirQuadroRemoveTudoEmCascata() throws SQLException {
        criarQuadroComTarefa();

        executar("DELETE FROM quadro WHERE id = 1");

        assertThat(numero("SELECT (SELECT count(*) FROM coluna) + (SELECT count(*) FROM tarefa) + (SELECT count(*) FROM evento)"))
                .isZero();
    }

    @Test
    void naoExcluiColunaComTarefas() throws SQLException {
        criarQuadroComTarefa();

        assertThatThrownBy(() -> executar("DELETE FROM coluna WHERE id = 1"))
                .isInstanceOf(SQLException.class)
                .satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23503"));
    }

    @Test
    void tarefaNaoAceitaColunaDeOutroQuadro() throws SQLException {
        criarQuadroComTarefa();
        executar("INSERT INTO quadro (usuario_id, titulo) VALUES (1, 'Outro')");

        assertThatThrownBy(() -> executar(
                "INSERT INTO tarefa (quadro_id, coluna_id, titulo, posicao) VALUES (2, 1, 'Intrusa', 1000)"))
                .isInstanceOf(SQLException.class)
                .satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23503"));
    }

    @Test
    void excluirTarefaMantemEventoSemReferencia() throws SQLException {
        criarQuadroComTarefa();

        executar("DELETE FROM tarefa WHERE id = 1");

        assertThat(numero("SELECT count(*) FROM evento WHERE tarefa_id IS NULL")).isEqualTo(1);
    }

    @Test
    void tipoDeEventoDesconhecidoERejeitado() throws SQLException {
        criarQuadroComTarefa();

        assertThatThrownBy(() -> executar(
                "INSERT INTO evento (quadro_id, usuario_id, tipo) VALUES (1, 1, 'QUALQUER_COISA')"))
                .isInstanceOf(SQLException.class)
                .satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23514"));
    }

    private static void criarQuadroComTarefa() throws SQLException {
        executar("INSERT INTO usuario (email, senha_hash, nome) VALUES ('a@x.com','h','A')");
        executar("INSERT INTO quadro (usuario_id, titulo) VALUES (1, 'Q')");
        executar("INSERT INTO coluna (quadro_id, nome, posicao) VALUES (1, 'A fazer', 1000)");
        executar("INSERT INTO tarefa (quadro_id, coluna_id, titulo, posicao) VALUES (1, 1, 'T', 1000)");
        executar("""
                INSERT INTO evento (quadro_id, usuario_id, tarefa_id, tipo, dados)
                VALUES (1, 1, 1, 'TAREFA_CRIADA', '{"titulo":"T"}'::jsonb)""");
    }

    private static int atualizar(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            return st.executeUpdate(sql);
        }
    }

    private static void executar(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            atualizar(c, sql);
        }
    }

    private static long numero(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
