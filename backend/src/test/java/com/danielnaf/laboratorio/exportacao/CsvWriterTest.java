package com.danielnaf.laboratorio.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvWriterTest {

    @Test
    void campoSimplesSaiComoEsta() {
        assertThat(CsvWriter.campo("Ler sobre Servlet", ';')).isEqualTo("Ler sobre Servlet");
        assertThat(CsvWriter.campo("acentuação ç", ';')).isEqualTo("acentuação ç");
    }

    @Test
    void nuloEVazioViramCampoVazio() {
        assertThat(CsvWriter.campo(null, ';')).isEmpty();
        assertThat(CsvWriter.campo("", ';')).isEmpty();
    }

    @Test
    void separadorAspasEQuebraDeLinhaVaoEntreAspas() {
        assertThat(CsvWriter.campo("a;b", ';')).isEqualTo("\"a;b\"");
        assertThat(CsvWriter.campo("disse \"oi\"", ';')).isEqualTo("\"disse \"\"oi\"\"\"");
        assertThat(CsvWriter.campo("linha 1\nlinha 2", ';')).isEqualTo("\"linha 1\nlinha 2\"");
        assertThat(CsvWriter.campo("a\r\nb", ';')).isEqualTo("\"a\r\nb\"");
    }

    @Test
    void soOSeparadorEscolhidoExigeAspas() {
        assertThat(CsvWriter.campo("a,b", ';')).isEqualTo("a,b");
        assertThat(CsvWriter.campo("a,b", ',')).isEqualTo("\"a,b\"");
        assertThat(CsvWriter.campo("a;b", ',')).isEqualTo("a;b");
    }

    @ParameterizedTest
    @ValueSource(strings = {"=SOMA(A1)", "+1", "-1", "@cmd", "\tx"})
    void inicioDeFormulaGanhaApostrofo(String valor) {
        assertThat(CsvWriter.campo(valor, ';')).isEqualTo("'" + valor);
    }

    @Test
    void protecaoDeFormulaVemAntesDasAspas() {
        assertThat(CsvWriter.campo("=1;2", ';')).isEqualTo("\"'=1;2\"");
        assertThat(CsvWriter.campo("\r\n=x", ';')).isEqualTo("\"'\r\n=x\"");
    }

    @Test
    void sinalNoMeioNaoEFormula() {
        assertThat(CsvWriter.campo("a=b", ';')).isEqualTo("a=b");
        assertThat(CsvWriter.campo("2026-12-01", ';')).isEqualTo("2026-12-01");
    }

    @Test
    void escreveLinhasComCrlfEBom() throws Exception {
        StringWriter saida = new StringWriter();
        CsvWriter csv = new CsvWriter(saida, ';');
        csv.bom();
        csv.linha("id", "titulo");
        csv.linha("1", null);
        csv.linha("2", "x;y");

        assertThat(saida.toString()).isEqualTo("﻿id;titulo\r\n1;\r\n2;\"x;y\"\r\n");
    }
}
