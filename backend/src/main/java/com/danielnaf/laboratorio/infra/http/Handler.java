package com.danielnaf.laboratorio.infra.http;

/** Trata uma rota. Lança {@code ApiException} para erros esperados. */
@FunctionalInterface
public interface Handler {
    Resposta tratar(Requisicao requisicao) throws Exception;
}
