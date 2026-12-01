package com.danielnaf.laboratorio;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.http.Servidor;
import com.danielnaf.laboratorio.seguranca.FiltroJwt;
import com.danielnaf.laboratorio.seguranca.JwtService;
import com.danielnaf.laboratorio.seguranca.SenhaService;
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

/**
 * Base dos testes de ponta a ponta: sobe o Tomcat com todas as rotas contra o {@link BancoTeste},
 * cria dois usuários (Ana e Beto) e oferece atalhos para chamar a API e consultar o banco.
 */
public abstract class ApiTeste {

    protected static final Json JSON = new Json();
    protected static final long ANA = 1;
    protected static final long BETO = 2;

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    /** Segredo só de teste (32 bytes em Base64). */
    protected static final String SEGREDO_TESTE = "dGVzdGUtdGVzdGUtdGVzdGUtdGVzdGUtdGVzdGUtMzI=";
    /** Tokens reais, validados pelo mesmo FiltroJwt da aplicação. */
    protected static final JwtService JWT = new JwtService(SEGREDO_TESTE, java.time.Duration.ofHours(1));

    protected static DataSource dataSource;
    protected static Servidor servidor;

    @BeforeAll
    static void iniciarServidor() {
        dataSource = BancoTeste.dataSource();
        // Custo 4 no BCrypt: o mínimo permitido, para os testes não gastarem ~250 ms por hash.
        servidor = Servidor.iniciar(0, Aplicacao.rotas(dataSource, JSON, JWT, new SenhaService(4), true), JSON,
                null, new FiltroJwt(JWT));
    }

    @AfterAll
    static void pararServidor() {
        if (servidor != null) {
            servidor.close();
            servidor = null;
        }
    }

    @BeforeEach
    void prepararUsuarios() {
        BancoTeste.limpar();
        BancoTeste.executar("""
                INSERT INTO usuario (email, senha_hash, nome) VALUES
                ('ana@exemplo.com', '!', 'Ana'), ('beto@exemplo.com', '!', 'Beto')""");
    }

    // ---- HTTP ----

    protected static URI uri(String caminho) {
        return URI.create("http://localhost:" + servidor.porta() + "/api" + caminho);
    }

    /** Chama a API como {@code usuario}, com um token emitido para ele. {@code corpo} nulo = sem corpo. */
    protected static HttpResponse<String> enviar(long usuario, String metodo, String caminho, String corpo)
            throws IOException, InterruptedException {
        return enviarComToken(JWT.emitir(usuario).valor(), metodo, caminho, corpo);
    }

    /** {@code token} nulo = sem header Authorization. */
    protected static HttpResponse<String> enviarComToken(String token, String metodo, String caminho, String corpo)
            throws IOException, InterruptedException {
        HttpRequest.Builder req = HttpRequest.newBuilder(uri(caminho));
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (corpo == null) {
            req.method(metodo, HttpRequest.BodyPublishers.noBody());
        } else {
            req.header("Content-Type", "application/json").method(metodo, HttpRequest.BodyPublishers.ofString(corpo));
        }
        return HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected static HttpResponse<String> enviarSemUsuario(String metodo, String caminho)
            throws IOException, InterruptedException {
        return enviarComToken(null, metodo, caminho, null);
    }

    @SuppressWarnings("unchecked")
    protected static Map<String, Object> corpo(HttpResponse<String> resp) throws IOException {
        return JSON.ler(resp.body(), Map.class);
    }

    @SuppressWarnings("unchecked")
    protected static List<Map<String, Object>> lista(HttpResponse<String> resp) throws IOException {
        return JSON.ler(resp.body(), List.class);
    }

    @SuppressWarnings("unchecked")
    protected static List<Map<String, Object>> mapas(Object valor) {
        return (List<Map<String, Object>>) valor;
    }

    protected static long id(Map<String, Object> objeto) {
        return ((Number) objeto.get("id")).longValue();
    }

    // ---- atalhos de domínio ----

    protected static long criarQuadro(long usuario, String titulo) throws Exception {
        var resp = enviar(usuario, "POST", "/quadros", "{\"titulo\":\"" + titulo + "\"}");
        assertThat(resp.statusCode()).isEqualTo(201);
        return id(corpo(resp));
    }

    /** Cria uma tarefa no fim da coluna, com prazo e prioridade padrão. */
    protected static long criarTarefa(long usuario, long quadro, long coluna, String titulo) throws Exception {
        var resp = enviar(usuario, "POST", "/quadros/" + quadro + "/tarefas", JSON.paraTexto(Map.of(
                "colunaId", coluna, "titulo", titulo, "prazo", "2027-03-15", "prioridade", "MEDIA")));
        assertThat(resp.statusCode()).isEqualTo(201);
        return id(corpo(resp));
    }

    /** Id da coluna na posição {@code indice} (0 = primeira) do quadro. */
    protected static long idDaColuna(long quadro, int indice) throws SQLException {
        return numero("SELECT id FROM coluna WHERE quadro_id = %d ORDER BY posicao OFFSET %d LIMIT 1"
                .formatted(quadro, indice));
    }

    protected static long eventos(String tipo) throws SQLException {
        return numero("SELECT count(*) FROM evento WHERE tipo = '" + tipo + "'");
    }

    // ---- banco ----

    protected static long numero(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    protected static String texto(String sql) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }
}
