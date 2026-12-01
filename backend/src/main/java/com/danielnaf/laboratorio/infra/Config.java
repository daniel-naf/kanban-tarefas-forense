package com.danielnaf.laboratorio.infra;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuração lida de variáveis de ambiente. Um arquivo {@code .env} (no diretório atual ou no pai)
 * serve de fallback para desenvolvimento; variáveis reais do ambiente sempre têm prioridade.
 */
public record Config(int porta, String dbUrl, String dbUsuario, String dbSenha, String jwtSegredo,
                     Duration jwtValidade) {

    public static Config carregar() {
        Map<String, String> variaveis = new HashMap<>();
        for (Path candidato : List.of(Path.of(".env"), Path.of("..", ".env"))) {
            if (Files.isRegularFile(candidato)) {
                variaveis.putAll(lerEnv(lerLinhas(candidato)));
                break;
            }
        }
        variaveis.putAll(System.getenv());
        return de(variaveis);
    }

    static Config de(Map<String, String> v) {
        return new Config(
                inteiro(v, "PORTA", 8080),
                texto(v, "DB_URL", "jdbc:postgresql://localhost:5432/kanban_forense"),
                texto(v, "DB_USUARIO", "kanban"),
                texto(v, "DB_SENHA", "kanban"),
                obrigatorio(v, "JWT_SEGREDO", "Gere um com 'openssl rand -base64 32' e coloque no .env (ver .env.example)."),
                Duration.ofMinutes(inteiro(v, "JWT_EXPIRACAO_MINUTOS", 480)));
    }

    /** Sem valor padrão de propósito: a aplicação não sobe sem um segredo definido. */
    private static String obrigatorio(Map<String, String> v, String chave, String dica) {
        String valor = texto(v, chave, null);
        if (valor == null) {
            throw new IllegalStateException(chave + " não está definida. " + dica);
        }
        return valor;
    }

    /** Interpreta linhas {@code CHAVE=valor}; ignora vazias, comentários e aspas externas. */
    static Map<String, String> lerEnv(List<String> linhas) {
        Map<String, String> resultado = new HashMap<>();
        for (String linha : linhas) {
            String l = linha.strip();
            int igual = l.indexOf('=');
            if (l.isEmpty() || l.startsWith("#") || igual <= 0) {
                continue;
            }
            String chave = l.substring(0, igual).strip();
            String valor = l.substring(igual + 1).strip();
            if (valor.length() >= 2 && (valor.startsWith("\"") && valor.endsWith("\"")
                    || valor.startsWith("'") && valor.endsWith("'"))) {
                valor = valor.substring(1, valor.length() - 1);
            }
            resultado.put(chave, valor);
        }
        return resultado;
    }

    private static List<String> lerLinhas(Path arquivo) {
        try {
            return Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler " + arquivo, e);
        }
    }

    private static String texto(Map<String, String> v, String chave, String padrao) {
        String valor = v.get(chave);
        return valor == null || valor.isBlank() ? padrao : valor.strip();
    }

    private static int inteiro(Map<String, String> v, String chave, int padrao) {
        String valor = texto(v, chave, null);
        if (valor == null) {
            return padrao;
        }
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(chave + " deve ser um número inteiro, veio: " + valor, e);
        }
    }
}
