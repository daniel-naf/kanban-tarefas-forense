package com.danielnaf.laboratorio.tarefa;

/** Prioridade da tarefa, da menor para a maior. Precisa bater com o CHECK {@code ck_tarefa_prioridade}. */
public enum Prioridade {
    BAIXA("Baixa"),
    MEDIA("Média"),
    ALTA("Alta"),
    URGENTE("Urgente");

    private final String rotulo;

    Prioridade(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para pessoas (no CSV, por exemplo); a API usa o {@code name()}. */
    public String rotulo() {
        return rotulo;
    }
}
