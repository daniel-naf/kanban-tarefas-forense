package com.danielnaf.laboratorio.tarefa;

import static org.assertj.core.api.Assertions.assertThat;

import com.danielnaf.laboratorio.ApiTeste;
import com.danielnaf.laboratorio.BancoTeste;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tarefas de ponta a ponta: criar, editar, mover (posição e concorrência) e excluir. */
class TarefaIT extends ApiTeste {

    private static final String PRAZO_E_PRIORIDADE = ",\"prazo\":\"2027-03-15\",\"prioridade\":\"MEDIA\"";

    private long quadro;
    private long aFazer;
    private long emAndamento;
    private long concluido;

    @BeforeEach
    void criarQuadro() throws Exception {
        quadro = criarQuadro(ANA, "Q");
        aFazer = idDaColuna(quadro, 0);
        emAndamento = idDaColuna(quadro, 1);
        concluido = idDaColuna(quadro, 2);
    }

    // ---- criar ----

    @Test
    void criaNoFimDaColuna() throws Exception {
        long a = criar(aFazer, "A");
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + aFazer + ",\"titulo\":\" B \",\"descricao\":\"  \"" + PRAZO_E_PRIORIDADE + "}");

        assertThat(resp.statusCode()).isEqualTo(201);
        Map<String, Object> b = corpo(resp);
        assertThat(resp.headers().firstValue("Location")).hasValue("/api/tarefas/" + id(b));
        assertThat(b).containsEntry("titulo", "B").containsEntry("descricao", null)
                .containsEntry("versao", 0).containsEntry("colunaId", (int) aFazer)
                .containsEntry("prazo", "2027-03-15").containsEntry("prioridade", "MEDIA");
        assertThat(titulos(aFazer)).containsExactly("A", "B");
        assertThat(a).isLessThan(id(b));
        assertThat(eventos("TAREFA_CRIADA")).isEqualTo(2);
    }

    @Test
    void criarValidaTodosOsCampos() throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"titulo\":\"\",\"descricao\":\"" + "x".repeat(5001) + "\"}");

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(mapas(corpo(resp).get("erros"))).extracting(e -> e.get("campo"))
                .containsExactlyInAnyOrder("colunaId", "titulo", "descricao", "prazo", "prioridade");
    }

    @Test
    void prazoEPrioridadeInvalidos() throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + aFazer + ",\"titulo\":\"T\",\"prazo\":\"15/03/2027\",\"prioridade\":\"altissima\"}");

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(mapas(corpo(resp).get("erros")))
                .anySatisfy(e -> assertThat(e).containsEntry("campo", "prazo")
                        .containsEntry("mensagem", "deve ser uma data no formato AAAA-MM-DD"))
                .anySatisfy(e -> assertThat(e).containsEntry("campo", "prioridade")
                        .containsEntry("mensagem", "deve ser um destes: BAIXA, MEDIA, ALTA, URGENTE"));
        assertThat(numero("SELECT count(*) FROM tarefa")).isZero();
    }

    @Test
    void editaPrazoEPrioridadeERegistraValoresAnteriores() throws Exception {
        long t = criar(aFazer, "Prova de anatomia");

        var resp = enviar(ANA, "PATCH", "/tarefas/" + t,
                "{\"prazo\":\"2027-04-02\",\"prioridade\":\"URGENTE\",\"versao\":0}");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("prazo", "2027-04-02").containsEntry("prioridade", "URGENTE")
                .containsEntry("versao", 1).containsEntry("titulo", "Prova de anatomia");
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'TAREFA_EDITADA'"))
                .contains("\"campos\": [\"prazo\", \"prioridade\"]")
                .contains("\"prazoAnterior\": \"2027-03-15\"")
                .contains("\"prioridadeAnterior\": \"MEDIA\"");
    }

    @Test
    void prazoEPrioridadeNaoPodemSerApagados() throws Exception {
        long t = criar(aFazer, "T");

        var resp = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"prazo\":null,\"prioridade\":null,\"versao\":0}");

        assertThat(resp.statusCode()).isEqualTo(400);
        assertThat(mapas(corpo(resp).get("erros"))).extracting(e -> e.get("campo"))
                .containsExactlyInAnyOrder("prazo", "prioridade");
    }

    @Test
    void criarEmColunaDeOutroQuadroOuDeOutroUsuarioDa404() throws Exception {
        long outroQuadroDaAna = criarQuadro(ANA, "Outro");
        long colunaDoBeto = idDaColuna(criarQuadro(BETO, "Do Beto"), 0);

        var outroQuadro = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + idDaColuna(outroQuadroDaAna, 0) + ",\"titulo\":\"x\"" + PRAZO_E_PRIORIDADE + "}");
        var doBeto = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + colunaDoBeto + ",\"titulo\":\"x\"" + PRAZO_E_PRIORIDADE + "}");

        assertThat(outroQuadro.statusCode()).isEqualTo(404);
        assertThat(doBeto.statusCode()).isEqualTo(404);
        assertThat(numero("SELECT count(*) FROM tarefa")).isZero();
    }

    @Test
    void criacoesSimultaneasNaMesmaColunaNaoRepetemPosicao() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<HttpResponse<String>>> respostas = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                String titulo = "T" + i;
                Callable<HttpResponse<String>> chamada = () -> enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                        "{\"colunaId\":" + aFazer + ",\"titulo\":\"" + titulo + "\"" + PRAZO_E_PRIORIDADE + "}");
                respostas.add(pool.submit(chamada));
            }
            for (var r : respostas) {
                assertThat(r.get().statusCode()).isEqualTo(201);
            }
        } finally {
            pool.shutdown();
        }

        assertThat(numero("SELECT count(DISTINCT posicao) FROM tarefa WHERE coluna_id = " + aFazer)).isEqualTo(16);
    }

    // ---- editar ----

    @Test
    void editaTituloERegistraTituloAnterior() throws Exception {
        long t = criar(aFazer, "Antes");

        var resp = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\"Depois\",\"versao\":0}");

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("titulo", "Depois").containsEntry("versao", 1);
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'TAREFA_EDITADA'"))
                .contains("\"tituloAnterior\": \"Antes\"").contains("\"campos\": [\"titulo\"]");
    }

    @Test
    void descricaoAusenteMantemENulaLimpa() throws Exception {
        long t = id(corpo(enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + aFazer + ",\"titulo\":\"T\",\"descricao\":\"detalhes\"" + PRAZO_E_PRIORIDADE + "}")));

        var soTitulo = corpo(enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\"T2\",\"versao\":0}"));
        var limpa = corpo(enviar(ANA, "PATCH", "/tarefas/" + t, "{\"descricao\":null,\"versao\":1}"));

        assertThat(soTitulo).containsEntry("descricao", "detalhes");
        assertThat(limpa).containsEntry("descricao", null).containsEntry("titulo", "T2").containsEntry("versao", 2);
    }

    @Test
    void edicaoSemMudancaNaoIncrementaVersao() throws Exception {
        long t = criar(aFazer, "Igual");

        var resp = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\" Igual \",\"versao\":0}");

        assertThat(corpo(resp)).containsEntry("versao", 0);
        assertThat(eventos("TAREFA_EDITADA")).isZero();
    }

    @Test
    void edicaoInvalida() throws Exception {
        long t = criar(aFazer, "T");

        var vazia = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"versao\":0}");
        var semVersao = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\"x\"}");
        var tipoErrado = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":42,\"versao\":0}");
        var naoObjeto = enviar(ANA, "PATCH", "/tarefas/" + t, "[]");

        assertThat(vazia.statusCode()).isEqualTo(400);
        assertThat(semVersao.statusCode()).isEqualTo(400);
        assertThat(semVersao.body()).contains("\"campo\":\"versao\"");
        assertThat(corpo(tipoErrado)).containsEntry("codigo", "JSON_INVALIDO");
        assertThat(corpo(naoObjeto)).containsEntry("codigo", "JSON_INVALIDO");
    }

    @Test
    void edicaoComVersaoAntigaDa409ENaoAltera() throws Exception {
        long t = criar(aFazer, "Original");
        enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\"Outra aba\",\"versao\":0}");

        var resp = enviar(ANA, "PATCH", "/tarefas/" + t, "{\"titulo\":\"Esta aba\",\"versao\":0}");

        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(corpo(resp)).containsEntry("codigo", "CONFLITO_VERSAO");
        assertThat(texto("SELECT titulo FROM tarefa WHERE id = " + t)).isEqualTo("Outra aba");
    }

    // ---- mover ----

    @Test
    void moveParaOFimDeOutraColuna() throws Exception {
        long a = criar(aFazer, "A");
        long x = criar(emAndamento, "X");

        var resp = mover(a, emAndamento, x, null, 0);

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(corpo(resp)).containsEntry("colunaId", (int) emAndamento).containsEntry("versao", 1);
        assertThat(titulos(aFazer)).isEmpty();
        assertThat(titulos(emAndamento)).containsExactly("X", "A");
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'TAREFA_MOVIDA'"))
                .contains("\"deColuna\": \"A fazer\"").contains("\"paraColuna\": \"Em andamento\"");
    }

    @Test
    void reordenaDentroDaMesmaColuna() throws Exception {
        long a = criar(aFazer, "A");
        long b = criar(aFazer, "B");
        long c = criar(aFazer, "C");

        assertThat(mover(c, aFazer, a, b, 0).statusCode()).isEqualTo(200);
        assertThat(titulos(aFazer)).containsExactly("A", "C", "B");

        assertThat(mover(b, aFazer, null, a, 0).statusCode()).isEqualTo(200);
        assertThat(titulos(aFazer)).containsExactly("B", "A", "C");
    }

    @Test
    void moveParaColunaVaziaSemVizinhos() throws Exception {
        long a = criar(aFazer, "A");

        assertThat(mover(a, concluido, null, null, 0).statusCode()).isEqualTo(200);
        assertThat(titulos(concluido)).containsExactly("A");
    }

    @Test
    void vizinhosDesatualizadosDao409() throws Exception {
        long a = criar(aFazer, "A");
        long b = criar(aFazer, "B");
        long c = criar(aFazer, "C");
        long x = criar(emAndamento, "X");
        long y = criar(concluido, "Y");

        for (var resp : List.of(
                mover(y, aFazer, a, c, 0),        // B está entre A e C
                mover(y, aFazer, a, null, 0),     // A não é a última
                mover(y, aFazer, null, b, 0),     // B não é a primeira
                mover(y, aFazer, null, null, 0),  // coluna não está vazia
                mover(y, aFazer, c, a, 0),        // fora de ordem
                mover(y, aFazer, x, null, 0),     // X é de outra coluna
                mover(y, aFazer, 999999L, null, 0))) {
            assertThat(resp.statusCode()).isEqualTo(409);
            assertThat(corpo(resp)).containsEntry("codigo", "VIZINHOS_INVALIDOS");
        }
        assertThat(texto("SELECT versao::text FROM tarefa WHERE id = " + y)).isEqualTo("0");
    }

    @Test
    void moverComVersaoAntigaDa409() throws Exception {
        long a = criar(aFazer, "A");
        mover(a, emAndamento, null, null, 0);

        var resp = mover(a, concluido, null, null, 0);

        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(corpo(resp)).containsEntry("codigo", "CONFLITO_VERSAO");
        assertThat(titulos(emAndamento)).containsExactly("A");
    }

    @Test
    void moverParaColunaDeOutroQuadroDa404() throws Exception {
        long a = criar(aFazer, "A");
        long outra = idDaColuna(criarQuadro(ANA, "Outro"), 0);

        assertThat(mover(a, outra, null, null, 0).statusCode()).isEqualTo(404);
    }

    @Test
    void reindexaQuandoNaoHaEspacoEntreOsVizinhos() throws Exception {
        long a = criar(aFazer, "A");
        long b = criar(aFazer, "B");
        long y = criar(concluido, "Y");
        BancoTeste.executar("UPDATE tarefa SET posicao = 1000.0000005 WHERE id = " + b);

        var resp = mover(y, aFazer, a, b, 0);

        assertThat(resp.statusCode()).isEqualTo(200);
        assertThat(titulos(aFazer)).containsExactly("A", "Y", "B");
        assertThat(texto("SELECT string_agg(posicao::text, ',' ORDER BY posicao) FROM tarefa WHERE coluna_id = " + aFazer))
                .isEqualTo("1000.0000000000,1500.0000000000,2000.0000000000");
        assertThat(texto("SELECT versao::text FROM tarefa WHERE id = " + b)).isEqualTo("0");
    }

    @Test
    void depoisDeMoverAsTarefasAColunaPodeSerExcluida() throws Exception {
        long a = criar(aFazer, "A");
        mover(a, emAndamento, null, null, 0);

        assertThat(enviar(ANA, "DELETE", "/colunas/" + aFazer, null).statusCode()).isEqualTo(204);
    }

    // ---- excluir ----

    @Test
    void excluiEMantemOEventoSemReferencia() throws Exception {
        long t = criar(aFazer, "Some");

        var resp = enviar(ANA, "DELETE", "/tarefas/" + t + "?versao=0", null);

        assertThat(resp.statusCode()).isEqualTo(204);
        assertThat(titulos(aFazer)).isEmpty();
        assertThat(numero("SELECT count(*) FROM evento WHERE tipo = 'TAREFA_EXCLUIDA' AND tarefa_id IS NULL"))
                .isEqualTo(1);
        assertThat(texto("SELECT dados::text FROM evento WHERE tipo = 'TAREFA_EXCLUIDA'")).contains("Some");
    }

    @Test
    void excluirExigeVersaoAtual() throws Exception {
        long t = criar(aFazer, "T");

        assertThat(enviar(ANA, "DELETE", "/tarefas/" + t, null).statusCode()).isEqualTo(400);
        assertThat(enviar(ANA, "DELETE", "/tarefas/" + t + "?versao=abc", null).statusCode()).isEqualTo(400);
        assertThat(enviar(ANA, "DELETE", "/tarefas/" + t + "?versao=7", null).statusCode()).isEqualTo(409);
        assertThat(titulos(aFazer)).containsExactly("T");
    }

    // ---- isolamento ----

    @Test
    void outroUsuarioNaoEnxergaATarefa() throws Exception {
        long t = criar(aFazer, "Da Ana");
        long colunaDoBeto = idDaColuna(criarQuadro(BETO, "Do Beto"), 0);

        assertThat(enviar(BETO, "PATCH", "/tarefas/" + t, "{\"titulo\":\"x\",\"versao\":0}").statusCode()).isEqualTo(404);
        assertThat(mover(BETO, t, colunaDoBeto, null, null, 0).statusCode()).isEqualTo(404);
        assertThat(enviar(BETO, "DELETE", "/tarefas/" + t + "?versao=0", null).statusCode()).isEqualTo(404);
        assertThat(texto("SELECT titulo || '/' || coluna_id FROM tarefa WHERE id = " + t)).isEqualTo("Da Ana/" + aFazer);
    }

    // ---- utilitários ----

    private long criar(long coluna, String titulo) throws Exception {
        var resp = enviar(ANA, "POST", "/quadros/" + quadro + "/tarefas",
                "{\"colunaId\":" + coluna + ",\"titulo\":\"" + titulo + "\"" + PRAZO_E_PRIORIDADE + "}");
        assertThat(resp.statusCode()).isEqualTo(201);
        return id(corpo(resp));
    }

    private static HttpResponse<String> mover(long tarefa, long coluna, Long anterior, Long proximo, int versao)
            throws Exception {
        return mover(ANA, tarefa, coluna, anterior, proximo, versao);
    }

    private static HttpResponse<String> mover(long usuario, long tarefa, long coluna, Long anterior, Long proximo,
                                              int versao) throws Exception {
        return enviar(usuario, "POST", "/tarefas/" + tarefa + "/mover",
                "{\"colunaId\":%d,\"anteriorId\":%s,\"proximoId\":%s,\"versao\":%d}"
                        .formatted(coluna, anterior, proximo, versao));
    }

    /** Títulos da coluna na ordem em que a API devolve. */
    private List<String> titulos(long coluna) throws Exception {
        return mapas(corpo(enviar(ANA, "GET", "/quadros/" + quadro, null)).get("colunas")).stream()
                .filter(c -> id(c) == coluna)
                .flatMap(c -> mapas(c.get("tarefas")).stream())
                .map(t -> (String) t.get("titulo"))
                .toList();
    }
}
