package com.danielnaf.laboratorio.exportacao;

import java.io.IOException;
import java.io.Writer;

/**
 * Escreve linhas CSV no estilo RFC 4180 (ver ADR 003): campo com separador, aspas ou quebra de linha
 * vai entre aspas, aspas internas são duplicadas e as linhas terminam em {@code \r\n}.
 * Não guarda nada em memória: cada linha vai direto para o {@link Writer}.
 */
public final class CsvWriter {

    /** Marca de ordem de bytes: faz o Excel reconhecer o arquivo como UTF-8 e exibir acentos. */
    static final char BOM = '﻿';

    private final Writer saida;
    private final char separador;

    public CsvWriter(Writer saida, char separador) {
        this.saida = saida;
        this.separador = separador;
    }

    public void bom() throws IOException {
        saida.write(BOM);
    }

    /** {@code null} vira campo vazio. */
    public void linha(String... campos) throws IOException {
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                saida.write(separador);
            }
            saida.write(campo(campos[i], separador));
        }
        saida.write("\r\n");
    }

    static String campo(String valor, char separador) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        String seguro = protegerFormula(valor);
        boolean precisaAspas = seguro.indexOf(separador) >= 0 || seguro.indexOf('"') >= 0
                || seguro.indexOf('\r') >= 0 || seguro.indexOf('\n') >= 0;
        return precisaAspas ? '"' + seguro.replace("\"", "\"\"") + '"' : seguro;
    }

    /**
     * Excel e similares executam como fórmula um campo que começa com {@code = + - @}, tab ou {@code \r}
     * ("CSV injection", OWASP). Um apóstrofo na frente faz a planilha tratar o valor como texto.
     */
    static String protegerFormula(String valor) {
        char primeiro = valor.charAt(0);
        boolean perigoso = primeiro == '=' || primeiro == '+' || primeiro == '-' || primeiro == '@'
                || primeiro == '\t' || primeiro == '\r';
        return perigoso ? "'" + valor : valor;
    }
}
