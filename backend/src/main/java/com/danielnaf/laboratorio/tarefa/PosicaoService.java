package com.danielnaf.laboratorio.tarefa;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Regra de posição com espaçamento (ADR 001). Lógica pura, sem banco.
 * A escala acompanha a coluna {@code numeric(20,10)}.
 */
public final class PosicaoService {

    public static final BigDecimal ESPACO = BigDecimal.valueOf(1000);
    /** Abaixo deste intervalo entre vizinhos, a coluna precisa ser reindexada. */
    public static final BigDecimal LIMITE = new BigDecimal("0.000001");
    static final int ESCALA = 10;

    private static final BigDecimal DOIS = BigDecimal.valueOf(2);

    /**
     * Posição para ficar entre {@code anterior} e {@code proximo} ({@code null} = ponta da coluna).
     *
     * @return vazio quando não há espaço entre os vizinhos e a coluna deve ser reindexada.
     * @throws IllegalArgumentException se {@code anterior >= proximo}.
     */
    public Optional<BigDecimal> entre(BigDecimal anterior, BigDecimal proximo) {
        if (anterior == null && proximo == null) {
            return Optional.of(ESPACO);
        }
        if (proximo == null) {
            return Optional.of(anterior.add(ESPACO));
        }
        if (anterior == null) {
            return Optional.of(proximo.subtract(ESPACO));
        }
        if (anterior.compareTo(proximo) >= 0) {
            throw new IllegalArgumentException("anterior (" + anterior + ") deve ser menor que proximo (" + proximo + ")");
        }
        if (proximo.subtract(anterior).compareTo(LIMITE) < 0) {
            return Optional.empty();
        }
        return Optional.of(anterior.add(proximo).divide(DOIS, ESCALA, RoundingMode.HALF_UP));
    }

    /** Novas posições para {@code quantidade} tarefas, na ordem atual: ESPACO, 2×ESPACO, ... */
    public List<BigDecimal> reindexar(int quantidade) {
        List<BigDecimal> posicoes = new ArrayList<>(quantidade);
        for (int i = 1; i <= quantidade; i++) {
            posicoes.add(ESPACO.multiply(BigDecimal.valueOf(i)));
        }
        return posicoes;
    }
}
