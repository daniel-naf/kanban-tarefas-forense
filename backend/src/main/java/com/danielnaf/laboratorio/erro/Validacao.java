package com.danielnaf.laboratorio.erro;

import java.util.ArrayList;
import java.util.List;

/**
 * Acumula erros de campo e lança um único {@code 400 VALIDACAO} com todos eles.
 * Textos passam por {@code strip()}; o tamanho é contado em caracteres, como no {@code varchar} do PostgreSQL.
 */
public final class Validacao {

    private final List<ErroCampo> erros = new ArrayList<>();

    /** Texto obrigatório entre {@code min} e {@code max} caracteres. Devolve o valor já aparado. */
    public String texto(String campo, String valor, int min, int max) {
        String aparado = valor == null ? "" : valor.strip();
        if (aparado.isEmpty()) {
            erro(campo, "é obrigatório");
        } else {
            verificarTamanho(campo, aparado, min, max);
        }
        return aparado;
    }

    /** Texto opcional de até {@code max} caracteres. Vazio ou só espaços vira {@code null}. */
    public String textoOpcional(String campo, String valor, int max) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String aparado = valor.strip();
        verificarTamanho(campo, aparado, 1, max);
        return aparado;
    }

    /** Valor que precisa estar presente (ids e versões no corpo). */
    public <T> T obrigatorio(String campo, T valor) {
        if (valor == null) {
            erro(campo, "é obrigatório");
        }
        return valor;
    }

    public void erro(String campo, String mensagem) {
        erros.add(new ErroCampo(campo, mensagem));
    }

    /** @throws ApiException {@code 400 VALIDACAO} se algum erro foi registrado. */
    public void validar() {
        if (!erros.isEmpty()) {
            throw ApiException.validacao(erros);
        }
    }

    private void verificarTamanho(String campo, String valor, int min, int max) {
        int tamanho = valor.codePointCount(0, valor.length());
        if (tamanho < min || tamanho > max) {
            erro(campo, min == 1
                    ? "deve ter no máximo " + max + " caracteres"
                    : "deve ter entre " + min + " e " + max + " caracteres");
        }
    }
}
