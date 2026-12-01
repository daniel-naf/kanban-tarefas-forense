package com.danielnaf.laboratorio.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigTest {

    private static final String SEGREDO = "c2VncmVkby1kZS10ZXN0ZS1jb20tMzItYnl0ZXMtISE=";

    @Test
    void usaPadroesQuandoSoOSegredoFoiDefinido() {
        Config c = Config.de(Map.of("JWT_SEGREDO", SEGREDO));

        assertThat(c.porta()).isEqualTo(8080);
        assertThat(c.dbUrl()).isEqualTo("jdbc:postgresql://localhost:5432/kanban_forense");
        assertThat(c.dbUsuario()).isEqualTo("kanban");
        assertThat(c.jwtSegredo()).isEqualTo(SEGREDO);
        assertThat(c.jwtValidade()).isEqualTo(Duration.ofHours(8));
    }

    @Test
    void naoSobeSemSegredoDoJwt() {
        assertThatThrownBy(() -> Config.de(Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SEGREDO");
        assertThatThrownBy(() -> Config.de(Map.of("JWT_SEGREDO", "  ")))
                .hasMessageContaining("JWT_SEGREDO");
    }

    @Test
    void valorEmBrancoContaComoAusente() {
        Config c = Config.de(Map.of("PORTA", "  ", "DB_USUARIO", "", "JWT_SEGREDO", SEGREDO));

        assertThat(c.porta()).isEqualTo(8080);
        assertThat(c.dbUsuario()).isEqualTo("kanban");
    }

    @Test
    void validadeDoTokenConfiguravel() {
        Config c = Config.de(Map.of("JWT_SEGREDO", SEGREDO, "JWT_EXPIRACAO_MINUTOS", "30"));

        assertThat(c.jwtValidade()).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void portaInvalidaFalhaComMensagemClara() {
        assertThatThrownBy(() -> Config.de(Map.of("PORTA", "oito", "JWT_SEGREDO", SEGREDO)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PORTA");
    }

    @Test
    void lerEnvIgnoraComentariosEAspas() {
        Map<String, String> v = Config.lerEnv(List.of(
                "# comentário",
                "",
                "PORTA=9090",
                "DB_SENHA=\"com espaço\"",
                "JWT_SEGREDO='abc=def'",
                "linha sem igual",
                "=sem chave"));

        assertThat(v).containsExactlyInAnyOrderEntriesOf(Map.of(
                "PORTA", "9090",
                "DB_SENHA", "com espaço",
                "JWT_SEGREDO", "abc=def"));
    }
}
