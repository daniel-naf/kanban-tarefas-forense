package com.danielnaf.laboratorio.infra.http;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.infra.Json;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Front-controller mapeado em {@code /api/*}: resolve a rota, chama o handler e converte
 * qualquer erro em {@code application/problem+json}. Ver ADR 004.
 */
public final class ApiServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(ApiServlet.class);

    private final transient Roteador roteador;
    private final transient Json json;

    public ApiServlet(Roteador roteador, Json json) {
        this.roteador = roteador;
        this.json = json;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String metodo = req.getMethod();
        String caminho = Objects.requireNonNullElse(req.getPathInfo(), "/");
        Resposta resposta;
        try {
            resposta = switch (roteador.resolver(metodo, caminho)) {
                case Roteador.Encontrada e -> e.handler().tratar(new Requisicao(req, e.parametros(), json));
                case Roteador.MetodoNaoPermitido m -> Resposta.problema(ApiException.metodoNaoPermitido())
                        .comCabecalho("Allow", String.join(", ", m.permitidos()));
                case Roteador.NaoEncontrada n -> Resposta.problema(ApiException.rotaInexistente());
            };
        } catch (ApiException e) {
            resposta = Resposta.problema(e);
        } catch (Exception e) {
            log.error("Erro inesperado em {} {}", metodo, caminho, e);
            resposta = Resposta.problema(ApiException.erroInterno());
        }
        if (resposta.escrita() != null) {
            escreverEmStreaming(resposta, resp, metodo, caminho);
        } else {
            escrever(resposta, resp);
        }
    }

    /**
     * Arquivos: os headers vão antes da primeira escrita. Se a escrita falhar antes de algo ser enviado,
     * ainda dá para trocar por um problem+json; depois disso, o erro só pode ir para o log (ADR 003).
     */
    private void escreverEmStreaming(Resposta resposta, HttpServletResponse resp, String metodo, String caminho)
            throws IOException {
        cabecalhos(resposta, resp);
        resp.setContentType(resposta.tipoConteudo());
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
        try {
            resposta.escrita().escrever(resp.getWriter());
        } catch (RuntimeException | IOException e) {
            if (resp.isCommitted()) {
                log.error("Falha no meio do download de {} {}; o arquivo saiu incompleto", metodo, caminho, e);
                return;
            }
            log.error("Falha ao gerar o arquivo de {} {}", metodo, caminho, e);
            resp.reset();
            escrever(Resposta.problema(e instanceof ApiException api ? api : ApiException.erroInterno()), resp);
        }
    }

    private void escrever(Resposta resposta, HttpServletResponse resp) throws IOException {
        cabecalhos(resposta, resp);
        if (resposta.corpo() != null) {
            resp.setContentType(resposta.tipoConteudo());
            resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
            json.escrever(resp.getOutputStream(), resposta.corpo());
        }
    }

    private static void cabecalhos(Resposta resposta, HttpServletResponse resp) {
        resp.setStatus(resposta.status());
        resposta.cabecalhos().forEach(resp::setHeader);
        resp.setHeader("Cache-Control", "no-store");
    }
}
