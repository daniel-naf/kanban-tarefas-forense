package com.danielnaf.laboratorio.prova;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Validacao;
import com.danielnaf.laboratorio.historico.EventoDao;
import com.danielnaf.laboratorio.historico.TipoEvento;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.prova.dto.EdicaoProva;
import com.danielnaf.laboratorio.prova.dto.ProvaNova;
import com.danielnaf.laboratorio.prova.dto.ProvaResposta;
import com.danielnaf.laboratorio.quadro.QuadroDao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provas de um quadro. Diferente das tarefas, não têm coluna nem posição: só data, conteúdo e nota.
 * Cada escrita grava o evento de histórico na mesma transação. Sem controle de versão: é um app pessoal
 * e a prova não é arrastada, então "a última gravação vale" é suficiente.
 */
public final class ProvaService {

    static final int TITULO_MAX = 200;
    static final int CONTEUDO_MAX = 5000;
    static final BigDecimal NOTA_MAXIMA = BigDecimal.TEN;

    private final Transacao transacao;
    private final QuadroDao quadros;
    private final ProvaDao provas;
    private final EventoDao eventos;

    public ProvaService(Transacao transacao, QuadroDao quadros, ProvaDao provas, EventoDao eventos) {
        this.transacao = transacao;
        this.quadros = quadros;
        this.provas = provas;
        this.eventos = eventos;
    }

    public List<ProvaResposta> listar(long usuarioId, long quadroId) {
        return transacao.executar(c -> {
            quadros.buscar(c, quadroId, usuarioId, false).orElseThrow(ApiException::naoEncontrado);
            return provas.listarPorQuadro(c, quadroId);
        });
    }

    public ProvaResposta criar(long usuarioId, long quadroId, ProvaNova nova) {
        Validacao v = new Validacao();
        String titulo = v.texto("titulo", nova.titulo(), 1, TITULO_MAX);
        LocalDate data = v.data("data", nova.data());
        String conteudo = v.textoOpcional("conteudo", nova.conteudo(), CONTEUDO_MAX);
        BigDecimal nota = validarNota(v, nova.nota());
        v.validar();

        return transacao.executar(c -> {
            quadros.buscar(c, quadroId, usuarioId, false).orElseThrow(ApiException::naoEncontrado);
            ProvaResposta p = provas.inserir(c, quadroId, titulo, data, conteudo, nota);
            eventos.registrar(c, quadroId, usuarioId, null, TipoEvento.PROVA_CRIADA,
                    Map.of("provaId", p.id(), "titulo", titulo, "data", data.toString()));
            return p;
        });
    }

    /** Altera qualquer combinação de título, data, conteúdo e nota. Sem mudança real, não grava nada. */
    public ProvaResposta editar(long usuarioId, long provaId, EdicaoProva edicao) {
        Validacao v = new Validacao();
        if (!edicao.alteraAlgo()) {
            v.erro("titulo", "informe ao menos um entre titulo, data, conteudo e nota");
        }
        String titulo = edicao.alterarTitulo() ? v.texto("titulo", edicao.titulo(), 1, TITULO_MAX) : null;
        LocalDate data = edicao.alterarData() ? v.data("data", edicao.data()) : null;
        String conteudo = edicao.alterarConteudo() ? v.textoOpcional("conteudo", edicao.conteudo(), CONTEUDO_MAX) : null;
        BigDecimal nota = edicao.alterarNota() ? validarNota(v, edicao.nota()) : null;
        v.validar();

        return transacao.executar(c -> {
            ProvaResposta atual = provas.buscarDoUsuario(c, provaId, usuarioId).orElseThrow(ApiException::naoEncontrado);
            String novoTitulo = edicao.alterarTitulo() ? titulo : atual.titulo();
            LocalDate novaData = edicao.alterarData() ? data : atual.data();
            String novoConteudo = edicao.alterarConteudo() ? conteudo : atual.conteudo();
            BigDecimal novaNota = edicao.alterarNota() ? nota : atual.nota();

            List<String> campos = new ArrayList<>();
            if (!novoTitulo.equals(atual.titulo())) {
                campos.add("titulo");
            }
            if (!novaData.equals(atual.data())) {
                campos.add("data");
            }
            if (!Objects.equals(novoConteudo, atual.conteudo())) {
                campos.add("conteudo");
            }
            // compareTo, e não equals: para BigDecimal, 8.5 e 8.50 são "diferentes" no equals.
            if (comparar(novaNota, atual.nota()) != 0) {
                campos.add("nota");
            }
            if (campos.isEmpty()) {
                return atual;
            }

            ProvaResposta editada = provas.editar(c, provaId, novoTitulo, novaData, novoConteudo, novaNota);
            Map<String, Object> dados = new LinkedHashMap<>();
            dados.put("provaId", provaId);
            dados.put("titulo", novoTitulo);
            dados.put("campos", campos);
            if (campos.contains("titulo")) {
                dados.put("tituloAnterior", atual.titulo());
            }
            if (campos.contains("data")) {
                dados.put("dataAnterior", atual.data().toString());
                dados.put("data", novaData.toString());
            }
            if (campos.contains("nota")) {
                dados.put("notaAnterior", atual.nota());
                dados.put("nota", novaNota);
            }
            eventos.registrar(c, atual.quadroId(), usuarioId, null, TipoEvento.PROVA_EDITADA, dados);
            return editada;
        });
    }

    public void excluir(long usuarioId, long provaId) {
        transacao.executar(c -> {
            ProvaResposta p = provas.buscarDoUsuario(c, provaId, usuarioId).orElseThrow(ApiException::naoEncontrado);
            eventos.registrar(c, p.quadroId(), usuarioId, null, TipoEvento.PROVA_EXCLUIDA,
                    Map.of("provaId", provaId, "titulo", p.titulo(), "data", p.data().toString()));
            provas.excluir(c, provaId);
            return null;
        });
    }

    /** Nota opcional entre 0 e 10, com no máximo duas casas decimais. */
    static BigDecimal validarNota(Validacao v, BigDecimal nota) {
        if (nota == null) {
            return null;
        }
        if (nota.signum() < 0 || nota.compareTo(NOTA_MAXIMA) > 0) {
            v.erro("nota", "deve estar entre 0 e 10");
            return null;
        }
        if (nota.stripTrailingZeros().scale() > 2) {
            v.erro("nota", "deve ter no máximo duas casas decimais");
            return null;
        }
        return nota;
    }

    private static int comparar(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return a == b ? 0 : 1;
        }
        return a.compareTo(b);
    }
}
