package com.danielnaf.laboratorio.infra.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RoteadorTest {

    private final Handler a = req -> Resposta.semConteudo();
    private final Handler b = req -> Resposta.semConteudo();

    @Test
    void encontraRotaLiteral() {
        Roteador r = new Roteador().get("/quadros", a);

        assertThat(r.resolver("GET", "/quadros"))
                .isEqualTo(new Roteador.Encontrada(a, java.util.Map.of()));
    }

    @Test
    void extraiParametrosDeCaminho() {
        Roteador r = new Roteador().get("/quadros/{id}/historico", a);

        var resultado = (Roteador.Encontrada) r.resolver("GET", "/quadros/42/historico");

        assertThat(resultado.parametros()).containsExactlyEntriesOf(java.util.Map.of("id", "42"));
    }

    @Test
    void ignoraBarraNoFim() {
        Roteador r = new Roteador().get("/quadros/{id}", a);

        assertThat(r.resolver("GET", "/quadros/7/")).isInstanceOf(Roteador.Encontrada.class);
    }

    @Test
    void caminhoDesconhecidoNaoEncontrado() {
        Roteador r = new Roteador().get("/quadros", a);

        assertThat(r.resolver("GET", "/tarefas")).isInstanceOf(Roteador.NaoEncontrada.class);
        assertThat(r.resolver("GET", "/quadros/1/extra")).isInstanceOf(Roteador.NaoEncontrada.class);
        assertThat(r.resolver("GET", null)).isInstanceOf(Roteador.NaoEncontrada.class);
    }

    @Test
    void metodoErradoListaOsPermitidos() {
        Roteador r = new Roteador().get("/quadros/{id}", a).put("/quadros/{id}", a).delete("/quadros/{id}", a);

        assertThat(r.resolver("PATCH", "/quadros/1"))
                .isEqualTo(new Roteador.MetodoNaoPermitido(java.util.Set.of("DELETE", "GET", "PUT")));
    }

    @Test
    void permitidosSaemSempreEmOrdemAlfabetica() {
        Roteador r = new Roteador().put("/x", a).get("/x", a).delete("/x", a).patch("/x", a);

        for (int i = 0; i < 20; i++) {
            var resultado = (Roteador.MetodoNaoPermitido) r.resolver("POST", "/x");
            assertThat(resultado.permitidos()).containsExactly("DELETE", "GET", "PATCH", "PUT");
        }
    }

    @Test
    void literalVenceParametro() {
        Roteador r = new Roteador().get("/quadros/{id}", a).get("/quadros/exportar", b);

        assertThat(((Roteador.Encontrada) r.resolver("GET", "/quadros/exportar")).handler()).isSameAs(b);
        assertThat(((Roteador.Encontrada) r.resolver("GET", "/quadros/3")).handler()).isSameAs(a);
    }

    @Test
    void segmentoComPontoELiteral() {
        Roteador r = new Roteador().get("/quadros/{id}/exportar.csv", a);

        assertThat(r.resolver("GET", "/quadros/1/exportar.csv")).isInstanceOf(Roteador.Encontrada.class);
        assertThat(r.resolver("GET", "/quadros/1/exportar")).isInstanceOf(Roteador.NaoEncontrada.class);
    }

    @Test
    void rejeitaRotaDuplicadaMesmoComOutroNomeDeParametro() {
        Roteador r = new Roteador().get("/quadros/{id}", a);

        assertThatThrownBy(() -> r.get("/quadros/{quadroId}", b))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicada");
    }

    @Test
    void mesmoPadraoComMetodosDiferentesEPermitido() {
        Roteador r = new Roteador().get("/quadros", a).post("/quadros", b);

        assertThat(((Roteador.Encontrada) r.resolver("POST", "/quadros")).handler()).isSameAs(b);
    }

    @Test
    void rejeitaPadraoInvalido() {
        Roteador r = new Roteador();

        assertThatThrownBy(() -> r.get("quadros", a)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> r.get("/quadros/{}", a)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> r.get("/a/{id}/b/{id}", a)).isInstanceOf(IllegalArgumentException.class);
    }
}
