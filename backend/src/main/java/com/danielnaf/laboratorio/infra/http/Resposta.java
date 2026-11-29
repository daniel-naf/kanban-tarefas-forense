package com.danielnaf.laboratorio.infra.http;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Problema;
import java.util.LinkedHashMap;
import java.util.Map;

/** Resposta imutável devolvida pelos handlers; o ApiServlet a escreve no {@code HttpServletResponse}. */
public final class Resposta {

    private static final String JSON = "application/json";

    private final int status;
    private final Object corpo;
    private final String tipoConteudo;
    private final Map<String, String> cabecalhos;

    private Resposta(int status, Object corpo, String tipoConteudo, Map<String, String> cabecalhos) {
        this.status = status;
        this.corpo = corpo;
        this.tipoConteudo = tipoConteudo;
        this.cabecalhos = Map.copyOf(cabecalhos);
    }

    public static Resposta ok(Object corpo) {
        return new Resposta(200, corpo, JSON, Map.of());
    }

    public static Resposta criado(String location, Object corpo) {
        return new Resposta(201, corpo, JSON, Map.of("Location", location));
    }

    public static Resposta semConteudo() {
        return new Resposta(204, null, null, Map.of());
    }

    public static Resposta problema(ApiException erro) {
        return new Resposta(erro.status(), Problema.de(erro), Problema.TIPO_CONTEUDO, Map.of());
    }

    public Resposta comCabecalho(String nome, String valor) {
        Map<String, String> novos = new LinkedHashMap<>(cabecalhos);
        novos.put(nome, valor);
        return new Resposta(status, corpo, tipoConteudo, novos);
    }

    public int status() {
        return status;
    }

    public Object corpo() {
        return corpo;
    }

    public String tipoConteudo() {
        return tipoConteudo;
    }

    public Map<String, String> cabecalhos() {
        return cabecalhos;
    }
}
