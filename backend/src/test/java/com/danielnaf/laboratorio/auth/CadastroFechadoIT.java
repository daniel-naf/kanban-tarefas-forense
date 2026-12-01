package com.danielnaf.laboratorio.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.Aplicacao;
import com.danielnaf.laboratorio.BancoTeste;
import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.http.Servidor;
import com.danielnaf.laboratorio.seguranca.FiltroJwt;
import com.danielnaf.laboratorio.seguranca.JwtService;
import com.danielnaf.laboratorio.seguranca.SenhaService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Com CADASTRO_ABERTO=false: ninguém cria conta nova, mas quem já tem continua entrando. */
class CadastroFechadoIT {

    private static final Json JSON = new Json();
    private static final JwtService JWT = new JwtService("dGVzdGUtdGVzdGUtdGVzdGUtdGVzdGUtdGVzdGUtMzI=", Duration.ofHours(1));
    private static final SenhaService SENHAS = new SenhaService(4);
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static Servidor servidor;

    @BeforeAll
    static void iniciar() {
        servidor = Servidor.iniciar(0, Aplicacao.rotas(BancoTeste.dataSource(), JSON, JWT, SENHAS, false), JSON, null,
                new FiltroJwt(JWT));
    }

    @AfterAll
    static void parar() {
        servidor.close();
    }

    @BeforeEach
    void contaExistente() {
        BancoTeste.limpar();
        BancoTeste.executar("INSERT INTO usuario (email, senha_hash, nome) VALUES ('dono@exemplo.com', '"
                + SENHAS.gerarHash("senha-do-dono") + "', 'Dono')");
    }

    @Test
    void cadastroRecusadoCom403() throws Exception {
        var resp = post("/auth/registro", "{\"email\":\"novo@exemplo.com\",\"nome\":\"Novo\",\"senha\":\"12345678\"}");

        assertThat(resp.statusCode()).isEqualTo(403);
        assertThat(resp.body()).contains("CADASTRO_FECHADO");
    }

    @Test
    void quemJaTemContaContinuaEntrando() throws Exception {
        var resp = post("/auth/login", "{\"email\":\"dono@exemplo.com\",\"senha\":\"senha-do-dono\"}");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.body()).contains("\"token\"");
    }

    private static HttpResponse<String> post(String caminho, String corpo) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create("http://localhost:" + servidor.porta() + "/api" + caminho))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
