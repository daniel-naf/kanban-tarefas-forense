package com.danielnaf.laboratorio.historico;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.ApiTeste;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Leitura do histórico de ponta a ponta: ordem, formato, paginação por cursor, validação e posse. */
class HistoricoIT extends ApiTeste {

    private long quadro;
    private long aFazer;

    @BeforeEach
    void criarQuadro() throws Exception {
        quadro = criarQuadro(ANA, "Laboratório");
        aFazer = idDaColuna(quadro, 0);
    }

    @Test
    void maisRecentesPrimeiroComDadosLegiveis() throws Exception {
        long t = criarTarefa(ANA, quadro, aFazer, "Analisar amostra");
        long emAndamento = idDaColuna(quadro, 1);
        assertThat(enviar(ANA, "POST", "/tarefas/" + t + "/mover",
                "{\"colunaId\":" + emAndamento + ",\"anteriorId\":null,\"proximoId\":null,\"versao\":0}")
                .statusCode()).isEqualTo(200);

        var resp = enviar(ANA, "GET", "/quadros/" + quadro + "/historico", null);

        assertThat(resp.statusCode()).isEqualTo(200);
        Map<String, Object> pagina = corpo(resp);
        assertThat(pagina).containsEntry("proximoCursor", null);
        List<Map<String, Object>> itens = mapas(pagina.get("itens"));
        assertThat(itens).extracting(i -> i.get("tipo"))
                .containsExactly("TAREFA_MOVIDA", "TAREFA_CRIADA", "QUADRO_CRIADO");

        Map<String, Object> movida = itens.get(0);
        assertThat(((Number) movida.get("tarefaId")).longValue()).isEqualTo(t);
        assertThat((String) movida.get("criadoEm")).endsWith("Z");
        assertThat(movida.get("dados")).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> dados = (Map<String, Object>) movida.get("dados");
        assertThat(dados).containsEntry("titulo", "Analisar amostra")
                .containsEntry("deColuna", "A fazer").containsEntry("paraColuna", "Em andamento");

        assertThat(itens.get(2)).containsEntry("tarefaId", null);
    }

    @Test
    void paginaPorCursorSemRepetirNemPular() throws Exception {
        for (int i = 1; i <= 6; i++) {
            criarTarefa(ANA, quadro, aFazer, "T" + i);
        }
        // 7 eventos: QUADRO_CRIADO + 6 TAREFA_CRIADA

        Map<String, Object> p1 = corpo(enviar(ANA, "GET", "/quadros/" + quadro + "/historico?limite=3", null));
        String cursor1 = (String) p1.get("proximoCursor");
        assertThat(cursor1).isNotNull();

        // Um evento novo entre as páginas não pode deslocar a segunda página.
        criarTarefa(ANA, quadro, aFazer, "Nova");

        Map<String, Object> p2 = corpo(enviar(ANA, "GET",
                "/quadros/" + quadro + "/historico?limite=3&cursor=" + cursor1, null));
        String cursor2 = (String) p2.get("proximoCursor");
        Map<String, Object> p3 = corpo(enviar(ANA, "GET",
                "/quadros/" + quadro + "/historico?limite=3&cursor=" + cursor2, null));

        assertThat(p3).containsEntry("proximoCursor", null);
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> p : List.of(p1, p2, p3)) {
            mapas(p.get("itens")).forEach(i -> ids.add(id(i)));
        }
        assertThat(ids).hasSize(7).doesNotHaveDuplicates().isSortedAccordingTo((a, b) -> Long.compare(b, a));
        assertThat(mapas(p3.get("itens"))).last().satisfies(i -> assertThat(i).containsEntry("tipo", "QUADRO_CRIADO"));
    }

    @Test
    void ultimaPaginaExataNaoTemCursor() throws Exception {
        criarTarefa(ANA, quadro, aFazer, "T");

        Map<String, Object> p = corpo(enviar(ANA, "GET", "/quadros/" + quadro + "/historico?limite=2", null));

        assertThat(mapas(p.get("itens"))).hasSize(2);
        assertThat(p).containsEntry("proximoCursor", null);
    }

    @Test
    void tarefaExcluidaFicaNoHistoricoSemId() throws Exception {
        long t = criarTarefa(ANA, quadro, aFazer, "Descartável");
        assertThat(enviar(ANA, "DELETE", "/tarefas/" + t + "?versao=0", null).statusCode()).isEqualTo(204);

        List<Map<String, Object>> itens = mapas(corpo(enviar(ANA, "GET", "/quadros/" + quadro + "/historico", null))
                .get("itens"));

        assertThat(itens).extracting(i -> i.get("tipo")).startsWith("TAREFA_EXCLUIDA", "TAREFA_CRIADA");
        assertThat(itens.subList(0, 2)).allSatisfy(i -> assertThat(i).containsEntry("tarefaId", null));
    }

    @Test
    void limiteECursorInvalidos() throws Exception {
        for (String query : List.of("limite=0", "limite=101", "limite=abc")) {
            var resp = enviar(ANA, "GET", "/quadros/" + quadro + "/historico?" + query, null);
            assertThat(resp.statusCode()).as(query).isEqualTo(400);
            assertThat(mapas(corpo(resp).get("erros"))).singleElement()
                    .satisfies(e -> assertThat(e).containsEntry("campo", "limite"));
        }
        var resp = enviar(ANA, "GET", "/quadros/" + quadro + "/historico?cursor=lixo!", null);
        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(corpo(resp)).containsEntry("codigo", "VALIDACAO");
    }

    @Test
    void quadroDeOutroUsuarioOuInexistenteE404() throws Exception {
        assertThat(enviar(BETO, "GET", "/quadros/" + quadro + "/historico", null).statusCode()).isEqualTo(404);
        assertThat(enviar(ANA, "GET", "/quadros/999999/historico", null).statusCode()).isEqualTo(404);
    }

    @Test
    void semTokenE401() throws Exception {
        assertThat(enviarSemUsuario("GET", "/quadros/" + quadro + "/historico").statusCode()).isEqualTo(401);
    }
}
