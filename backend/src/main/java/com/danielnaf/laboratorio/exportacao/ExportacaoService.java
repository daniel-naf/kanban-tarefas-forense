package com.danielnaf.laboratorio.exportacao;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Validacao;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.quadro.QuadroDao;
import com.danielnaf.laboratorio.tarefa.Prioridade;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Exportação das tarefas de um quadro em CSV, em streaming (ADR 003).
 * Em duas etapas: {@link #preparar} valida e confere a posse antes de qualquer byte ser enviado
 * (para ainda poder responder 400/404), e {@link Exportacao#escrever} lê o banco e escreve linha a linha.
 */
public final class ExportacaoService {

    public static final String TIPO_CONTEUDO = "text/csv";
    static final ZoneId FUSO_PADRAO = ZoneId.of("America/Sao_Paulo");
    /** Linhas trazidas do banco por vez. Sem isso, o driver carrega o resultado inteiro na memória. */
    static final int LOTE = 500;

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String[] CABECALHO = {
        "id", "titulo", "descricao", "coluna", "ordem", "prazo", "prioridade", "criado_em", "atualizado_em"
    };

    private final Transacao transacao;
    private final QuadroDao quadros;
    private final Clock relogio;

    public ExportacaoService(Transacao transacao, QuadroDao quadros, Clock relogio) {
        this.transacao = transacao;
        this.quadros = quadros;
        this.relogio = relogio;
    }

    /**
     * @param separador {@code ponto-e-virgula} (padrão, para o Excel em português) ou {@code virgula}
     * @param fuso      ID IANA, ex.: {@code America/Sao_Paulo} (padrão)
     */
    public Exportacao preparar(long usuarioId, long quadroId, Optional<String> separador, Optional<String> fuso) {
        Validacao v = new Validacao();
        char sep = switch (separador.orElse("ponto-e-virgula")) {
            case "ponto-e-virgula" -> ';';
            case "virgula" -> ',';
            default -> {
                v.erro("separador", "deve ser ponto-e-virgula ou virgula");
                yield ';';
            }
        };
        ZoneId zona = FUSO_PADRAO;
        if (fuso.isPresent()) {
            try {
                zona = ZoneId.of(fuso.get());
            } catch (DateTimeException e) {
                v.erro("fuso", "deve ser um fuso IANA, ex.: America/Sao_Paulo");
            }
        }
        v.validar();
        transacao.executar(c -> quadros.buscar(c, quadroId, usuarioId, false)).orElseThrow(ApiException::naoEncontrado);
        return new Exportacao(quadroId, sep, zona);
    }

    /** Exportação pronta para ser escrita: já validada e com a posse do quadro conferida. */
    public final class Exportacao {

        private final long quadroId;
        private final char separador;
        private final ZoneId fuso;

        private Exportacao(long quadroId, char separador, ZoneId fuso) {
            this.quadroId = quadroId;
            this.separador = separador;
            this.fuso = fuso;
        }

        /** Ex.: {@code quadro-7-20261129.csv}, com a data de hoje no fuso pedido. */
        public String nomeArquivo() {
            return "quadro-" + quadroId + "-" + LocalDate.now(relogio.withZone(fuso))
                    .format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
        }

        public void escrever(Writer saida) throws IOException {
            try {
                transacao.executar(c -> {
                    escreverLinhas(c, saida);
                    return null;
                });
            } catch (UncheckedIOException e) {
                throw e.getCause();
            }
        }

        private void escreverLinhas(Connection c, Writer saida) throws SQLException {
            CsvWriter csv = new CsvWriter(saida, separador);
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT t.id, t.titulo, t.descricao, co.nome AS coluna,
                           row_number() OVER (PARTITION BY t.coluna_id ORDER BY t.posicao, t.id) AS ordem,
                           t.prazo, t.prioridade, t.criado_em, t.atualizado_em
                    FROM tarefa t JOIN coluna co ON co.id = t.coluna_id
                    WHERE t.quadro_id = ?
                    ORDER BY co.posicao, co.id, t.posicao, t.id""")) {
                ps.setFetchSize(LOTE);
                ps.setLong(1, quadroId);
                try (ResultSet rs = ps.executeQuery()) {
                    csv.bom();
                    csv.linha(CABECALHO);
                    while (rs.next()) {
                        csv.linha(
                                Long.toString(rs.getLong("id")),
                                rs.getString("titulo"),
                                rs.getString("descricao"),
                                rs.getString("coluna"),
                                Long.toString(rs.getLong("ordem")),
                                rs.getObject("prazo", LocalDate.class).format(DATA),
                                Prioridade.valueOf(rs.getString("prioridade")).rotulo(),
                                dataHora(rs, "criado_em"),
                                dataHora(rs, "atualizado_em"));
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        private String dataHora(ResultSet rs, String coluna) throws SQLException {
            return rs.getObject(coluna, OffsetDateTime.class).atZoneSameInstant(fuso).format(DATA_HORA);
        }
    }
}
