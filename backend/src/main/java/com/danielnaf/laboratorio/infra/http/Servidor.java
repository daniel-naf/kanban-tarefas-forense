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

/** Tomcat embutido com o {@link ApiServlet} em {@code /api/*}. Porta 0 escolhe uma porta livre (testes). */
public final class Servidor implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(Servidor.class);

    private final Tomcat tomcat;

    private Servidor(Tomcat tomcat) {
        this.tomcat = tomcat;
    }

    /** Os filtros são aplicados em {@code /api/*}, na ordem recebida, antes do ApiServlet. */
    public static Servidor iniciar(int porta, Roteador roteador, Json json, Filter... filtros) {
        try {
            Path base = Files.createTempDirectory("kanban-tomcat");
            Tomcat tomcat = new Tomcat();
            tomcat.setBaseDir(base.toString());
            tomcat.setPort(porta);
            tomcat.getConnector();

            Context contexto = tomcat.addContext("", base.toAbsolutePath().toString());
            for (int i = 0; i < filtros.length; i++) {
                String nome = "filtro-" + i + "-" + filtros[i].getClass().getSimpleName();
                FilterDef definicao = new FilterDef();
                definicao.setFilterName(nome);
                definicao.setFilter(filtros[i]);
                contexto.addFilterDef(definicao);
                FilterMap mapeamento = new FilterMap();
                mapeamento.setFilterName(nome);
                mapeamento.addURLPattern("/api/*");
                contexto.addFilterMap(mapeamento);
            }
            Tomcat.addServlet(contexto, "api", new ApiServlet(roteador, json));
            contexto.addServletMappingDecoded("/api/*", "api");

            tomcat.start();
            return new Servidor(tomcat);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (LifecycleException e) {
            throw new IllegalStateException("Falha ao iniciar o Tomcat na porta " + porta, e);
        }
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
