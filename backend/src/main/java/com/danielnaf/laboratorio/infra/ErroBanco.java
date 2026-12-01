package com.danielnaf.laboratorio.infra;

import java.sql.SQLException;

/** Falha de acesso ao banco, sem exceção checada. Vira {@code 500 ERRO_INTERNO} na API. */
public class ErroBanco extends RuntimeException {

    public ErroBanco(SQLException causa) {
        super(causa.getMessage(), causa);
    }

    public SQLException sqlException() {
        return (SQLException) getCause();
    }
}
