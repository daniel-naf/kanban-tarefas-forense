package com.danielnaf.laboratorio.erro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ValidacaoTest {

    @Test
    void textoValidoVoltaAparado() {
        Validacao v = new Validacao();

        assertThat(v.texto("titulo", "  Estudos  ", 1, 100)).isEqualTo("Estudos");
        assertThatCode(v::validar).doesNotThrowAnyException();
    }

    @Test
    void textoNuloOuSoEspacosEObrigatorio() {
        Validacao v = new Validacao();
        v.texto("titulo", null, 1, 100);
        v.texto("nome", "   ", 1, 50);

        assertThatThrownBy(v::validar)
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status()).isEqualTo(400);
                    assertThat(e.codigo()).isEqualTo("VALIDACAO");
                    assertThat(e.erros()).containsExactly(
                            new ErroCampo("titulo", "é obrigatório"),
                            new ErroCampo("nome", "é obrigatório"));
                });
    }

    @Test
    void tamanhoContaCaracteresENaoBytes() {
        Validacao v = new Validacao();
        v.texto("titulo", "á".repeat(100), 1, 100);
        v.texto("emoji", "🔬".repeat(10), 1, 10);

        assertThatCode(v::validar).doesNotThrowAnyException();
    }

    @Test
    void textoAcimaDoLimite() {
        Validacao v = new Validacao();
        v.texto("titulo", "a".repeat(101), 1, 100);

        assertThatThrownBy(v::validar).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.erros()).containsExactly(
                        new ErroCampo("titulo", "deve ter no máximo 100 caracteres")));
    }

    @Test
    void textoAbaixoDoMinimo() {
        Validacao v = new Validacao();
        v.texto("senha", "curta", 8, 72);

        assertThatThrownBy(v::validar).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.erros()).containsExactly(
                        new ErroCampo("senha", "deve ter entre 8 e 72 caracteres")));
    }

    @Test
    void opcionalVazioViraNulo() {
        Validacao v = new Validacao();

        assertThat(v.textoOpcional("descricao", "  ", 5000)).isNull();
        assertThat(v.textoOpcional("descricao", null, 5000)).isNull();
        assertThat(v.textoOpcional("descricao", " x ", 5000)).isEqualTo("x");
        assertThatCode(v::validar).doesNotThrowAnyException();
    }

    @Test
    void obrigatorioAusente() {
        Validacao v = new Validacao();
        v.obrigatorio("versao", null);

        assertThatThrownBy(v::validar).isInstanceOf(ApiException.class);
    }
}
