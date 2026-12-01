package com.danielnaf.laboratorio.historico;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.historico.dto.EventoResposta;
import com.danielnaf.laboratorio.historico.dto.PaginaHistorico;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.quadro.QuadroDao;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Leitura do histórico de um quadro, paginada por cursor. O cursor é opaco para o cliente:
 * hoje é o id do último evento da página em Base64, mas pode mudar sem quebrar o front.
 */
public final class HistoricoService {

    static final int LIMITE_PADRAO = 20;
    static final int LIMITE_MAXIMO = 100;

    private final Transacao transacao;
    private final QuadroDao quadros;
    private final EventoDao eventos;

    public HistoricoService(Transacao transacao, QuadroDao quadros, EventoDao eventos) {
        this.transacao = transacao;
        this.quadros = quadros;
        this.eventos = eventos;
    }

    public PaginaHistorico listar(long usuarioId, long quadroId, Optional<String> limite, Optional<String> cursor) {
        int tamanho = limite.map(HistoricoService::lerLimite).orElse(LIMITE_PADRAO);
        long antesDe = cursor.map(HistoricoService::lerCursor).orElse(Long.MAX_VALUE);
        return transacao.executar(c -> {
            quadros.buscar(c, quadroId, usuarioId, false).orElseThrow(ApiException::naoEncontrado);
            // Busca um a mais só para saber se existe próxima página.
            List<EventoResposta> itens = eventos.listar(c, quadroId, antesDe, tamanho + 1);
            if (itens.size() <= tamanho) {
                return new PaginaHistorico(itens, null);
            }
            List<EventoResposta> pagina = List.copyOf(itens.subList(0, tamanho));
            return new PaginaHistorico(pagina, cursorPara(pagina.getLast().id()));
        });
    }

    static String cursorPara(long id) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(Long.toString(id).getBytes(StandardCharsets.US_ASCII));
    }

    static long lerCursor(String cursor) {
        try {
            long id = Long.parseLong(new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.US_ASCII));
            if (id > 0) {
                return id;
            }
        } catch (IllegalArgumentException e) {
            // Base64 ou número inválido: cai no erro abaixo (NumberFormatException também é IllegalArgumentException).
        }
        throw ApiException.validacao("cursor", "é inválido; use o proximoCursor da página anterior");
    }

    static int lerLimite(String limite) {
        try {
            int valor = Integer.parseInt(limite);
            if (valor >= 1 && valor <= LIMITE_MAXIMO) {
                return valor;
            }
        } catch (NumberFormatException e) {
            // cai no erro abaixo
        }
        throw ApiException.validacao("limite", "deve ser um número entre 1 e " + LIMITE_MAXIMO);
    }
}
