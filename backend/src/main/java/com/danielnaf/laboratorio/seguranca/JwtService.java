package com.danielnaf.laboratorio.seguranca;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;

/**
 * Emite e valida tokens JWT assinados com HS256 (ADR 006).
 * O token carrega só o id do usuário ({@code sub}), quem emitiu ({@code iss}) e quando expira ({@code exp}).
 */
public final class JwtService {

    public static final String EMISSOR = "kanban-forense";

    public record Token(String valor, Instant expiraEm) {
    }

    private final SecretKey chave;
    private final Duration validade;
    private final Clock relogio;

    public JwtService(String segredoBase64, Duration validade) {
        this(segredoBase64, validade, Clock.systemUTC());
    }

    /** O relógio é injetável para os testes simularem um token expirado. */
    public JwtService(String segredoBase64, Duration validade, Clock relogio) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(segredoBase64);
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SEGREDO precisa estar em Base64", e);
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SEGREDO precisa ter pelo menos 32 bytes (256 bits); tem " + bytes.length);
        }
        this.chave = Keys.hmacShaKeyFor(bytes);
        this.validade = validade;
        this.relogio = relogio;
    }

    public Token emitir(long usuarioId) {
        Instant agora = relogio.instant();
        Instant expiraEm = agora.plus(validade);
        String valor = Jwts.builder()
                .subject(Long.toString(usuarioId))
                .issuer(EMISSOR)
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave, Jwts.SIG.HS256)
                .compact();
        return new Token(valor, expiraEm);
    }

    /** Id do usuário se o token for autêntico, do nosso emissor e não expirado; vazio caso contrário. */
    public Optional<Long> validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(chave)
                    .requireIssuer(EMISSOR)
                    .clock(() -> Date.from(relogio.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(Long.parseLong(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException e) {
            // Assinatura errada, expirado, malformado, sem subject numérico...: tudo vira "não autenticado".
            return Optional.empty();
        }
    }
}
