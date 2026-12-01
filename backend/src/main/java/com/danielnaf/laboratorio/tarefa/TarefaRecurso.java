package com.danielnaf.laboratorio.tarefa;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.http.Requisicao;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.tarefa.dto.EdicaoTarefa;
import com.danielnaf.laboratorio.tarefa.dto.MoverTarefa;
import com.danielnaf.laboratorio.tarefa.dto.TarefaNova;
import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;

/** Rotas HTTP de tarefas (ver docs/api.md). */
public final class TarefaRecurso {

    private final TarefaService service;

    public TarefaRecurso(TarefaService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.post("/quadros/{id}/tarefas", req -> {
                    TarefaResposta t = service.criar(req.usuarioId(), req.id("id"), req.corpo(TarefaNova.class));
                    return Resposta.criado("/api/tarefas/" + t.id(), t);
                })
                .patch("/tarefas/{id}", req -> Resposta.ok(service.editar(req.usuarioId(), req.id("id"), edicao(req))))
                .post("/tarefas/{id}/mover", req -> Resposta.ok(
                        service.mover(req.usuarioId(), req.id("id"), req.corpo(MoverTarefa.class))))
                .delete("/tarefas/{id}", req -> {
                    service.excluir(req.usuarioId(), req.id("id"), versaoDaQuery(req));
                    return Resposta.semConteudo();
                });
    }

    /** Lê o PATCH como árvore para distinguir campo ausente de campo com {@code null}. */
    private static EdicaoTarefa edicao(Requisicao req) throws IOException {
        JsonNode corpo = req.corpo(JsonNode.class);
        if (!corpo.isObject()) {
            throw ApiException.jsonInvalido();
        }
        return new EdicaoTarefa(
                corpo.has("titulo"), texto(corpo.get("titulo")),
                corpo.has("descricao"), texto(corpo.get("descricao")),
                corpo.has("prazo"), texto(corpo.get("prazo")),
                corpo.has("prioridade"), texto(corpo.get("prioridade")),
                inteiro(corpo.get("versao")));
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

    private static Integer inteiro(JsonNode no) {
        if (no == null || no.isNull()) {
            return null;
        }
        if (!no.canConvertToInt() || !no.isIntegralNumber()) {
            throw ApiException.jsonInvalido();
        }
        return no.intValue();
    }

    private static Integer versaoDaQuery(Requisicao req) {
        return req.query("versao").map(v -> {
            try {
                return Integer.valueOf(v);
            } catch (NumberFormatException e) {
                throw ApiException.validacao("versao", "deve ser um número inteiro");
            }
        }).orElse(null);
    }
}
