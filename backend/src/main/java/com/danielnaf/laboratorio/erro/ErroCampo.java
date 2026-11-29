package com.danielnaf.laboratorio.erro;

/** Item de {@code erros} numa resposta {@code 400 VALIDACAO}. */
public record ErroCampo(String campo, String mensagem) {
}
