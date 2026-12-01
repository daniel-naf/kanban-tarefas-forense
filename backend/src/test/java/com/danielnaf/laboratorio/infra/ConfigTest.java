package com.danielnaf.laboratorio.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigTest {

    @Test
    void usaPadroesQuandoNadaFoiDefinido() {
        Config c = Config.de(Map.of());

        assertThat(c.porta()).isEqualTo(8080);
        assertThat(c.dbUrl()).isEqualTo("jdbc:postgresql://localhost:5432/kanban_forense");
        assertThat(c.dbUsuario()).isEqualTo("kanban");
    }

    @Test
    void valorEmBrancoContaComoAusente() {
        Config c = Config.de(Map.of("PORTA", "  ", "DB_USUARIO", ""));

        assertThat(c.porta()).isEqualTo(8080);
        assertThat(c.dbUsuario()).isEqualTo("kanban");
    }

    @Test
    void portaInvalidaFalhaComMensagemClara() {
        assertThatThrownBy(() -> Config.de(Map.of("PORTA", "oito")))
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
