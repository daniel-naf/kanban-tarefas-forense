package com.danielnaf.laboratorio.seguranca;

import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Hash de senha com BCrypt (ADR 006). O BCrypt é lento de propósito: o "custo" define quantas
 * rodadas ele faz (2^custo), o que torna inviável testar milhões de senhas num vazamento.
 */
public final class SenhaService {

    /** Custo de produção (~250 ms por hash). Testes usam um custo menor para rodar rápido. */
    public static final int CUSTO_PADRAO = 12;

    private final int custo;
    /** Hash de uma senha qualquer, usado quando o e-mail não existe (ver {@link #gastarTempoEquivalente}). */
    private final String hashFicticio;

    public SenhaService() {
        this(CUSTO_PADRAO);
    }

    public SenhaService(int custo) {
        this.custo = custo;
        this.hashFicticio = gerarHash("senha-que-nao-pertence-a-ninguem");
    }

    public String gerarHash(String senha) {
        return BCrypt.withDefaults().hashToString(custo, senha.toCharArray());
    }

    /** {@code false} também para hash malformado (ex.: o usuário de desenvolvimento antigo, com hash "!"). */
    public boolean confere(String senha, String hash) {
        try {
            return BCrypt.verifyer().verify(senha.toCharArray(), hash).verified;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Faz o mesmo trabalho de uma verificação real. Chamado no login quando o e-mail não existe,
     * para o tempo de resposta não revelar quais e-mails estão cadastrados.
     */
    public void gastarTempoEquivalente(String senha) {
        confere(senha, hashFicticio);
    }
}
