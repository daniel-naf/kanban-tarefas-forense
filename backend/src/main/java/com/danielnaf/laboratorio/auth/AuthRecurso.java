package com.danielnaf.laboratorio.auth;

import com.danielnaf.laboratorio.auth.dto.LoginEntrada;
import com.danielnaf.laboratorio.auth.dto.RegistroEntrada;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;

/**
 * Rotas de autenticação. {@code /auth/*} são públicas (não pedem {@code usuarioId()});
 * {@code /usuarios/me} exige token.
 */
public final class AuthRecurso {

    private final AuthService service;

    public AuthRecurso(AuthService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.post("/auth/registro", req -> Resposta.criado("/api/usuarios/me",
                        service.registrar(req.corpo(RegistroEntrada.class))))
                .post("/auth/login", req -> Resposta.ok(service.login(req.corpo(LoginEntrada.class))))
                .get("/usuarios/me", req -> Resposta.ok(service.eu(req.usuarioId())));
    }
}
