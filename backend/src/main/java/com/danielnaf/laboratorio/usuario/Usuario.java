package com.danielnaf.laboratorio.usuario;

import com.danielnaf.laboratorio.usuario.dto.UsuarioResposta;
import java.time.Instant;

/** Linha da tabela {@code usuario}. O hash da senha nunca sai daqui para a API. */
public record Usuario(long id, String email, String senhaHash, String nome, Instant criadoEm) {

    public UsuarioResposta resposta() {
        return new UsuarioResposta(id, email, nome, criadoEm);
    }
}
