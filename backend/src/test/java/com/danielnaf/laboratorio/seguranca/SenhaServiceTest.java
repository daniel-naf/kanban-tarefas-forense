package com.danielnaf.laboratorio.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SenhaServiceTest {

    private final SenhaService senhas = new SenhaService(4);

    @Test
    void hashConfereComASenhaCertaESoComEla() {
        String hash = senhas.gerarHash("lâmina-42");

        assertThat(hash).startsWith("$2a$04$").doesNotContain("lâmina-42");
        assertThat(senhas.confere("lâmina-42", hash)).isTrue();
        assertThat(senhas.confere("lamina-42", hash)).isFalse();
    }

    @Test
    void mesmaSenhaGeraHashesDiferentes() {
        // O BCrypt sorteia um "sal" a cada hash: dois usuários com a mesma senha não têm o mesmo hash.
        assertThat(senhas.gerarHash("segredo123")).isNotEqualTo(senhas.gerarHash("segredo123"));
    }

    @Test
    void hashMalformadoNuncaConfere() {
        assertThat(senhas.confere("qualquer", "!")).isFalse();
        assertThat(senhas.confere("qualquer", "")).isFalse();
    }
}
