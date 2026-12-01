package com.danielnaf.laboratorio;

import com.danielnaf.laboratorio.infra.Banco;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.Assumptions;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * PostgreSQL para os testes de integração, compartilhado por todas as classes {@code *IT}.
 * <ol>
 *   <li>Se {@code TESTE_DB_URL} estiver definida (variável de ambiente ou propriedade), usa esse banco
 *       ({@code TESTE_DB_USUARIO} / {@code TESTE_DB_SENHA}, padrão {@code kanban}). <b>O banco é apagado.</b></li>
 *   <li>Senão, sobe um contêiner com Testcontainers.</li>
 *   <li>Sem Docker, os testes são pulados.</li>
 * </ol>
 */
public final class BancoTeste {

    private static HikariDataSource dataSource;

    private BancoTeste() {
    }

    public static synchronized DataSource dataSource() {
        if (dataSource == null) {
            String url = valor("TESTE_DB_URL", null);
            if (url != null) {
                dataSource = Banco.criarPool(url, valor("TESTE_DB_USUARIO", "kanban"), valor("TESTE_DB_SENHA", "kanban"));
            } else {
                Assumptions.assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                        "Sem Docker e sem TESTE_DB_URL: testes de integração pulados");
                @SuppressWarnings("resource") // encerrado pelo Testcontainers ao fim da JVM
                PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
                postgres.start();
                dataSource = Banco.criarPool(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
            }
            limparEsquema();
            Banco.migrar(dataSource);
        }
        return dataSource;
    }

    /** Apaga todos os dados entre testes, mantendo o esquema. */
    public static void limpar() {
        executar("TRUNCATE usuario RESTART IDENTITY CASCADE");
    }

    public static void executar(String sql) {
        try (Connection c = dataSource().getConnection(); Statement st = c.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(sql, e);
        }
    }

    /** Recria o schema {@code public}, para o Flyway partir do zero também num banco externo reaproveitado. */
    private static void limparEsquema() {
        executar("DROP SCHEMA public CASCADE");
        executar("CREATE SCHEMA public");
    }

    private static String valor(String chave, String padrao) {
        String v = System.getProperty(chave, System.getenv(chave));
        return v == null || v.isBlank() ? padrao : v;
    }
}
