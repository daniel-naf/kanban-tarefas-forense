package com.danielnaf.laboratorio.infra;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

/** Criação do pool de conexões e aplicação das migrações Flyway. */
public final class Banco {

    private Banco() {
    }

    public static HikariDataSource criarPool(String url, String usuario, String senha) {
        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("kanban");
        cfg.setJdbcUrl(url);
        cfg.setUsername(usuario);
        cfg.setPassword(senha);
        cfg.setMaximumPoolSize(10);
        // Transações são sempre abertas explicitamente por Transacao.
        cfg.setAutoCommit(true);
        return new HikariDataSource(cfg);
    }

    public static HikariDataSource criarPool(Config config) {
        return criarPool(config.dbUrl(), config.dbUsuario(), config.dbSenha());
    }

    /** Aplica as migrações de {@code classpath:db/migration}. */
    public static void migrar(DataSource dataSource) {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }
}
