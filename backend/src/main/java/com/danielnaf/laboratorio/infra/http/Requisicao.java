package com.danielnaf.laboratorio.infra.http;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.Json;
import com.fasterxml.jackson.core.JacksonException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Visão da requisição para os handlers: parâmetros de caminho, query e corpo JSON. */
public final class Requisicao {

    /** Atributo da requisição com o id ({@code Long}) do usuário autenticado. */
    public static final String ATRIBUTO_USUARIO = "kanban.usuarioId";

    private final HttpServletRequest servlet;
    private final Map<String, String> parametros;
    private final Json json;

    public Requisicao(HttpServletRequest servlet, Map<String, String> parametros, Json json) {
        this.servlet = servlet;
        this.parametros = parametros;
        this.json = json;
    }

    public String parametro(String nome) {
        String valor = parametros.get(nome);
        if (valor == null) {
            throw new IllegalArgumentException("Rota não declara o parâmetro {" + nome + "}");
        }
        return valor;
    }

    /** Parâmetro de caminho como id positivo. Valor inválido responde {@code 404}, como um id inexistente. */
    public long id(String nome) {
        try {
            long id = Long.parseLong(parametro(nome));
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            // cai no 404 abaixo
        }
        throw ApiException.naoEncontrado();
    }

    public Optional<String> query(String nome) {
        return Optional.ofNullable(servlet.getParameter(nome)).map(String::strip).filter(s -> !s.isEmpty());
    }

    /** Lê o corpo JSON. Sem {@code application/json} → 415; JSON inválido ou vazio → 400. */
    public <T> T corpo(Class<T> tipo) throws IOException {
        String contentType = servlet.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/json")) {
            throw ApiException.tipoNaoSuportado();
        }
        try {
            T valor = json.ler(servlet.getInputStream(), tipo);
            if (valor == null) {
                throw ApiException.jsonInvalido();
            }
            return valor;
        } catch (JacksonException e) {
            throw ApiException.jsonInvalido();
        }
    }

    /**
     * Id do usuário autenticado, colocado como atributo da requisição por um filtro
     * ({@code FiltroUsuarioDev} hoje, {@code FiltroJwt} a partir da autenticação).
     */
    public long usuarioId() {
        if (servlet.getAttribute(ATRIBUTO_USUARIO) instanceof Long id) {
            return id;
        }
        throw ApiException.naoAutenticado();
    }

    public String metodo() {
        return servlet.getMethod();
    }

    public HttpServletRequest servlet() {
        return servlet;
    }
}
