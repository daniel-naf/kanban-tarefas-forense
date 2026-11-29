package com.danielnaf.laboratorio;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.Banco;
import com.danielnaf.laboratorio.infra.Config;
import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.infra.http.Servidor;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ponto de entrada: configuração, migrações, pool, rotas e Tomcat. Dependências montadas à mão. */
public final class Aplicacao {

    private static final Logger log = LoggerFactory.getLogger(Aplicacao.class);

    private Aplicacao() {
    }

    public static void main(String[] args) {
        Config config = Config.carregar();
        HikariDataSource dataSource = Banco.criarPool(config);
        Banco.migrar(dataSource);

        Roteador roteador = rotas(new Transacao(dataSource));
        Servidor servidor = Servidor.iniciar(config.porta(), roteador, new Json());

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            dataSource.close();
        }, "desligamento"));

        log.info("API ouvindo em http://localhost:{}/api", servidor.porta());
        servidor.aguardar();
    }

    /** Todas as rotas da API. Cada feature registra as suas aqui conforme for implementada. */
    static Roteador rotas(Transacao transacao) {
        return new Roteador()
                .get("/saude", req -> {
                    boolean ok = transacao.executar(conexao -> conexao.isValid(2));
                    if (!ok) {
                        throw new ApiException(503, "BANCO_INDISPONIVEL", "Serviço indisponível",
                                "O banco de dados não respondeu.");
                    }
                    return Resposta.ok(Map.of("status", "ok"));
                });
    }
}
