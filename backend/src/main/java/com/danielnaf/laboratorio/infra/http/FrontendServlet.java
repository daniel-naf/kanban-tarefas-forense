package com.danielnaf.laboratorio.infra.http;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Serve o build do front (pasta {@code FRONTEND_DIR}) em {@code /}. Assim API e front saem do mesmo endereço,
 * sem CORS. Rotas do React como {@code /quadros/7} não existem como arquivo: devolvemos o {@code index.html}
 * e o React Router decide o que mostrar.
 */
public final class FrontendServlet extends HttpServlet {

    /** Os arquivos de {@code assets/} têm um hash no nome (ex.: {@code index-a1b2c3.js}): podem ficar em cache "para sempre". */
    static final String CACHE_LONGO = "public, max-age=31536000, immutable";
    /** O index.html muda a cada deploy e aponta para os assets novos: o navegador sempre confere. */
    static final String SEM_CACHE = "no-cache";

    private static final Map<String, String> TIPOS = Map.ofEntries(
            Map.entry("html", "text/html; charset=UTF-8"),
            Map.entry("js", "text/javascript; charset=UTF-8"),
            Map.entry("css", "text/css; charset=UTF-8"),
            Map.entry("json", "application/json"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("webp", "image/webp"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("txt", "text/plain; charset=UTF-8"));

    private final transient Path raiz;

    public FrontendServlet(Path raiz) {
        this.raiz = raiz.toAbsolutePath().normalize();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String caminho = Objects.requireNonNullElse(req.getServletPath(), "")
                + Objects.requireNonNullElse(req.getPathInfo(), "");
        Path alvo = resolver(caminho);
        if (alvo == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean ehAsset = caminho.startsWith("/assets/");
        resp.setHeader("Cache-Control", ehAsset ? CACHE_LONGO : SEM_CACHE);
        resp.setContentType(tipo(alvo));
        resp.setContentLengthLong(Files.size(alvo));
        if (!"HEAD".equals(req.getMethod())) {
            Files.copy(alvo, resp.getOutputStream());
        }
    }

    /**
     * Arquivo a entregar, ou {@code null} para 404. Um caminho que tenta sair da pasta ({@code /../.env})
     * é recusado. Caminho sem extensão que não existe é rota do React: vira index.html.
     */
    Path resolver(String caminho) {
        String relativo = caminho.startsWith("/") ? caminho.substring(1) : caminho;
        Path alvo = raiz.resolve(relativo).normalize();
        if (!alvo.startsWith(raiz)) {
            return null;
        }
        if (Files.isDirectory(alvo)) {
            alvo = alvo.resolve("index.html");
        }
        if (Files.isRegularFile(alvo)) {
            return alvo;
        }
        String ultimo = alvo.getFileName() == null ? "" : alvo.getFileName().toString();
        if (!ultimo.contains(".")) {
            Path indice = raiz.resolve("index.html");
            return Files.isRegularFile(indice) ? indice : null;
        }
        return null;
    }

    static String tipo(Path arquivo) {
        String nome = arquivo.getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        String extensao = ponto < 0 ? "" : nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
        return TIPOS.getOrDefault(extensao, "application/octet-stream");
    }
}
