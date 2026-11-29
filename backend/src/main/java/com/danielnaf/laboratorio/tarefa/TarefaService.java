package com.danielnaf.laboratorio.tarefa;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Validacao;
import com.danielnaf.laboratorio.historico.EventoDao;
import com.danielnaf.laboratorio.historico.TipoEvento;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.quadro.Coluna;
import com.danielnaf.laboratorio.quadro.ColunaDao;
import com.danielnaf.laboratorio.tarefa.dto.EdicaoTarefa;
import com.danielnaf.laboratorio.tarefa.dto.MoverTarefa;
import com.danielnaf.laboratorio.tarefa.dto.TarefaNova;
import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Casos de uso de tarefas. Toda escrita trava a tarefa, confere a {@code versao} enviada pelo cliente
 * e grava o evento de histórico na mesma transação (ADR 002).
 */
public final class TarefaService {

    static final int TITULO_MAX = 200;
    static final int DESCRICAO_MAX = 5000;

    private final Transacao transacao;
    private final TarefaDao tarefas;
    private final ColunaDao colunas;
    private final EventoDao eventos;
    private final PosicaoService posicoes;

    public TarefaService(Transacao transacao, TarefaDao tarefas, ColunaDao colunas, EventoDao eventos,
                         PosicaoService posicoes) {
        this.transacao = transacao;
        this.tarefas = tarefas;
        this.colunas = colunas;
        this.eventos = eventos;
        this.posicoes = posicoes;
    }

    /** Cria no fim da coluna. A coluna fica travada, como no mover e na exclusão de coluna. */
    public TarefaResposta criar(long usuarioId, long quadroId, TarefaNova nova) {
        Validacao v = new Validacao();
        Long colunaId = v.obrigatorio("colunaId", nova.colunaId());
        String titulo = v.texto("titulo", nova.titulo(), 1, TITULO_MAX);
        String descricao = v.textoOpcional("descricao", nova.descricao(), DESCRICAO_MAX);
        LocalDate prazo = v.data("prazo", nova.prazo());
        Prioridade prioridade = v.opcao("prioridade", nova.prioridade(), Prioridade.class);
        v.validar();

        return transacao.executar(c -> {
            Coluna coluna = colunas.buscarDoUsuario(c, colunaId, usuarioId, true)
                    .filter(col -> col.quadroId() == quadroId)
                    .orElseThrow(ApiException::naoEncontrado);
            Tarefa t = tarefas.inserirNoFim(c, quadroId, coluna.id(), titulo, descricao, prazo, prioridade);
            eventos.registrar(c, quadroId, usuarioId, t.id(), TipoEvento.TAREFA_CRIADA, Map.of(
                    "titulo", titulo, "colunaId", coluna.id(), "coluna", coluna.nome(),
                    "prazo", prazo.toString(), "prioridade", prioridade.name()));
            return t.resposta();
        });
    }

    /**
     * Altera qualquer combinação de título, descrição, prazo e prioridade.
     * Se nada mudar de fato, devolve a tarefa sem incrementar a versão.
     */
    public TarefaResposta editar(long usuarioId, long tarefaId, EdicaoTarefa edicao) {
        Validacao v = new Validacao();
        if (!edicao.alteraAlgo()) {
            v.erro("titulo", "informe ao menos um entre titulo, descricao, prazo e prioridade");
        }
        String titulo = edicao.alterarTitulo() ? v.texto("titulo", edicao.titulo(), 1, TITULO_MAX) : null;
        String descricao = edicao.alterarDescricao()
                ? v.textoOpcional("descricao", edicao.descricao(), DESCRICAO_MAX) : null;
        LocalDate prazo = edicao.alterarPrazo() ? v.data("prazo", edicao.prazo()) : null;
        Prioridade prioridade = edicao.alterarPrioridade()
                ? v.opcao("prioridade", edicao.prioridade(), Prioridade.class) : null;
        Integer versao = v.obrigatorio("versao", edicao.versao());
        v.validar();

        return transacao.executar(c -> {
            Tarefa atual = travarConferindoVersao(c, tarefaId, usuarioId, versao);
            String novoTitulo = edicao.alterarTitulo() ? titulo : atual.titulo();
            String novaDescricao = edicao.alterarDescricao() ? descricao : atual.descricao();
            LocalDate novoPrazo = edicao.alterarPrazo() ? prazo : atual.prazo();
            Prioridade novaPrioridade = edicao.alterarPrioridade() ? prioridade : atual.prioridade();

            List<String> campos = new ArrayList<>();
            if (!novoTitulo.equals(atual.titulo())) {
                campos.add("titulo");
            }
            if (!Objects.equals(novaDescricao, atual.descricao())) {
                campos.add("descricao");
            }
            if (!novoPrazo.equals(atual.prazo())) {
                campos.add("prazo");
            }
            if (novaPrioridade != atual.prioridade()) {
                campos.add("prioridade");
            }
            if (campos.isEmpty()) {
                return atual.resposta();
            }

            Tarefa editada = tarefas.editar(c, tarefaId, novoTitulo, novaDescricao, novoPrazo, novaPrioridade);
            Map<String, Object> dados = new LinkedHashMap<>();
            dados.put("titulo", novoTitulo);
            dados.put("campos", campos);
            if (campos.contains("titulo")) {
                dados.put("tituloAnterior", atual.titulo());
            }
            if (campos.contains("prazo")) {
                dados.put("prazoAnterior", atual.prazo().toString());
                dados.put("prazo", novoPrazo.toString());
            }
            if (campos.contains("prioridade")) {
                dados.put("prioridadeAnterior", atual.prioridade().name());
                dados.put("prioridade", novaPrioridade.name());
            }
            eventos.registrar(c, atual.quadroId(), usuarioId, tarefaId, TipoEvento.TAREFA_EDITADA, dados);
            return editada.resposta();
        });
    }

    /**
     * Move para a coluna destino, entre {@code anteriorId} e {@code proximoId}. Ordem de bloqueio fixa:
     * coluna destino, depois tarefa (evita deadlock). Vizinhos que não são adjacentes na coluna destino
     * indicam que o cliente está com o quadro desatualizado → {@code 409 VIZINHOS_INVALIDOS}.
     */
    public TarefaResposta mover(long usuarioId, long tarefaId, MoverTarefa mover) {
        Validacao v = new Validacao();
        Long colunaId = v.obrigatorio("colunaId", mover.colunaId());
        Integer versao = v.obrigatorio("versao", mover.versao());
        if (mover.anteriorId() != null && mover.anteriorId().equals(mover.proximoId())) {
            v.erro("proximoId", "deve ser diferente de anteriorId");
        }
        v.validar();

        return transacao.executar(c -> {
            Tarefa semTrava = tarefaDoUsuario(c, tarefaId, usuarioId, false);
            Coluna destino = colunas.buscarDoUsuario(c, colunaId, usuarioId, true)
                    .filter(col -> col.quadroId() == semTrava.quadroId())
                    .orElseThrow(ApiException::naoEncontrado);
            Tarefa atual = travarConferindoVersao(c, tarefaId, usuarioId, versao);

            BigDecimal posicao = calcularPosicao(c, atual, destino.id(), mover.anteriorId(), mover.proximoId());
            Tarefa movida = tarefas.mover(c, tarefaId, destino.id(), posicao);

            String nomeOrigem = atual.colunaId() == destino.id()
                    ? destino.nome()
                    : colunas.buscarDoUsuario(c, atual.colunaId(), usuarioId, false).map(Coluna::nome).orElse("");
            eventos.registrar(c, atual.quadroId(), usuarioId, tarefaId, TipoEvento.TAREFA_MOVIDA, Map.of(
                    "titulo", atual.titulo(),
                    "deColunaId", atual.colunaId(), "deColuna", nomeOrigem,
                    "paraColunaId", destino.id(), "paraColuna", destino.nome()));
            return movida.resposta();
        });
    }

    public void excluir(long usuarioId, long tarefaId, Integer versao) {
        Validacao v = new Validacao();
        v.obrigatorio("versao", versao);
        v.validar();

        transacao.executar(c -> {
            Tarefa atual = travarConferindoVersao(c, tarefaId, usuarioId, versao);
            String coluna = colunas.buscarDoUsuario(c, atual.colunaId(), usuarioId, false)
                    .map(Coluna::nome).orElse("");
            // O evento é gravado antes: ao excluir a tarefa, o tarefa_id dele vira NULL (ON DELETE SET NULL).
            eventos.registrar(c, atual.quadroId(), usuarioId, tarefaId, TipoEvento.TAREFA_EXCLUIDA,
                    Map.of("titulo", atual.titulo(), "colunaId", atual.colunaId(), "coluna", coluna));
            tarefas.excluir(c, tarefaId);
            return null;
        });
    }

    private BigDecimal calcularPosicao(Connection c, Tarefa tarefa, long colunaId, Long anteriorId, Long proximoId)
            throws SQLException {
        BigDecimal anterior = posicaoDoVizinho(c, tarefa, colunaId, anteriorId);
        BigDecimal proximo = posicaoDoVizinho(c, tarefa, colunaId, proximoId);
        if (anterior != null && proximo != null && anterior.compareTo(proximo) >= 0) {
            throw vizinhosInvalidos();
        }
        if (tarefas.contarEntre(c, colunaId, tarefa.id(), anterior, proximo) > 0) {
            throw vizinhosInvalidos();
        }

        var calculada = posicoes.entre(anterior, proximo);
        if (calculada.isPresent()) {
            return calculada.get();
        }
        // Sem espaço entre os vizinhos: reindexa a coluna (já travada) e recalcula.
        List<Long> ids = tarefas.listarIdsDaColuna(c, colunaId, tarefa.id());
        tarefas.atualizarPosicoes(c, ids, posicoes.reindexar(ids.size()));
        return posicoes.entre(posicaoDoVizinho(c, tarefa, colunaId, anteriorId),
                posicaoDoVizinho(c, tarefa, colunaId, proximoId)).orElseThrow();
    }

    private BigDecimal posicaoDoVizinho(Connection c, Tarefa tarefa, long colunaId, Long vizinhoId)
            throws SQLException {
        if (vizinhoId == null) {
            return null;
        }
        Tarefa vizinho = tarefas.buscar(c, vizinhoId)
                .filter(t -> t.colunaId() == colunaId && t.id() != tarefa.id())
                .orElseThrow(TarefaService::vizinhosInvalidos);
        return vizinho.posicao();
    }

    private Tarefa travarConferindoVersao(Connection c, long tarefaId, long usuarioId, int versao)
            throws SQLException {
        Tarefa atual = tarefaDoUsuario(c, tarefaId, usuarioId, true);
        if (atual.versao() != versao) {
            throw ApiException.conflito("CONFLITO_VERSAO",
                    "A tarefa foi alterada em outro lugar (versão atual " + atual.versao() + "). Recarregue o quadro.");
        }
        return atual;
    }

    private Tarefa tarefaDoUsuario(Connection c, long tarefaId, long usuarioId, boolean bloquear)
            throws SQLException {
        return tarefas.buscarDoUsuario(c, tarefaId, usuarioId, bloquear).orElseThrow(ApiException::naoEncontrado);
    }

    private static ApiException vizinhosInvalidos() {
        return ApiException.conflito("VIZINHOS_INVALIDOS",
                "Os vizinhos informados não são adjacentes na coluna destino. Recarregue o quadro.");
    }
}
