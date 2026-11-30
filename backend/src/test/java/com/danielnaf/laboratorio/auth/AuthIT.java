package com.danielnaf.laboratorio.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.ApiTeste;
import com.danielnaf.laboratorio.seguranca.JwtService;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Registro, login, /me e o filtro JWT de ponta a ponta. */
class AuthIT extends ApiTeste {

    // ---- registro ----

    @Test
    void registraDevolveTokenQueFunciona() throws Exception {
        var resp = registrar("  Carla@Exemplo.COM ", "Carla", "senha-forte-1");

        assertThat(resp.statusCode()).isEqualTo(201);
        Map<String, Object> sessao = corpo(resp);
        assertThat(sessao).containsEntry("tipo", "Bearer").containsKeys("token", "expiraEm");
        @SuppressWarnings("unchecked")
        Map<String, Object> usuario = (Map<String, Object>) sessao.get("usuario");
        assertThat(usuario).containsEntry("email", "carla@exemplo.com").containsEntry("nome", "Carla")
                .doesNotContainKeys("senha", "senhaHash");

        var eu = enviarComToken((String) sessao.get("token"), "GET", "/usuarios/me", null);
        assertThat(eu.statusCode()).isEqualTo(200);
        assertThat(corpo(eu)).containsEntry("email", "carla@exemplo.com");
    }

    @Test
    void senhaEhGuardadaComoHashBcrypt() throws Exception {
        registrar("carla@exemplo.com", "Carla", "senha-forte-1");

        assertThat(texto("SELECT senha_hash FROM usuario WHERE email = 'carla@exemplo.com'"))
                .startsWith("$2a$").doesNotContain("senha-forte-1");
    }

    @Test
    void emailRepetidoMesmoComOutrasMaiusculasDa409() throws Exception {
        registrar("carla@exemplo.com", "Carla", "senha-forte-1");

        var resp = registrar("CARLA@exemplo.com", "Outra", "outra-senha-2");

        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(corpo(resp)).containsEntry("codigo", "EMAIL_EM_USO");
    }

    @Test
    void registroValidaOsCampos() throws Exception {
        var resp = registrar("sem-arroba", "", "curta");

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(mapas(corpo(resp).get("erros"))).extracting(e -> e.get("campo"))
                .containsExactlyInAnyOrder("email", "nome", "senha");
    }

    @Test
    void senhaAcimaDe72BytesEhRecusada() throws Exception {
        // 40 caracteres acentuados = 80 bytes em UTF-8: o BCrypt ignoraria o que passasse de 72.
        var resp = registrar("carla@exemplo.com", "Carla", "á".repeat(40));

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(resp.body()).contains("\"campo\":\"senha\"");
    }

    // ---- login ----

    @Test
    void loginComCredenciaisCertas() throws Exception {
        registrar("carla@exemplo.com", "Carla", "senha-forte-1");

        var resp = login(" Carla@Exemplo.com", "senha-forte-1");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsKey("token");
    }

    @Test
    void senhaErradaEEmailInexistenteTemAMesmaResposta() throws Exception {
        registrar("carla@exemplo.com", "Carla", "senha-forte-1");

        var senhaErrada = login("carla@exemplo.com", "senha-errada");
        var naoExiste = login("ninguem@exemplo.com", "senha-forte-1");

        assertThat(senhaErrada.statusCode()).isEqualTo(401);
        assertThat(naoExiste.statusCode()).isEqualTo(401);
        assertThat(senhaErrada.body()).isEqualTo(naoExiste.body());
        assertThat(corpo(senhaErrada)).containsEntry("codigo", "CREDENCIAIS_INVALIDAS");
    }

    @Test
    void usuarioSemSenhaValidaNaoConsegueEntrar() throws Exception {
        // Ana e Beto da base de testes têm hash "!" (como o antigo usuário de desenvolvimento).
        assertThat(login("ana@exemplo.com", "!").statusCode()).isEqualTo(401);
    }

    // ---- filtro JWT ----

    @Test
    void rotasProtegidasSemTokenOuComTokenInvalidoDao401() throws Exception {
        String tokenDeOutroSegredo = new JwtService("b3V0cm8tc2VncmVkby1jb20tMzItYnl0ZXMtYWJjZGU=", Duration.ofHours(1))
                .emitir(ANA).valor();
        String tokenExpirado = new JwtService(SEGREDO_TESTE, Duration.ofHours(1),
                Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC)).emitir(ANA).valor();

        for (String token : new String[] {null, "lixo", tokenDeOutroSegredo, tokenExpirado}) {
            for (var resp : List.of(
                    enviarComToken(token, "GET", "/quadros", null),
                    enviarComToken(token, "GET", "/usuarios/me", null))) {
                assertThat(resp.statusCode()).as("token %s", token).isEqualTo(401);
                assertThat(corpo(resp)).containsEntry("codigo", "NAO_AUTENTICADO");
            }
        }
    }

    @Test
    void rotasPublicasFuncionamSemToken() throws Exception {
        assertThat(enviarSemUsuario("GET", "/saude").statusCode()).isEqualTo(200);
        assertThat(registrar("carla@exemplo.com", "Carla", "senha-forte-1").statusCode()).isEqualTo(201);
    }

    @Test
    void headerAuthorizationAceitaBearerEmQualquerCaixa() throws Exception {
        String token = JWT.emitir(ANA).valor();
        var req = java.net.http.HttpRequest.newBuilder(uri("/usuarios/me"))
                .header("Authorization", "bearer " + token).GET().build();

        var resp = java.net.http.HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());

        assertThat(resp.statusCode()).isEqualTo(200);
    }

    @Test
    void tokenDeUsuarioQueNaoExisteMaisDa401NoMe() throws Exception {
        var resp = enviar(999_999, "GET", "/usuarios/me", null);

        assertThat(resp.statusCode()).isEqualTo(401);
    }

    // ---- isolamento com contas reais ----

    @Test
    void doisUsuariosReaisNaoEnxergamOsQuadrosUmDoOutro() throws Exception {
        String carla = (String) corpo(registrar("carla@exemplo.com", "Carla", "senha-forte-1")).get("token");
        String davi = (String) corpo(registrar("davi@exemplo.com", "Davi", "senha-forte-2")).get("token");

        var criado = enviarComToken(carla, "POST", "/quadros", "{\"titulo\":\"Da Carla\"}");
        long quadro = id(corpo(criado));

        assertThat(lista(enviarComToken(davi, "GET", "/quadros", null))).isEmpty();
        assertThat(enviarComToken(davi, "GET", "/quadros/" + quadro, null).statusCode()).isEqualTo(404);
        assertThat(lista(enviarComToken(carla, "GET", "/quadros", null))).extracting(q -> q.get("titulo"))
                .containsExactly("Da Carla");
    }

    // ---- utilitários ----

    private static HttpResponse<String> registrar(String email, String nome, String senha) throws Exception {
        return enviarComToken(null, "POST", "/auth/registro",
                JSON.paraTexto(Map.of("email", email, "nome", nome, "senha", senha)));
    }

    private static HttpResponse<String> login(String email, String senha) throws Exception {
        return enviarComToken(null, "POST", "/auth/login", JSON.paraTexto(Map.of("email", email, "senha", senha)));
    }
}
