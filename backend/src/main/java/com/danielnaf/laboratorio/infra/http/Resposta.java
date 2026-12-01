package com.danielnaf.laboratorio.infra.http;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Problema;
import java.io.IOException;
import java.io.Writer;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resposta imutável devolvida pelos handlers; o ApiServlet a escreve no {@code HttpServletResponse}.
 * O corpo é um objeto serializado em JSON ou, para arquivos, uma {@link Escrita} chamada em streaming.
 */
public final class Resposta {

    /** Escreve o corpo direto na resposta, sem montá-lo inteiro na memória (ver ADR 003). */
    @FunctionalInterface
    public interface Escrita {
        void escrever(Writer saida) throws IOException;
    }

    private static final String JSON = "application/json";

    private final int status;
    private final Object corpo;
    private final String tipoConteudo;
    private final Map<String, String> cabecalhos;
    private final Escrita escrita;

    private Resposta(int status, Object corpo, String tipoConteudo, Map<String, String> cabecalhos, Escrita escrita) {
        this.status = status;
        this.corpo = corpo;
        this.tipoConteudo = tipoConteudo;
        this.cabecalhos = Map.copyOf(cabecalhos);
        this.escrita = escrita;
    }

    private Resposta(int status, Object corpo, String tipoConteudo, Map<String, String> cabecalhos) {
        this(status, corpo, tipoConteudo, cabecalhos, null);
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

    /** Arquivo para download, escrito em streaming. {@code nomeArquivo} só com caracteres ASCII seguros. */
    public static Resposta arquivo(String tipoConteudo, String nomeArquivo, Escrita escrita) {
        return new Resposta(200, null, tipoConteudo,
                Map.of("Content-Disposition", "attachment; filename=\"" + nomeArquivo + "\""), escrita);
    }

    public static Resposta problema(ApiException erro) {
        return new Resposta(erro.status(), Problema.de(erro), Problema.TIPO_CONTEUDO, Map.of());
    }

    public Resposta comCabecalho(String nome, String valor) {
        Map<String, String> novos = new LinkedHashMap<>(cabecalhos);
        novos.put(nome, valor);
        return new Resposta(status, corpo, tipoConteudo, novos, escrita);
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

    /** {@code null} quando o corpo é JSON (ou não há corpo). */
    public Escrita escrita() {
        return escrita;
    }
}
