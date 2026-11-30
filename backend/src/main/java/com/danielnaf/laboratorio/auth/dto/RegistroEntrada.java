package com.danielnaf.laboratorio.auth.dto;

/** Corpo de {@code POST /api/auth/registro}. */
public record RegistroEntrada(String email, String nome, String senha) {
}
