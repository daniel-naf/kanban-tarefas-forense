package com.danielnaf.laboratorio.historico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.danielnaf.laboratorio.erro.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Partes puras do serviço: cursor e limite. A consulta em si é coberta pelo HistoricoIT. */
class HistoricoServiceTest {

    @Test
    void cursorEOIdEmBase64SemPreenchimento() {
        assertThat(HistoricoService.cursorPara(512)).isEqualTo("NTEy");
        assertThat(HistoricoService.lerCursor("NTEy")).isEqualTo(512);
    }

    @Test
    void cursorIdaEVolta() {
        for (long id : new long[] {1, 9, 10, 99_999, Long.MAX_VALUE}) {
            assertThat(HistoricoService.lerCursor(HistoricoService.cursorPara(id))).isEqualTo(id);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"!!", "abc", "MA", "LTE", "bGl4bw"})
    void cursorInvalidoE400(String cursor) {
        // "MA" = "0", "LTE" = "-1", "bGl4bw" = "lixo"
        assertThatThrownBy(() -> HistoricoService.lerCursor(cursor))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status()).isEqualTo(400);
                    assertThat(e.erros()).singleElement().satisfies(c -> assertThat(c.campo()).isEqualTo("cursor"));
                });
    }

    @Test
    void limiteDentroDaFaixa() {
        assertThat(HistoricoService.lerLimite("1")).isEqualTo(1);
        assertThat(HistoricoService.lerLimite("100")).isEqualTo(100);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101", "-5", "dez", "2.5"})
    void limiteForaDaFaixaE400(String limite) {
        assertThatThrownBy(() -> HistoricoService.lerLimite(limite))
                .isInstanceOfSatisfying(ApiException.class, e ->
                        assertThat(e.erros()).singleElement().satisfies(c -> assertThat(c.campo()).isEqualTo("limite")));
    }
}
