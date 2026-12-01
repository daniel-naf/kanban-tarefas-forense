package com.danielnaf.laboratorio.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.ApiTeste;
import com.danielnaf.laboratorio.BancoTeste;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Exportação CSV de ponta a ponta: headers, ordem, formatação, escape, parâmetros e posse. */
class ExportacaoIT extends ApiTeste {

    private static final String CABECALHO = "id;titulo;descricao;coluna;ordem;prazo;prioridade;criado_em;atualizado_em";

    private long quadro;
    private long aFazer;
    private long emAndamento;

    @BeforeEach
    void criarQuadro() throws Exception {
        quadro = criarQuadro(ANA, "Laboratório");
        aFazer = idDaColuna(quadro, 0);
        emAndamento = idDaColuna(quadro, 1);
    }

    @Test
    void headersDeDownload() throws Exception {
        var resp = enviar(ANA, "GET", "/quadros/" + quadro + "/exportar.csv", null);

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(resp.headers().firstValue("Content-Type")).hasValueSatisfying(v ->
                assertThat(v.toLowerCase().replace(" ", "")).isEqualTo("text/csv;charset=utf-8"));
        assertThat(resp.headers().firstValue("Content-Disposition")).hasValueSatisfying(v ->
                assertThat(v).matches("attachment; filename=\"quadro-" + quadro + "-\\d{8}\\.csv\""));
    }

    @Test
    void quadroVazioTemSoBomECabecalho() throws Exception {
        var resp = enviar(ANA, "GET", "/quadros/" + quadro + "/exportar.csv", null);

        assertThat(resp.body()).isEqualTo("﻿" + CABECALHO + "\r\n");
    }

    @Test
    void tarefasNaOrdemDoQuadroComValoresFormatados() throws Exception {
        long b = criarTarefa(ANA, quadro, emAndamento, "B");
        long a1 = criarTarefa(ANA, quadro, aFazer, "A1");
        long a2 = criarTarefa(ANA, quadro, aFazer, "A2");
        BancoTeste.executar("""
                UPDATE tarefa SET prazo = '2027-03-05', prioridade = 'URGENTE',
                    criado_em = '2026-12-01 02:30:00+00', atualizado_em = '2026-12-01 13:45:00+00'
                WHERE id = %d""".formatted(a1));

        List<String> linhas = linhas(enviar(ANA, "GET", "/quadros/" + quadro + "/exportar.csv", null).body());

        assertThat(linhas).hasSize(4);
        assertThat(linhas.get(0)).isEqualTo("﻿" + CABECALHO);
        // Coluna "A fazer" antes de "Em andamento"; dentro da coluna, pela posição.
        assertThat(linhas.subList(1, 4)).extracting(l -> l.split(";")[0])
                .containsExactly(Long.toString(a1), Long.toString(a2), Long.toString(b));
        // 02:30 UTC = 23:30 do dia anterior em São Paulo (UTC-3).
        assertThat(linhas.get(1)).isEqualTo(
                a1 + ";A1;;A fazer;1;05/03/2027;Urgente;30/11/2026 23:30;01/12/2026 10:45");
        assertThat(linhas.get(2)).startsWith(a2 + ";A2;;A fazer;2;");
        assertThat(linhas.get(3)).startsWith(b + ";B;;Em andamento;1;").contains(";Média;");
    }

    @Test
    void escapaTextoEProtegeContraFormula() throws Exception {
        long t = criarTarefa(ANA, quadro, aFazer, "=HYPERLINK(\"x\")");
        assertThat(enviar(ANA, "PATCH", "/tarefas/" + t,
                JSON.paraTexto(Map.of("versao", 0, "descricao", "linha 1; ainda\nlinha 2")))
                .statusCode()).isEqualTo(200);

        String corpo = enviar(ANA, "GET", "/quadros/" + quadro + "/exportar.csv", null).body();

        assertThat(corpo).contains(t + ";\"'=HYPERLINK(\"\"x\"\")\";\"linha 1; ainda\nlinha 2\";A fazer;1;");
    }

    @Test
    void separadorVirgulaEFuso() throws Exception {
        long t = criarTarefa(ANA, quadro, aFazer, "Com, vírgula");
        BancoTeste.executar("UPDATE tarefa SET criado_em = '2026-12-01 02:30:00+00' WHERE id = " + t);

        String corpo = enviar(ANA, "GET",
                "/quadros/" + quadro + "/exportar.csv?separador=virgula&fuso=UTC", null).body();

        assertThat(linhas(corpo).get(0)).isEqualTo("﻿" + CABECALHO.replace(';', ','));
        assertThat(linhas(corpo).get(1)).startsWith(t + ",\"Com, vírgula\",,A fazer,1,")
                .contains(",01/12/2026 02:30,");
    }

    @Test
    void parametrosInvalidosSao400ComTodosOsCampos() throws Exception {
        var resp = enviar(ANA, "GET",
                "/quadros/" + quadro + "/exportar.csv?separador=tab&fuso=Marte/Olympus", null);

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(resp.headers().firstValue("Content-Disposition")).isEmpty();
        assertThat(mapas(corpo(resp).get("erros"))).extracting(e -> e.get("campo"))
                .containsExactlyInAnyOrder("separador", "fuso");
    }

    @Test
    void quadroDeOutroUsuarioE404ESemTokenE401() throws Exception {
        var resp = enviar(BETO, "GET", "/quadros/" + quadro + "/exportar.csv", null);
        assertThat(resp.statusCode()).isEqualTo(404);
        assertThat(resp.headers().firstValue("Content-Disposition")).isEmpty();
        assertThat(enviarSemUsuario("GET", "/quadros/" + quadro + "/exportar.csv").statusCode()).isEqualTo(401);
    }

    /** Divide em linhas pelo terminador CRLF; quebras {@code \n} dentro de aspas não contam. */
    private static List<String> linhas(String csv) {
        return List.of(csv.split("\r\n"));
    }
}
