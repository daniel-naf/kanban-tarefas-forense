package com.danielnaf.laboratorio.infra.http;

import com.danielnaf.laboratorio.infra.Json;
import jakarta.servlet.Filter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tomcat embutido com o {@link ApiServlet} em {@code /api/*} e, se houver {@code frontendDir}, o
 * {@link FrontendServlet} em {@code /}. O {@link FiltroSeguranca} vale para tudo. Porta 0 escolhe uma porta
 * livre (testes).
 */
public final class Servidor implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(Servidor.class);

    private final Tomcat tomcat;

    private Servidor(Tomcat tomcat) {
        this.tomcat = tomcat;
    }

    /**
     * @param frontendDir pasta do build do front; {@code null} = só a API
     * @param filtros     aplicados em {@code /api/*}, na ordem recebida, antes do ApiServlet
     */
    public static Servidor iniciar(int porta, Roteador roteador, Json json, String frontendDir, Filter... filtros) {
        try {
            Path base = Files.createTempDirectory("kanban-tomcat");
            Tomcat tomcat = new Tomcat();
            tomcat.setBaseDir(base.toString());
            tomcat.setPort(porta);
            tomcat.getConnector();

            Context contexto = tomcat.addContext("", base.toAbsolutePath().toString());
            adicionarFiltro(contexto, "seguranca", new FiltroSeguranca(), "/*");
            for (int i = 0; i < filtros.length; i++) {
                adicionarFiltro(contexto, "filtro-" + i + "-" + filtros[i].getClass().getSimpleName(), filtros[i],
                        "/api/*");
            }
            Tomcat.addServlet(contexto, "api", new ApiServlet(roteador, json));
            contexto.addServletMappingDecoded("/api/*", "api");
            if (frontendDir != null) {
                Path pasta = Path.of(frontendDir);
                if (!Files.isRegularFile(pasta.resolve("index.html"))) {
                    throw new IllegalStateException("FRONTEND_DIR não tem index.html: " + pasta.toAbsolutePath());
                }
                // "/" é o mapeamento padrão do servlet: recebe tudo que não for /api/*.
                Tomcat.addServlet(contexto, "frontend", new FrontendServlet(pasta));
                contexto.addServletMappingDecoded("/", "frontend");
            }

            tomcat.start();
            return new Servidor(tomcat);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (LifecycleException e) {
            throw new IllegalStateException("Falha ao iniciar o Tomcat na porta " + porta, e);
        }
    }

    private static void adicionarFiltro(Context contexto, String nome, Filter filtro, String padrao) {
        FilterDef definicao = new FilterDef();
        definicao.setFilterName(nome);
        definicao.setFilter(filtro);
        contexto.addFilterDef(definicao);
        FilterMap mapeamento = new FilterMap();
        mapeamento.setFilterName(nome);
        mapeamento.addURLPattern(padrao);
        contexto.addFilterMap(mapeamento);
    }

    public int porta() {
        return tomcat.getConnector().getLocalPort();
    }

    /** Bloqueia a thread atual até o servidor ser parado. */
    public void aguardar() {
        tomcat.getServer().await();
    }

    @Override
    public void close() {
        try {
            tomcat.stop();
            tomcat.destroy();
        } catch (LifecycleException e) {
            log.warn("Falha ao parar o Tomcat", e);
        }
    }
}
