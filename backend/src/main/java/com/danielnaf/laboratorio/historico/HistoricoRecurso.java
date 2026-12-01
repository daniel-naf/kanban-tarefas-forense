package com.danielnaf.laboratorio.historico;

import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;

/** Rota de leitura do histórico (ver docs/api.md, "Histórico"). */
public final class HistoricoRecurso {

    private final HistoricoService service;

    public HistoricoRecurso(HistoricoService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.get("/quadros/{id}/historico", req -> Resposta.ok(
                service.listar(req.usuarioId(), req.id("id"), req.query("limite"), req.query("cursor"))));
    }
}
