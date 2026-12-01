package com.danielnaf.laboratorio.prova;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.ApiTeste;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Provas de ponta a ponta: criar, listar por data, editar (incluindo nota), excluir, validação, posse e histórico. */
class ProvaIT extends ApiTeste {

    private long quadro;

    @BeforeEach
    void criarQuadro() throws Exception {
        quadro = criarQuadro(ANA, "Semestre");
    }

    @Test
    void criaEListaPorData() throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/provas",
                JSON.paraTexto(Map.of("titulo", " Anatomia ", "data", "2027-04-10", "conteudo", "Sistema nervoso")));

        assertThat(resp.statusCode()).isEqualTo(201);
        Map<String, Object> p = corpo(resp);
        assertThat(resp.headers().firstValue("Location")).hasValue("/api/provas/" + id(p));
        assertThat(p).containsEntry("titulo", "Anatomia").containsEntry("data", "2027-04-10")
                .containsEntry("conteudo", "Sistema nervoso").containsEntry("nota", null)
                .containsEntry("quadroId", (int) quadro);

        criar("Fisiologia", "2027-03-02");
        criar("Bioquímica", "2027-05-20");

        List<Map<String, Object>> lista = lista(enviar(ANA, "GET", "/quadros/" + quadro + "/provas", null));
        assertThat(lista).extracting(x -> x.get("titulo")).containsExactly("Fisiologia", "Anatomia", "Bioquímica");
        assertThat(eventos("PROVA_CRIADA")).isEqualTo(3);
    }

    @Test
    void criarValidaCampos() throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/provas",
                JSON.paraTexto(Map.of("titulo", "", "data", "10/04/2027", "nota", 11)));

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(mapas(corpo(resp).get("erros"))).extracting(e -> e.get("campo"))
                .containsExactlyInAnyOrder("titulo", "data", "nota");
        assertThat(numero("SELECT count(*) FROM prova")).isZero();
    }

    @Test
    void lancaEApagaNota() throws Exception {
        long p = criar("Histologia", "2026-11-20");

        var resp = enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": 8.5}");
        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(((Number) corpo(resp).get("nota")).doubleValue()).isEqualTo(8.5);

        // Mesma nota com outra escala (8.50) não é mudança: não gera evento novo.
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": 8.50}").statusCode()).isEqualTo(200);
        assertThat(eventos("PROVA_EDITADA")).isEqualTo(1);
        assertThat(texto("SELECT dados->>'campos' FROM evento WHERE tipo = 'PROVA_EDITADA'")).isEqualTo("[\"nota\"]");

        resp = enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": null}");
        assertThat(corpo(resp)).containsEntry("nota", null);
        assertThat(eventos("PROVA_EDITADA")).isEqualTo(2);
    }

    @Test
    void notaForaDaFaixaOuComMuitasCasas() throws Exception {
        long p = criar("Genética", "2026-11-25");

        for (String nota : List.of("-1", "10.01", "7.555")) {
            var resp = enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": " + nota + "}");
            assertThat(resp.statusCode()).as(nota).isEqualTo(400);
            assertThat(mapas(corpo(resp).get("erros"))).singleElement()
                    .satisfies(e -> assertThat(e).containsEntry("campo", "nota"));
        }
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": \"dez\"}").statusCode()).isEqualTo(400);
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": 10}").statusCode()).isEqualTo(200);
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"nota\": 0}").statusCode()).isEqualTo(200);
    }

    @Test
    void editaTituloDataEConteudoERegistraAnteriores() throws Exception {
        long p = criar("Prova 1", "2027-03-02");

        Map<String, Object> corpo = new HashMap<>();
        corpo.put("titulo", "Prova de Anatomia");
        corpo.put("data", "2027-03-09");
        corpo.put("conteudo", null);
        var resp = enviar(ANA, "PATCH", "/provas/" + p, JSON.paraTexto(corpo));

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("titulo", "Prova de Anatomia").containsEntry("data", "2027-03-09");
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'PROVA_EDITADA'"))
                .contains("\"tituloAnterior\": \"Prova 1\"").contains("\"dataAnterior\": \"2027-03-02\"")
                .doesNotContain("conteudo");
    }

    @Test
    void edicaoVaziaOuComNuloObrigatorioE400() throws Exception {
        long p = criar("Prova", "2027-03-02");

        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{}").statusCode()).isEqualTo(400);
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"data\": null}").statusCode()).isEqualTo(400);
        assertThat(enviar(ANA, "PATCH", "/provas/" + p, "{\"titulo\": \"  \"}").statusCode()).isEqualTo(400);
    }

    @Test
    void excluiEGuardaNoHistorico() throws Exception {
        long p = criar("Descartável", "2027-03-02");

        assertThat(enviar(ANA, "DELETE", "/provas/" + p, null).statusCode()).isEqualTo(204);
        assertThat(numero("SELECT count(*) FROM prova")).isZero();
        assertThat(texto("SELECT dados->>'titulo' FROM evento WHERE tipo = 'PROVA_EXCLUIDA'")).isEqualTo("Descartável");
        assertThat(enviar(ANA, "DELETE", "/provas/" + p, null).statusCode()).isEqualTo(404);
    }

    @Test
    void historicoMostraEventosDeProva() throws Exception {
        criar("Anatomia", "2027-03-02");

        List<Map<String, Object>> itens = mapas(corpo(enviar(ANA, "GET", "/quadros/" + quadro + "/historico", null))
                .get("itens"));

        assertThat(itens.get(0)).containsEntry("tipo", "PROVA_CRIADA").containsEntry("tarefaId", null);
    }

    @Test
    void provaDeOutroUsuarioE404() throws Exception {
        long p = criar("Da Ana", "2027-03-02");

        assertThat(enviar(BETO, "GET", "/quadros/" + quadro + "/provas", null).statusCode()).isEqualTo(404);
        assertThat(enviar(BETO, "POST", "/quadros/" + quadro + "/provas",
                "{\"titulo\":\"x\",\"data\":\"2027-01-01\"}").statusCode()).isEqualTo(404);
        assertThat(enviar(BETO, "PATCH", "/provas/" + p, "{\"titulo\":\"Do Beto\"}").statusCode()).isEqualTo(404);
        assertThat(enviar(BETO, "DELETE", "/provas/" + p, null).statusCode()).isEqualTo(404);
        assertThat(texto("SELECT titulo FROM prova WHERE id = " + p)).isEqualTo("Da Ana");
        assertThat(enviarSemUsuario("GET", "/quadros/" + quadro + "/provas").statusCode()).isEqualTo(401);
    }

    @Test
    void excluirQuadroLevaAsProvas() throws Exception {
        criar("Anatomia", "2027-03-02");

        assertThat(enviar(ANA, "DELETE", "/quadros/" + quadro, null).statusCode()).isEqualTo(204);
        assertThat(numero("SELECT count(*) FROM prova")).isZero();
    }

    private long criar(String titulo, String data) throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/provas",
                JSON.paraTexto(Map.of("titulo", titulo, "data", data)));
        assertThat(resp.statusCode()).isEqualTo(201);
        return id(corpo(resp));
    }
}
