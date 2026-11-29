package com.danielnaf.laboratorio.quadro;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.Aplicacao;
import com.danielnaf.laboratorio.BancoTeste;
import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.http.Requisicao;
import com.danielnaf.laboratorio.infra.http.Servidor;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CRUD de quadros e colunas de ponta a ponta: HTTP → Tomcat → service → PostgreSQL. */
class QuadroIT {

    private static final Json JSON = new Json();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final long ANA = 1;
    private static final long BETO = 2;

    private static DataSource dataSource;
    private static Servidor servidor;

    /** Usuário vem do header {@code X-Usuario}; sem o header, nenhum usuário (→ 401). */
    private static final Filter FILTRO_TESTE = (req, resp, cadeia) -> {
        String id = ((HttpServletRequest) req).getHeader("X-Usuario");
        if (id != null) {
            req.setAttribute(Requisicao.ATRIBUTO_USUARIO, Long.valueOf(id));
        }
        cadeia.doFilter(req, resp);
    };

    @BeforeAll
    static void iniciar() {
        dataSource = BancoTeste.dataSource();
        servidor = Servidor.iniciar(0, Aplicacao.rotas(dataSource, JSON), JSON, FILTRO_TESTE);
    }

    @AfterAll
    static void parar() {
        if (servidor != null) {
            servidor.close();
        }
    }

    @BeforeEach
    void preparar() {
        BancoTeste.limpar();
        BancoTeste.executar("""
                INSERT INTO usuario (email, senha_hash, nome) VALUES
                ('ana@exemplo.com', '!', 'Ana'), ('beto@exemplo.com', '!', 'Beto')""");
    }

    // ---- quadros ----

    @Test
    void criaQuadroComColunasPadrao() throws Exception {
        var resp = enviar(ANA, "POST", "/quadros", "{\"titulo\":\"  Estudos  \"}");

        assertThat(resp.statusCode()).isEqualTo(201);
        Map<String, Object> q = corpo(resp);
        assertThat(resp.headers().firstValue("Location")).hasValue("/api/quadros/" + q.get("id"));
        assertThat(q).containsEntry("titulo", "Estudos").containsKey("criadoEm");
        assertThat(nomesDasColunas(q)).containsExactly("A fazer", "Em andamento", "Concluído");
        assertThat(eventos("QUADRO_CRIADO")).isEqualTo(1);
    }

    @Test
    void tituloInvalidoDevolveErrosDeCampo() throws Exception {
        var vazio = enviar(ANA, "POST", "/quadros", "{\"titulo\":\"   \"}");
        var longo = enviar(ANA, "POST", "/quadros", "{\"titulo\":\"" + "x".repeat(101) + "\"}");
        var ausente = enviar(ANA, "POST", "/quadros", "{}");

        for (var resp : List.of(vazio, longo, ausente)) {
            assertThat(resp.statusCode()).isEqualTo(400);
            assertThat(corpo(resp)).containsEntry("codigo", "VALIDACAO");
            assertThat(resp.body()).contains("\"campo\":\"titulo\"");
        }
        assertThat(numero("SELECT count(*) FROM quadro")).isZero();
    }

    @Test
    void listaSoOsQuadrosDoUsuarioDoMaisNovoParaOMaisAntigo() throws Exception {
        criarQuadro(ANA, "Primeiro");
        criarQuadro(BETO, "Do Beto");
        criarQuadro(ANA, "Segundo");

        var resp = enviar(ANA, "GET", "/quadros", null);

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(lista(resp)).extracting(m -> m.get("titulo")).containsExactly("Segundo", "Primeiro");
    }

    @Test
    void detalheTrazTarefasAgrupadasEOrdenadas() throws Exception {
        long quadro = criarQuadro(ANA, "Q");
        long aFazer = idDaColuna(quadro, 0);
        long emAndamento = idDaColuna(quadro, 1);
        BancoTeste.executar("""
                INSERT INTO tarefa (quadro_id, coluna_id, titulo, posicao) VALUES
                (%1$d, %2$d, 'segunda', 2000), (%1$d, %2$d, 'primeira', 1000), (%1$d, %3$d, 'outra', 1000)"""
                .formatted(quadro, aFazer, emAndamento));

        Map<String, Object> q = corpo(enviar(ANA, "GET", "/quadros/" + quadro, null));

        List<Map<String, Object>> colunas = mapas(q.get("colunas"));
        assertThat(mapas(colunas.get(0).get("tarefas"))).extracting(t -> t.get("titulo"))
                .containsExactly("primeira", "segunda");
        assertThat(mapas(colunas.get(1).get("tarefas"))).extracting(t -> t.get("titulo")).containsExactly("outra");
        assertThat(mapas(colunas.get(2).get("tarefas"))).isEmpty();
        assertThat(mapas(colunas.get(0).get("tarefas")).getFirst())
                .containsKeys("id", "colunaId", "versao", "criadoEm", "atualizadoEm")
                .doesNotContainKey("posicao");
    }

    @Test
    void quadroDeOutroUsuarioOuInexistenteDa404() throws Exception {
        long doBeto = criarQuadro(BETO, "Do Beto");

        for (var resp : List.of(
                enviar(ANA, "GET", "/quadros/" + doBeto, null),
                enviar(ANA, "PUT", "/quadros/" + doBeto, "{\"titulo\":\"Roubado\"}"),
                enviar(ANA, "DELETE", "/quadros/" + doBeto, null),
                enviar(ANA, "POST", "/quadros/" + doBeto + "/colunas", "{\"nome\":\"Intrusa\"}"),
                enviar(ANA, "GET", "/quadros/999999", null),
                enviar(ANA, "GET", "/quadros/abc", null))) {
            assertThat(resp.statusCode()).isEqualTo(404);
            assertThat(corpo(resp)).containsEntry("codigo", "NAO_ENCONTRADO");
        }
        assertThat(corpo(enviar(BETO, "GET", "/quadros/" + doBeto, null))).containsEntry("titulo", "Do Beto");
        assertThat(numero("SELECT count(*) FROM coluna WHERE quadro_id = " + doBeto)).isEqualTo(3);
    }

    @Test
    void renomeiaQuadroERegistraEventoSoQuandoMuda() throws Exception {
        long quadro = criarQuadro(ANA, "Antigo");

        var resp = enviar(ANA, "PUT", "/quadros/" + quadro, "{\"titulo\":\"Novo\"}");
        enviar(ANA, "PUT", "/quadros/" + quadro, "{\"titulo\":\"Novo\"}");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("titulo", "Novo").doesNotContainKey("colunas");
        assertThat(eventos("QUADRO_RENOMEADO")).isEqualTo(1);
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'QUADRO_RENOMEADO'"))
                .contains("\"de\": \"Antigo\"").contains("\"para\": \"Novo\"");
    }

    @Test
    void excluiQuadroComTudoDentro() throws Exception {
        long quadro = criarQuadro(ANA, "Q");
        BancoTeste.executar("INSERT INTO tarefa (quadro_id, coluna_id, titulo, posicao) VALUES (%d, %d, 't', 1000)"
                .formatted(quadro, idDaColuna(quadro, 0)));

        var resp = enviar(ANA, "DELETE", "/quadros/" + quadro, null);

        assertThat(resp.statusCode()).isEqualTo(204);
        assertThat(enviar(ANA, "GET", "/quadros/" + quadro, null).statusCode()).isEqualTo(404);
        assertThat(numero("SELECT (SELECT count(*) FROM coluna) + (SELECT count(*) FROM tarefa) + (SELECT count(*) FROM evento)"))
                .isZero();
    }

    // ---- colunas ----

    @Test
    void criaColunaNoFim() throws Exception {
        long quadro = criarQuadro(ANA, "Q");

        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/colunas", "{\"nome\":\"Revisão\"}");

        assertThat(resp.statusCode()).isEqualTo(201);
        Map<String, Object> coluna = corpo(resp);
        assertThat(coluna).containsEntry("nome", "Revisão").containsEntry("tarefas", List.of());
        assertThat(resp.headers().firstValue("Location")).hasValue("/api/colunas/" + coluna.get("id"));
        assertThat(nomesDasColunas(corpo(enviar(ANA, "GET", "/quadros/" + quadro, null))))
                .containsExactly("A fazer", "Em andamento", "Concluído", "Revisão");
        assertThat(eventos("COLUNA_CRIADA")).isEqualTo(1);
    }

    @Test
    void renomeiaColuna() throws Exception {
        long quadro = criarQuadro(ANA, "Q");
        long coluna = idDaColuna(quadro, 1);

        var resp = enviar(ANA, "PATCH", "/colunas/" + coluna, "{\"nome\":\"Fazendo\"}");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).isEqualTo(Map.of("id", (int) coluna, "nome", "Fazendo"));
        assertThat(eventos("COLUNA_RENOMEADA")).isEqualTo(1);
    }

    @Test
    void nomeDeColunaInvalido() throws Exception {
        long quadro = criarQuadro(ANA, "Q");

        var resp = enviar(ANA, "PATCH", "/colunas/" + idDaColuna(quadro, 0), "{\"nome\":\"" + "x".repeat(51) + "\"}");

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(resp.body()).contains("\"campo\":\"nome\"");
    }

    @Test
    void colunaDeOutroUsuarioDa404() throws Exception {
        long coluna = idDaColuna(criarQuadro(BETO, "Do Beto"), 0);

        assertThat(enviar(ANA, "PATCH", "/colunas/" + coluna, "{\"nome\":\"x\"}").statusCode()).isEqualTo(404);
        assertThat(enviar(ANA, "DELETE", "/colunas/" + coluna, null).statusCode()).isEqualTo(404);
        assertThat(texto("SELECT nome FROM coluna WHERE id = " + coluna)).isEqualTo("A fazer");
    }

    @Test
    void excluiColunaVazia() throws Exception {
        long quadro = criarQuadro(ANA, "Q");
        long coluna = idDaColuna(quadro, 2);

        var resp = enviar(ANA, "DELETE", "/colunas/" + coluna, null);

        assertThat(resp.statusCode()).isEqualTo(204);
        assertThat(nomesDasColunas(corpo(enviar(ANA, "GET", "/quadros/" + quadro, null))))
                .containsExactly("A fazer", "Em andamento");
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'COLUNA_EXCLUIDA'")).contains("Concluído");
    }

    @Test
    void naoExcluiColunaComTarefas() throws Exception {
        long quadro = criarQuadro(ANA, "Q");
        long coluna = idDaColuna(quadro, 0);
        BancoTeste.executar("INSERT INTO tarefa (quadro_id, coluna_id, titulo, posicao) VALUES (%d, %d, 't', 1000)"
                .formatted(quadro, coluna));

        var resp = enviar(ANA, "DELETE", "/colunas/" + coluna, null);

        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(corpo(resp)).containsEntry("codigo", "COLUNA_NAO_VAZIA");
        assertThat(eventos("COLUNA_EXCLUIDA")).isZero();
    }

    // ---- autenticação ----

    @Test
    void semUsuarioDa401() throws Exception {
        var resp = HTTP.send(HttpRequest.newBuilder(uri("/quadros")).GET().build(), HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(401);
        assertThat(corpo(resp)).containsEntry("codigo", "NAO_AUTENTICADO");
    }

    @Test
    void saudeConfereOBanco() throws Exception {
        var resp = enviar(ANA, "GET", "/saude", null);

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("status", "ok");
    }

    // ---- utilitários ----

    private static long criarQuadro(long usuario, String titulo) throws Exception {
        var resp = enviar(usuario, "POST", "/quadros", "{\"titulo\":\"" + titulo + "\"}");
        assertThat(resp.statusCode()).isEqualTo(201);
        return ((Number) corpo(resp).get("id")).longValue();
    }

    private static long idDaColuna(long quadro, int indice) throws SQLException {
        return numero("SELECT id FROM coluna WHERE quadro_id = %d ORDER BY posicao OFFSET %d LIMIT 1"
                .formatted(quadro, indice));
    }

    private static List<String> nomesDasColunas(Map<String, Object> quadro) {
        return mapas(quadro.get("colunas")).stream().map(c -> (String) c.get("nome")).toList();
    }

    private static long eventos(String tipo) throws SQLException {
        return numero("SELECT count(*) FROM evento WHERE tipo = '" + tipo + "'");
    }

    private static URI uri(String caminho) {
        return URI.create("http://localhost:" + servidor.porta() + "/api" + caminho);
    }

    private static HttpResponse<String> enviar(long usuario, String metodo, String caminho, String corpo)
            throws IOException, InterruptedException {
        HttpRequest.Builder req = HttpRequest.newBuilder(uri(caminho)).header("X-Usuario", String.valueOf(usuario));
        if (corpo == null) {
            req.method(metodo, HttpRequest.BodyPublishers.noBody());
        } else {
            req.header("Content-Type", "application/json").method(metodo, HttpRequest.BodyPublishers.ofString(corpo));
        }
        return HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> corpo(HttpResponse<String> resp) throws IOException {
        return JSON.ler(resp.body(), Map.class);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lista(HttpResponse<String> resp) throws IOException {
        return JSON.ler(resp.body(), List.class);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> mapas(Object valor) {
        return (List<Map<String, Object>>) valor;
    }

    private static long numero(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static String texto(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }
}
