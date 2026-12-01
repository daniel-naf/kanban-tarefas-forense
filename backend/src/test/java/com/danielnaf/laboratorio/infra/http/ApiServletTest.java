package com.danielnaf.laboratorio.infra.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.Json;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Sobe o Tomcat embutido de verdade, em porta aleatória, com rotas de teste (sem banco). */
class ApiServletTest {

    record Pessoa(String nome, int idade) {
    }

    private static final Json JSON = new Json();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static Servidor servidor;

    @BeforeAll
    static void iniciar() {
        Roteador rotas = new Roteador()
                .get("/eco/{id}", req -> Resposta.ok(Map.of("id", req.id("id"), "q", req.query("q").orElse(""))))
                .post("/pessoas", req -> {
                    Pessoa p = req.corpo(Pessoa.class);
                    return Resposta.criado("/api/pessoas/1", p);
                })
                .delete("/eco/{id}", req -> Resposta.semConteudo())
                .get("/conflito", req -> {
                    throw ApiException.conflito("CONFLITO_VERSAO", "A tarefa mudou.");
                })
                .get("/falha", req -> {
                    throw new IllegalStateException("segredo interno");
                });
        servidor = Servidor.iniciar(0, rotas, JSON, null);
    }

    @AfterAll
    static void parar() {
        servidor.close();
    }

    @Test
    void respondeJsonComParametrosDeCaminhoEQuery() throws Exception {
        var resp = enviar(get("/eco/42?q=%20oi%20"));

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.headers().firstValue("Content-Type")).hasValueSatisfying(
                v -> assertThat(v).startsWith("application/json"));
        assertThat(corpo(resp)).containsEntry("id", 42).containsEntry("q", "oi");
    }

    @Test
    void idInvalidoViraNaoEncontrado() throws Exception {
        var resp = enviar(get("/eco/abc"));

        assertThat(resp.statusCode()).isEqualTo(404);
        assertThat(corpo(resp)).containsEntry("codigo", "NAO_ENCONTRADO");
    }

    @Test
    void criaComCorpoJsonELocation() throws Exception {
        var resp = enviar(post("/pessoas", "application/json", "{\"nome\":\"Ana\",\"idade\":30,\"extra\":1}"));

        assertThat(resp.statusCode()).isEqualTo(201);
        assertThat(resp.headers().firstValue("Location")).hasValue("/api/pessoas/1");
        assertThat(corpo(resp)).containsEntry("nome", "Ana").containsEntry("idade", 30);
    }

    @Test
    void jsonMalformadoVira400() throws Exception {
        var resp = enviar(post("/pessoas", "application/json", "{\"nome\":"));

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(corpo(resp)).containsEntry("codigo", "JSON_INVALIDO");
    }

    @Test
    void corpoVazioVira400() throws Exception {
        var resp = enviar(post("/pessoas", "application/json", ""));

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(corpo(resp)).containsEntry("codigo", "JSON_INVALIDO");
    }

    @Test
    void semContentTypeJsonVira415() throws Exception {
        var resp = enviar(post("/pessoas", "text/plain", "{\"nome\":\"Ana\",\"idade\":1}"));

        assertThat(resp.statusCode()).isEqualTo(415);
        assertThat(corpo(resp)).containsEntry("codigo", "TIPO_NAO_SUPORTADO");
    }

    @Test
    void semConteudoNaoTemCorpo() throws Exception {
        var resp = enviar(HttpRequest.newBuilder(uri("/eco/1")).DELETE().build());

        assertThat(resp.statusCode()).isEqualTo(204);
        assertThat(resp.body()).isEmpty();
    }

    @Test
    void rotaInexistenteViraProblemJson() throws Exception {
        var resp = enviar(get("/nada"));

        assertThat(resp.statusCode()).isEqualTo(404);
        assertThat(resp.headers().firstValue("Content-Type")).hasValueSatisfying(
                v -> assertThat(v).startsWith("application/problem+json"));
        assertThat(corpo(resp))
                .containsEntry("codigo", "ROTA_INEXISTENTE")
                .containsEntry("status", 404)
                .containsEntry("type", "about:blank")
                .doesNotContainKey("erros");
    }

    @Test
    void metodoNaoPermitidoInformaAllow() throws Exception {
        var resp = enviar(post("/eco/1", "application/json", "{}"));

        assertThat(resp.statusCode()).isEqualTo(405);
        assertThat(resp.headers().firstValue("Allow")).hasValue("DELETE, GET");
        assertThat(corpo(resp)).containsEntry("codigo", "METODO_NAO_PERMITIDO");
    }

    @Test
    void apiExceptionUsaStatusECodigoDela() throws Exception {
        var resp = enviar(get("/conflito"));

        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(corpo(resp)).containsEntry("codigo", "CONFLITO_VERSAO").containsEntry("detail", "A tarefa mudou.");
    }

    @Test
    void erroInesperadoVira500SemVazarDetalhes() throws Exception {
        var resp = enviar(get("/falha"));

        assertThat(resp.statusCode()).isEqualTo(500);
        assertThat(corpo(resp)).containsEntry("codigo", "ERRO_INTERNO");
        assertThat(resp.body()).doesNotContain("segredo interno");
    }

    @Test
    void foraDeApiNaoEhAtendido() throws Exception {
        var resp = HTTP.send(HttpRequest.newBuilder(URI.create("http://localhost:" + servidor.porta() + "/eco/1")).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(404);
    }

    private static URI uri(String caminho) {
        return URI.create("http://localhost:" + servidor.porta() + "/api" + caminho);
    }

    private static HttpRequest get(String caminho) {
        return HttpRequest.newBuilder(uri(caminho)).GET().build();
    }

    private static HttpRequest post(String caminho, String contentType, String corpo) {
        return HttpRequest.newBuilder(uri(caminho))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();
    }

    private static HttpResponse<String> enviar(HttpRequest req) throws IOException, InterruptedException {
        return HTTP.send(req, HttpResponse.BodyHandlers.ofString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> corpo(HttpResponse<String> resp) throws IOException {
        return JSON.ler(resp.body(), Map.class);
    }
}
