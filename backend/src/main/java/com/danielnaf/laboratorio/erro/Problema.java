package com.danielnaf.laboratorio.erro;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Corpo de erro no formato RFC 9457, com a extensão {@code codigo} (e {@code erros} em validação). */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record Problema(String type, String title, int status, String codigo, String detail, List<ErroCampo> erros) {

    public static final String TIPO_CONTEUDO = "application/problem+json";

    public static Problema de(ApiException e) {
        return new Problema("about:blank", e.titulo(), e.status(), e.codigo(), e.getMessage(), e.erros());
    }
}
