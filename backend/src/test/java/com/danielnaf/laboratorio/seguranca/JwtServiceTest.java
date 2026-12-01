package com.danielnaf.laboratorio.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SEGREDO = "c2VncmVkby1kZS10ZXN0ZS1jb20tMzItYnl0ZXMtISE=";
    private static final String OUTRO_SEGREDO = "b3V0cm8tc2VncmVkby1jb20tMzItYnl0ZXMtYWJjZGU=";
    private static final Instant AGORA = Instant.parse("2026-11-30T12:00:00Z");

    private static JwtService em(Instant instante, String segredo) {
        return new JwtService(segredo, Duration.ofHours(8), Clock.fixed(instante, ZoneOffset.UTC));
    }

    @Test
    void tokenEmitidoEValidoEDevolveOUsuario() {
        JwtService jwt = em(AGORA, SEGREDO);

        JwtService.Token token = jwt.emitir(42);

        assertThat(token.expiraEm()).isEqualTo(AGORA.plus(Duration.ofHours(8)));
        assertThat(jwt.validar(token.valor())).contains(42L);
    }

    @Test
    void tokenExpiradoEhRecusado() {
        String token = em(AGORA, SEGREDO).emitir(42).valor();

        assertThat(em(AGORA.plus(Duration.ofHours(8)).plusSeconds(1), SEGREDO).validar(token)).isEmpty();
        assertThat(em(AGORA.plus(Duration.ofHours(7)), SEGREDO).validar(token)).contains(42L);
    }

    @Test
    void tokenAssinadoComOutroSegredoEhRecusado() {
        String token = em(AGORA, OUTRO_SEGREDO).emitir(42).valor();

        assertThat(em(AGORA, SEGREDO).validar(token)).isEmpty();
    }

    @Test
    void tokenAdulteradoEhRecusado() {
        String token = em(AGORA, SEGREDO).emitir(42).valor();
        String[] partes = token.split("\\.");
        // Troca o conteúdo (payload) mantendo a assinatura original.
        String outroPayload = em(AGORA, SEGREDO).emitir(1).valor().split("\\.")[1];

        assertThat(em(AGORA, SEGREDO).validar(partes[0] + "." + outroPayload + "." + partes[2])).isEmpty();
    }

    @Test
    void lixoEhRecusadoSemExcecao() {
        JwtService jwt = em(AGORA, SEGREDO);

        assertThat(jwt.validar("")).isEmpty();
        assertThat(jwt.validar("nao-e-um-jwt")).isEmpty();
        assertThat(jwt.validar("a.b.c")).isEmpty();
    }

    @Test
    void segredoCurtoOuInvalidoImpedeASubida() {
        assertThatThrownBy(() -> em(AGORA, "Y3VydG8=")) // "curto"
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> em(AGORA, "isto não é base64!"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Base64");
    }
}
