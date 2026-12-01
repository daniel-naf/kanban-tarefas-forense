package com.danielnaf.laboratorio.quadro.dto;

import com.danielnaf.laboratorio.tarefa.dto.TarefaResposta;
import java.util.List;

public record ColunaDetalhe(long id, String nome, List<TarefaResposta> tarefas) {
}
