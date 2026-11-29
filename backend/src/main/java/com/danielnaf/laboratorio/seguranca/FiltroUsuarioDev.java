package com.danielnaf.laboratorio.seguranca;

import com.danielnaf.laboratorio.infra.http.Requisicao;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.io.IOException;

/**
 * Provisório até a autenticação (semana 3): trata toda requisição como vinda do usuário de
 * desenvolvimento. Será substituído pelo {@code FiltroJwt}.
 */
public final class FiltroUsuarioDev implements Filter {

    private final Long usuarioId;

    public FiltroUsuarioDev(long usuarioId) {
        this.usuarioId = usuarioId;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain cadeia)
            throws IOException, ServletException {
        req.setAttribute(Requisicao.ATRIBUTO_USUARIO, usuarioId);
        cadeia.doFilter(req, resp);
    }
}
