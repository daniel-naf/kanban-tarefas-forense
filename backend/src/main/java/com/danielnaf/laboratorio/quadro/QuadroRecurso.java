package com.danielnaf.laboratorio.quadro;

import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.quadro.dto.ColunaDetalhe;
import com.danielnaf.laboratorio.quadro.dto.ColunaEntrada;
import com.danielnaf.laboratorio.quadro.dto.QuadroDetalhe;
import com.danielnaf.laboratorio.quadro.dto.QuadroEntrada;

/** Rotas HTTP de quadros e colunas (ver docs/api.md). Só traduz HTTP; regras ficam no service. */
public final class QuadroRecurso {

    private final QuadroService service;

    public QuadroRecurso(QuadroService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.get("/quadros", req -> Resposta.ok(service.listar(req.usuarioId())))
                .post("/quadros", req -> {
                    QuadroDetalhe q = service.criar(req.usuarioId(), req.corpo(QuadroEntrada.class).titulo());
                    return Resposta.criado("/api/quadros/" + q.id(), q);
                })
                .get("/quadros/{id}", req -> Resposta.ok(service.detalhar(req.usuarioId(), req.id("id"))))
                .put("/quadros/{id}", req -> Resposta.ok(
                        service.renomear(req.usuarioId(), req.id("id"), req.corpo(QuadroEntrada.class).titulo())))
                .delete("/quadros/{id}", req -> {
                    service.excluir(req.usuarioId(), req.id("id"));
                    return Resposta.semConteudo();
                })
                .post("/quadros/{id}/colunas", req -> {
                    ColunaDetalhe col = service.criarColuna(req.usuarioId(), req.id("id"),
                            req.corpo(ColunaEntrada.class).nome());
                    return Resposta.criado("/api/colunas/" + col.id(), col);
                })
                .patch("/colunas/{id}", req -> Resposta.ok(
                        service.renomearColuna(req.usuarioId(), req.id("id"), req.corpo(ColunaEntrada.class).nome())))
                .delete("/colunas/{id}", req -> {
                    service.excluirColuna(req.usuarioId(), req.id("id"));
                    return Resposta.semConteudo();
                });
    }
}
