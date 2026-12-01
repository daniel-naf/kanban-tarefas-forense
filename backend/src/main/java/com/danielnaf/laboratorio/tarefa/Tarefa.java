package com.danielnaf.laboratorio.tarefa;

import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Linha da tabela {@code tarefa}, incluindo a posição (que não é exposta na API). */
public record Tarefa(long id, long quadroId, long colunaId, String titulo, String descricao,
                     LocalDate prazo, Prioridade prioridade,
                     BigDecimal posicao, int versao, Instant criadoEm, Instant atualizadoEm) {

    public TarefaResposta resposta() {
        return new TarefaResposta(id, colunaId, titulo, descricao, prazo, prioridade, versao, criadoEm, atualizadoEm);
    }
}
