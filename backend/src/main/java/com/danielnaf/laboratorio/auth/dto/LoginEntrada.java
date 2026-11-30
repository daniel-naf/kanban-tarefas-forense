package com.danielnaf.laboratorio.auth.dto;

/** Corpo de {@code POST /api/auth/login}. */
public record LoginEntrada(String email, String senha) {
}
