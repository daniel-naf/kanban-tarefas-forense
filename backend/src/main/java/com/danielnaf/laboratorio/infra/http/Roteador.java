package com.danielnaf.laboratorio.infra.http;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tabela de rotas: método + padrão de caminho ({@code /quadros/{id}/colunas}) → handler.
 * Caminhos são relativos a {@code /api}. Uma barra no fim é ignorada. Quando dois padrões
 * casam com o mesmo caminho, vence o que tem mais segmentos literais.
 */
public final class Roteador {

    public sealed interface Resultado permits Encontrada, NaoEncontrada, MetodoNaoPermitido {
    }

    public record Encontrada(Handler handler, Map<String, String> parametros) implements Resultado {
    }

    public record NaoEncontrada() implements Resultado {
    }

    /** {@code permitidos} vem em ordem alfabética, para o header {@code Allow} ser sempre o mesmo. */
    public record MetodoNaoPermitido(Set<String> permitidos) implements Resultado {
    }

    private record Rota(String metodo, String padrao, String[] segmentos, Handler handler) {

        /** Padrão sem os nomes dos parâmetros: {@code /quadros/{id}} e {@code /quadros/{x}} são a mesma rota. */
        String forma() {
            return String.join("/", Arrays.stream(segmentos).map(s -> ehParametro(s) ? "{}" : s).toList());
        }

        int literais() {
            return (int) Arrays.stream(segmentos).filter(s -> !ehParametro(s)).count();
        }

        Map<String, String> casar(String[] partes) {
            if (partes.length != segmentos.length) {
                return null;
            }
            Map<String, String> parametros = new HashMap<>();
            for (int i = 0; i < partes.length; i++) {
                String s = segmentos[i];
                if (ehParametro(s)) {
                    parametros.put(s.substring(1, s.length() - 1), partes[i]);
                } else if (!s.equals(partes[i])) {
                    return null;
                }
            }
            return parametros;
        }
    }

    private final List<Rota> rotas = new ArrayList<>();

    public Roteador get(String padrao, Handler handler) {
        return adicionar("GET", padrao, handler);
    }

    public Roteador post(String padrao, Handler handler) {
        return adicionar("POST", padrao, handler);
    }

    public Roteador put(String padrao, Handler handler) {
        return adicionar("PUT", padrao, handler);
    }

    public Roteador patch(String padrao, Handler handler) {
        return adicionar("PATCH", padrao, handler);
    }

    public Roteador delete(String padrao, Handler handler) {
        return adicionar("DELETE", padrao, handler);
    }

    public Roteador adicionar(String metodo, String padrao, Handler handler) {
        if (padrao == null || !padrao.startsWith("/")) {
            throw new IllegalArgumentException("Padrão deve começar com '/': " + padrao);
        }
        String[] segmentos = dividir(padrao);
        Set<String> nomes = new TreeSet<>();
        for (String s : segmentos) {
            if (ehParametro(s) && (s.length() == 2 || !nomes.add(s))) {
                throw new IllegalArgumentException("Parâmetro vazio ou repetido em " + padrao);
            }
        }
        Rota nova = new Rota(metodo, padrao, segmentos, handler);
        for (Rota r : rotas) {
            if (r.metodo().equals(metodo) && r.forma().equals(nova.forma())) {
                throw new IllegalArgumentException(
                        "Rota duplicada: " + metodo + " " + padrao + " (já existe " + r.padrao() + ")");
            }
        }
        rotas.add(nova);
        return this;
    }

    public Resultado resolver(String metodo, String caminho) {
        String[] partes = dividir(caminho == null ? "/" : caminho);
        Rota melhor = null;
        Map<String, String> parametrosMelhor = null;
        TreeSet<String> permitidos = new TreeSet<>();
        for (Rota rota : rotas) {
            Map<String, String> parametros = rota.casar(partes);
            if (parametros == null) {
                continue;
            }
            permitidos.add(rota.metodo());
            if (rota.metodo().equals(metodo) && (melhor == null || rota.literais() > melhor.literais())) {
                melhor = rota;
                parametrosMelhor = parametros;
            }
        }
        if (melhor != null) {
            return new Encontrada(melhor.handler(), Map.copyOf(parametrosMelhor));
        }
        return permitidos.isEmpty() ? new NaoEncontrada() : new MetodoNaoPermitido(Collections.unmodifiableSortedSet(permitidos));
    }

    private static String[] dividir(String caminho) {
        return Arrays.stream(caminho.split("/")).filter(s -> !s.isEmpty()).toArray(String[]::new);
    }

    private static boolean ehParametro(String segmento) {
        return segmento.startsWith("{") && segmento.endsWith("}");
    }
}
