package com.danielnaf.laboratorio.infra.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.danielnaf.laboratorio.infra.Json;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Front servido pelo Tomcat: arquivos, cache, rotas do React, proteção de caminho e cabeçalhos de segurança. */
class FrontendServletTest {

    @TempDir
    static Path pasta;

    private static Servidor servidor;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @BeforeAll
    static void iniciar() throws Exception {
        Files.writeString(pasta.resolve("index.html"), "<!doctype html><title>Kanban</title>");
        Files.writeString(pasta.resolve("favicon.svg"), "<svg/>");
        Files.createDirectories(pasta.resolve("assets"));
        Files.writeString(pasta.resolve("assets/index-abc123.js"), "console.log(1)");
        Files.writeString(pasta.getParent().resolve("segredo-fora.txt"), "não pode sair");
        servidor = Servidor.iniciar(0, new Roteador().get("/saude", req -> Resposta.ok("ok")), new Json(),
                pasta.toString());
    }

    @AfterAll
    static void parar() {
        servidor.close();
    }

    @Test
    void raizEntregaIndexSemCache() throws Exception {
        var resp = get("/");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.body()).contains("<title>Kanban</title>");
        assertThat(resp.headers().firstValue("Content-Type")).hasValueSatisfying(v -> assertThat(v).startsWith("text/html"));
        assertThat(resp.headers().firstValue("Cache-Control")).hasValue(FrontendServlet.SEM_CACHE);
    }

    @Test
    void assetsComHashFicamEmCacheLongo() throws Exception {
        var resp = get("/assets/index-abc123.js");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.body()).isEqualTo("console.log(1)");
        assertThat(resp.headers().firstValue("Content-Type")).hasValueSatisfying(v -> assertThat(v).startsWith("text/javascript"));
        assertThat(resp.headers().firstValue("Cache-Control")).hasValue(FrontendServlet.CACHE_LONGO);
    }

    @Test
    void rotaDoReactDevolveOIndex() throws Exception {
        var resp = get("/quadros/7");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.body()).contains("<title>Kanban</title>");
    }

    @Test
    void arquivoInexistenteComExtensaoE404() throws Exception {
        assertThat(get("/assets/nao-existe.js").statusCode()).isEqualTo(404);
    }

    @Test
    void apiContinuaComOApiServlet() throws Exception {
        assertThat(get("/api/saude").body()).isEqualTo("\"ok\"");
        var resp = get("/api/nada");
        assertThat(resp.statusCode()).isEqualTo(404);
        assertThat(resp.body()).contains("ROTA_INEXISTENTE");
    }

    @Test
    void cabecalhosDeSegurancaEmTudo() throws Exception {
        for (String caminho : new String[] {"/", "/api/saude"}) {
            var resp = get(caminho);
            assertThat(resp.headers().firstValue("Content-Security-Policy")).as(caminho).hasValue(FiltroSeguranca.CSP);
            assertThat(resp.headers().firstValue("X-Content-Type-Options")).as(caminho).hasValue("nosniff");
            assertThat(resp.headers().firstValue("X-Frame-Options")).as(caminho).hasValue("DENY");
            assertThat(resp.headers().firstValue("Strict-Transport-Security")).as(caminho).isEmpty();
        }
    }

    @Test
    void hstsSoQuandoOAcessoFoiHttps() throws Exception {
        var req = HttpRequest.newBuilder(uri("/")).header("X-Forwarded-Proto", "https").build();
        var resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.headers().firstValue("Strict-Transport-Security")).hasValue("max-age=31536000");
    }

    @Test
    void naoSaiDaPastaDoFront() {
        FrontendServlet servlet = new FrontendServlet(pasta);

        assertThat(servlet.resolver("/../segredo-fora.txt")).isNull();
        assertThat(servlet.resolver("/assets/../../segredo-fora.txt")).isNull();
        assertThat(servlet.resolver("/favicon.svg")).isEqualTo(pasta.resolve("favicon.svg").toAbsolutePath().normalize());
    }

    @Test
    void pastaSemIndexNaoSobe() {
        assertThatThrownBy(() -> Servidor.iniciar(0, new Roteador(), new Json(), pasta.resolve("assets").toString()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("index.html");
    }

    private static HttpResponse<String> get(String caminho) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(uri(caminho)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static URI uri(String caminho) {
        return URI.create("http://localhost:" + servidor.porta() + caminho);
    }
}
