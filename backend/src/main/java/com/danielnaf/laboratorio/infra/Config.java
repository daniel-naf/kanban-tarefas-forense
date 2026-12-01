package com.danielnaf.laboratorio.infra;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLDecoder;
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
 *
 * @param frontendDir    pasta com o build do front para servir em {@code /}; {@code null} = só a API
 * @param cadastroAberto {@code false} recusa novos cadastros (app pessoal já com a conta criada)
 */
public record Config(int porta, String dbUrl, String dbUsuario, String dbSenha, String jwtSegredo,
                     Duration jwtValidade, String frontendDir, boolean cadastroAberto) {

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
        // Hospedagens como o Render avisam a porta em PORT; PORTA (nossa) tem prioridade.
        int porta = inteiro(v, "PORTA", inteiro(v, "PORT", 8080));
        String dbUrl = texto(v, "DB_URL", null);
        String dbUsuario = texto(v, "DB_USUARIO", null);
        String dbSenha = texto(v, "DB_SENHA", null);
        String databaseUrl = texto(v, "DATABASE_URL", null);
        if (dbUrl == null && databaseUrl != null) {
            BancoRemoto remoto = BancoRemoto.de(databaseUrl);
            dbUrl = remoto.jdbcUrl();
            dbUsuario = dbUsuario != null ? dbUsuario : remoto.usuario();
            dbSenha = dbSenha != null ? dbSenha : remoto.senha();
        }
        return new Config(
                porta,
                dbUrl != null ? dbUrl : "jdbc:postgresql://localhost:5432/kanban_forense",
                dbUsuario != null ? dbUsuario : "kanban",
                dbSenha != null ? dbSenha : "kanban",
                obrigatorio(v, "JWT_SEGREDO", "Gere um com 'openssl rand -base64 32' e coloque no .env (ver .env.example)."),
                Duration.ofMinutes(inteiro(v, "JWT_EXPIRACAO_MINUTOS", 480)),
                texto(v, "FRONTEND_DIR", null),
                booleano(v, "CADASTRO_ABERTO", true));
    }

    /**
     * Endereço no formato que Render, Neon e afins entregam ({@code postgres://usuario:senha@host:5432/banco?sslmode=require})
     * convertido para o formato JDBC ({@code jdbc:postgresql://host:5432/banco?sslmode=require}), com usuário e
     * senha separados.
     */
    record BancoRemoto(String jdbcUrl, String usuario, String senha) {

        static BancoRemoto de(String url) {
            URI uri;
            try {
                uri = URI.create(url);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("DATABASE_URL inválida (esperado postgres://usuario:senha@host/banco)", e);
            }
            if (!"postgres".equals(uri.getScheme()) && !"postgresql".equals(uri.getScheme()) || uri.getHost() == null) {
                throw new IllegalStateException("DATABASE_URL inválida (esperado postgres://usuario:senha@host/banco)");
            }
            String usuario = null;
            String senha = null;
            if (uri.getRawUserInfo() != null) {
                String[] partes = uri.getRawUserInfo().split(":", 2);
                usuario = decodificar(partes[0]);
                senha = partes.length > 1 ? decodificar(partes[1]) : null;
            }
            String jdbc = "jdbc:postgresql://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                    + uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
            return new BancoRemoto(jdbc, usuario, senha);
        }

        private static String decodificar(String texto) {
            return URLDecoder.decode(texto, StandardCharsets.UTF_8);
        }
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

    private static boolean booleano(Map<String, String> v, String chave, boolean padrao) {
        String valor = texto(v, chave, null);
        if (valor == null) {
            return padrao;
        }
        return switch (valor.toLowerCase(java.util.Locale.ROOT)) {
            case "true", "sim", "1" -> true;
            case "false", "nao", "não", "0" -> false;
            default -> throw new IllegalStateException(chave + " deve ser true ou false, veio: " + valor);
        };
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
