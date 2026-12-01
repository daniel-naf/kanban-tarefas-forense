package com.danielnaf.laboratorio.erro;

import java.util.List;

/**
 * Erro esperado da API, convertido em {@code application/problem+json} pelo ApiServlet.
 * Os códigos estão listados em docs/api.md.
 */
public class ApiException extends RuntimeException {

    private final int status;
    private final String codigo;
    private final String titulo;
    private final List<ErroCampo> erros;

    public ApiException(int status, String codigo, String titulo, String detalhe, List<ErroCampo> erros) {
        super(detalhe);
        this.status = status;
        this.codigo = codigo;
        this.titulo = titulo;
        this.erros = List.copyOf(erros);
    }

    public ApiException(int status, String codigo, String titulo, String detalhe) {
        this(status, codigo, titulo, detalhe, List.of());
    }

    public static ApiException validacao(List<ErroCampo> erros) {
        return new ApiException(400, "VALIDACAO", "Dados inválidos",
                "Um ou mais campos são inválidos.", erros);
    }

    public static ApiException validacao(String campo, String mensagem) {
        return validacao(List.of(new ErroCampo(campo, mensagem)));
    }

    public static ApiException jsonInvalido() {
        return new ApiException(400, "JSON_INVALIDO", "JSON inválido",
                "O corpo da requisição não é um JSON válido para este recurso.");
    }

    public static ApiException naoEncontrado() {
        return new ApiException(404, "NAO_ENCONTRADO", "Não encontrado",
                "O recurso não existe ou não pertence a você.");
    }

    public static ApiException naoAutenticado() {
        return new ApiException(401, "NAO_AUTENTICADO", "Não autenticado",
                "Envie um token válido no header Authorization.");
    }

    /** Mesma resposta para e-mail inexistente e senha errada: não revela quais e-mails estão cadastrados. */
    public static ApiException credenciaisInvalidas() {
        return new ApiException(401, "CREDENCIAIS_INVALIDAS", "Credenciais inválidas", "E-mail ou senha incorretos.");
    }

    public static ApiException rotaInexistente() {
        return new ApiException(404, "ROTA_INEXISTENTE", "Rota inexistente",
                "Nenhuma rota corresponde a este caminho.");
    }

    public static ApiException metodoNaoPermitido() {
        return new ApiException(405, "METODO_NAO_PERMITIDO", "Método não permitido",
                "Este caminho existe, mas não aceita este método.");
    }

    public static ApiException proibido(String codigo, String detalhe) {
        return new ApiException(403, codigo, "Proibido", detalhe);
    }

    public static ApiException conflito(String codigo, String detalhe) {
        return new ApiException(409, codigo, "Conflito", detalhe);
    }

    public static ApiException tipoNaoSuportado() {
        return new ApiException(415, "TIPO_NAO_SUPORTADO", "Tipo de conteúdo não suportado",
                "Envie o corpo com Content-Type: application/json.");
    }

    public static ApiException erroInterno() {
        return new ApiException(500, "ERRO_INTERNO", "Erro interno",
                "Ocorreu um erro inesperado. Tente novamente.");
    }

    public int status() {
        return status;
    }

    public String codigo() {
        return codigo;
    }

    public String titulo() {
        return titulo;
    }

    public List<ErroCampo> erros() {
        return erros;
    }
}
