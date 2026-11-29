package com.danielnaf.laboratorio.quadro;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Validacao;
import com.danielnaf.laboratorio.historico.EventoDao;
import com.danielnaf.laboratorio.historico.TipoEvento;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.quadro.dto.ColunaDetalhe;
import com.danielnaf.laboratorio.quadro.dto.ColunaResumo;
import com.danielnaf.laboratorio.quadro.dto.QuadroDetalhe;
import com.danielnaf.laboratorio.quadro.dto.QuadroResumo;
import com.danielnaf.laboratorio.tarefa.TarefaDao;
import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Casos de uso de quadros e colunas. Cada método é uma transação, incluindo o evento de histórico.
 * Recurso inexistente ou de outro usuário responde {@code 404}.
 */
public final class QuadroService {

    static final List<String> COLUNAS_PADRAO = List.of("A fazer", "Em andamento", "Concluído");
    static final int TITULO_MAX = 100;
    static final int NOME_COLUNA_MAX = 50;

    private final Transacao transacao;
    private final QuadroDao quadros;
    private final ColunaDao colunas;
    private final TarefaDao tarefas;
    private final EventoDao eventos;

    public QuadroService(Transacao transacao, QuadroDao quadros, ColunaDao colunas, TarefaDao tarefas,
                         EventoDao eventos) {
        this.transacao = transacao;
        this.quadros = quadros;
        this.colunas = colunas;
        this.tarefas = tarefas;
        this.eventos = eventos;
    }

    public List<QuadroResumo> listar(long usuarioId) {
        return transacao.executar(c -> quadros.listar(c, usuarioId));
    }

    /** Cria o quadro já com as colunas padrão. */
    public QuadroDetalhe criar(long usuarioId, String titulo) {
        String t = validarTitulo(titulo);
        return transacao.executar(c -> {
            QuadroResumo q = quadros.inserir(c, usuarioId, t);
            for (String nome : COLUNAS_PADRAO) {
                colunas.inserirNoFim(c, q.id(), nome);
            }
            eventos.registrar(c, q.id(), usuarioId, null, TipoEvento.QUADRO_CRIADO, Map.of("titulo", t));
            return montarDetalhe(c, q);
        });
    }

    public QuadroDetalhe detalhar(long usuarioId, long quadroId) {
        return transacao.executar(c -> montarDetalhe(c, quadroDoUsuario(c, quadroId, usuarioId, false)));
    }

    public QuadroResumo renomear(long usuarioId, long quadroId, String titulo) {
        String t = validarTitulo(titulo);
        return transacao.executar(c -> {
            QuadroResumo atual = quadroDoUsuario(c, quadroId, usuarioId, true);
            if (atual.titulo().equals(t)) {
                return atual;
            }
            quadros.atualizarTitulo(c, quadroId, t);
            eventos.registrar(c, quadroId, usuarioId, null, TipoEvento.QUADRO_RENOMEADO,
                    Map.of("de", atual.titulo(), "para", t));
            return new QuadroResumo(atual.id(), t, atual.criadoEm());
        });
    }

    public void excluir(long usuarioId, long quadroId) {
        boolean removido = transacao.executar(c -> quadros.excluir(c, quadroId, usuarioId));
        if (!removido) {
            throw ApiException.naoEncontrado();
        }
    }

    /** Cria uma coluna depois da última do quadro. */
    public ColunaDetalhe criarColuna(long usuarioId, long quadroId, String nome) {
        String n = validarNomeColuna(nome);
        return transacao.executar(c -> {
            quadroDoUsuario(c, quadroId, usuarioId, false);
            ColunaResumo coluna = colunas.inserirNoFim(c, quadroId, n);
            eventos.registrar(c, quadroId, usuarioId, null, TipoEvento.COLUNA_CRIADA,
                    Map.of("colunaId", coluna.id(), "nome", n));
            return new ColunaDetalhe(coluna.id(), coluna.nome(), List.of());
        });
    }

    public ColunaResumo renomearColuna(long usuarioId, long colunaId, String nome) {
        String n = validarNomeColuna(nome);
        return transacao.executar(c -> {
            Coluna atual = colunaDoUsuario(c, colunaId, usuarioId);
            if (!atual.nome().equals(n)) {
                colunas.renomear(c, colunaId, n);
                eventos.registrar(c, atual.quadroId(), usuarioId, null, TipoEvento.COLUNA_RENOMEADA,
                        Map.of("colunaId", colunaId, "de", atual.nome(), "para", n));
            }
            return new ColunaResumo(colunaId, n);
        });
    }

    /**
     * Exclui a coluna somente se estiver vazia. A linha da coluna fica travada durante a checagem,
     * o que impede que uma tarefa seja criada ou movida para ela no meio do caminho.
     */
    public void excluirColuna(long usuarioId, long colunaId) {
        transacao.executar(c -> {
            Coluna coluna = colunaDoUsuario(c, colunaId, usuarioId);
            if (tarefas.contarPorColuna(c, colunaId) > 0) {
                throw ApiException.conflito("COLUNA_NAO_VAZIA",
                        "Mova ou exclua as tarefas antes de excluir a coluna.");
            }
            eventos.registrar(c, coluna.quadroId(), usuarioId, null, TipoEvento.COLUNA_EXCLUIDA,
                    Map.of("colunaId", colunaId, "nome", coluna.nome()));
            colunas.excluir(c, colunaId);
            return null;
        });
    }

    private QuadroResumo quadroDoUsuario(Connection c, long quadroId, long usuarioId, boolean bloquear)
            throws SQLException {
        return quadros.buscar(c, quadroId, usuarioId, bloquear).orElseThrow(ApiException::naoEncontrado);
    }

    /** Sempre com bloqueio: só é usado antes de escrever na coluna. */
    private Coluna colunaDoUsuario(Connection c, long colunaId, long usuarioId) throws SQLException {
        return colunas.buscarDoUsuario(c, colunaId, usuarioId, true).orElseThrow(ApiException::naoEncontrado);
    }

    private QuadroDetalhe montarDetalhe(Connection c, QuadroResumo q) throws SQLException {
        Map<Long, List<TarefaResposta>> porColuna = tarefas.listarPorQuadro(c, q.id()).stream()
                .collect(Collectors.groupingBy(TarefaResposta::colunaId));
        List<ColunaDetalhe> detalhes = colunas.listarPorQuadro(c, q.id()).stream()
                .map(col -> new ColunaDetalhe(col.id(), col.nome(), porColuna.getOrDefault(col.id(), List.of())))
                .toList();
        return new QuadroDetalhe(q.id(), q.titulo(), q.criadoEm(), detalhes);
    }

    private static String validarTitulo(String titulo) {
        Validacao v = new Validacao();
        String t = v.texto("titulo", titulo, 1, TITULO_MAX);
        v.validar();
        return t;
    }

    private static String validarNomeColuna(String nome) {
        Validacao v = new Validacao();
        String n = v.texto("nome", nome, 1, NOME_COLUNA_MAX);
        v.validar();
        return n;
    }
}
