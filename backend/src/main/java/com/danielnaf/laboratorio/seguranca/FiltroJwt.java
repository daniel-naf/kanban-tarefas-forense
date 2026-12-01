package com.danielnaf.laboratorio.seguranca;

import com.danielnaf.laboratorio.infra.http.Requisicao;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * Lê {@code Authorization: Bearer <token>} e, se o token for válido, guarda o id do usuário na requisição.
 * <p>
 * O filtro não bloqueia nada sozinho: rotas que precisam de usuário chamam {@code Requisicao.usuarioId()},
 * que responde {@code 401} quando o atributo não existe. Assim, rotas públicas ({@code /auth/*},
 * {@code /saude}) simplesmente não pedem o usuário, e não há lista de exceções para manter.
 */
public final class FiltroJwt implements Filter {

    private static final String PREFIXO = "Bearer ";

    private final JwtService jwt;

    public FiltroJwt(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain cadeia)
            throws IOException, ServletException {
        String cabecalho = ((HttpServletRequest) req).getHeader("Authorization");
        if (cabecalho != null && cabecalho.regionMatches(true, 0, PREFIXO, 0, PREFIXO.length())) {
            jwt.validar(cabecalho.substring(PREFIXO.length()).strip())
                    .ifPresent(id -> req.setAttribute(Requisicao.ATRIBUTO_USUARIO, id));
        }
        cadeia.doFilter(req, resp);
    }
}
