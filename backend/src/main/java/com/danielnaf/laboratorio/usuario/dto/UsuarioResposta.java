package com.danielnaf.laboratorio.usuario.dto;

import java.time.Instant;

/** Usuário como exposto na API (sem o hash da senha). */
public record UsuarioResposta(long id, String email, String nome, Instant criadoEm) {
}
