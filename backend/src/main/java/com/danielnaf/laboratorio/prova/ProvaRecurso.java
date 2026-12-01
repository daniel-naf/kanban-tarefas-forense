package com.danielnaf.laboratorio.prova;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.http.Requisicao;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.prova.dto.EdicaoProva;
import com.danielnaf.laboratorio.prova.dto.ProvaNova;
import com.danielnaf.laboratorio.prova.dto.ProvaResposta;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.math.BigDecimal;

/** Rotas HTTP de provas (ver docs/api.md, "Provas"). */
public final class ProvaRecurso {

    private final ProvaService service;

    public ProvaRecurso(ProvaService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.get("/quadros/{id}/provas", req -> Resposta.ok(service.listar(req.usuarioId(), req.id("id"))))
                .post("/quadros/{id}/provas", req -> {
                    ProvaResposta p = service.criar(req.usuarioId(), req.id("id"), req.corpo(ProvaNova.class));
                    return Resposta.criado("/api/provas/" + p.id(), p);
                })
                .patch("/provas/{id}", req -> Resposta.ok(service.editar(req.usuarioId(), req.id("id"), edicao(req))))
                .delete("/provas/{id}", req -> {
                    service.excluir(req.usuarioId(), req.id("id"));
                    return Resposta.semConteudo();
                });
    }

    /** Lê o PATCH como árvore para distinguir campo ausente de campo com {@code null}. */
    private static EdicaoProva edicao(Requisicao req) throws IOException {
        JsonNode corpo = req.corpo(JsonNode.class);
        if (!corpo.isObject()) {
            throw ApiException.jsonInvalido();
        }
        return new EdicaoProva(
                corpo.has("titulo"), texto(corpo.get("titulo")),
                corpo.has("data"), texto(corpo.get("data")),
                corpo.has("conteudo"), texto(corpo.get("conteudo")),
                corpo.has("nota"), numero(corpo.get("nota")));
    }

    private static String texto(JsonNode no) {
        if (no == null || no.isNull()) {
            return null;
        }
        if (!no.isTextual()) {
            throw ApiException.jsonInvalido();
        }
        return no.textValue();
    }

    private static BigDecimal numero(JsonNode no) {
        if (no == null || no.isNull()) {
            return null;
        }
        if (!no.isNumber()) {
            throw ApiException.jsonInvalido();
        }
        return no.decimalValue();
    }
}
