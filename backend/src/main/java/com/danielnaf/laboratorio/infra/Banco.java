package com.danielnaf.laboratorio.infra;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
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
        cfg.setMaximumPoolSize(5);
        // Sem uso, o pool fecha as conexões em 1 min e fica vazio. Bancos que "dormem" quando ociosos
        // (o Neon do plano grátis) só conseguem dormir se ninguém mantiver conexão aberta.
        cfg.setMinimumIdle(0);
        cfg.setIdleTimeout(Duration.ofMinutes(1).toMillis());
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
