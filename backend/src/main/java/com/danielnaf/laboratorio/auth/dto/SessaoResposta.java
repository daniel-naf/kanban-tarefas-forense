package com.danielnaf.laboratorio.auth.dto;

import com.danielnaf.laboratorio.usuario.dto.UsuarioResposta;
import java.time.Instant;

/** Resposta de registro e login: o token e quem está logado. */
public record SessaoResposta(String token, String tipo, Instant expiraEm, UsuarioResposta usuario) {
}
