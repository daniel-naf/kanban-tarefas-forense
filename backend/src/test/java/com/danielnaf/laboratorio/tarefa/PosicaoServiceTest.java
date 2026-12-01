package com.danielnaf.laboratorio.tarefa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PosicaoServiceTest {

    private final PosicaoService posicoes = new PosicaoService();

    private static BigDecimal d(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    void colunaVaziaRecebeOEspaco() {
        assertThat(posicoes.entre(null, null)).contains(d("1000"));
    }

    @Test
    void noFimSomaOEspacoAoUltimo() {
        assertThat(posicoes.entre(d("3000"), null)).contains(d("4000"));
    }

    @Test
    void noInicioSubtraiOEspacoDoPrimeiroMesmoFicandoNegativo() {
        assertThat(posicoes.entre(null, d("1000"))).contains(d("0"));
        assertThat(posicoes.entre(null, d("0"))).contains(d("-1000"));
    }

    @Test
    void entreDoisUsaAMedia() {
        assertThat(posicoes.entre(d("1000"), d("2000"))).hasValueSatisfying(
                p -> assertThat(p).isEqualByComparingTo("1500"));
    }

    @Test
    void mediaFicaEstritamenteEntreOsVizinhosMesmoComArredondamento() {
        BigDecimal a = d("1000.0000001234");
        BigDecimal b = d("1000.0000011235");

        BigDecimal p = posicoes.entre(a, b).orElseThrow();

        assertThat(p.scale()).isLessThanOrEqualTo(PosicaoService.ESCALA);
        assertThat(p).isGreaterThan(a).isLessThan(b);
    }

    @Test
    void semEspacoPedeReindexacao() {
        assertThat(posicoes.entre(d("1000"), d("1000.0000009"))).isEmpty();
    }

    @Test
    void cerca30InsercoesNoMesmoPontoAntesDeReindexar() {
        BigDecimal anterior = d("1000");
        BigDecimal proximo = d("2000");
        int insercoes = 0;
        while (true) {
            var p = posicoes.entre(anterior, proximo);
            if (p.isEmpty()) {
                break;
            }
            proximo = p.get();
            insercoes++;
        }

        assertThat(insercoes).isBetween(28, 31);
    }

    @Test
    void vizinhosForaDeOrdemSaoErro() {
        assertThatThrownBy(() -> posicoes.entre(d("2000"), d("1000"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> posicoes.entre(d("1000"), d("1000"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reindexarDistribuiComEspacamento() {
        assertThat(posicoes.reindexar(3)).containsExactly(d("1000"), d("2000"), d("3000"));
        assertThat(posicoes.reindexar(0)).isEmpty();
    }
}
