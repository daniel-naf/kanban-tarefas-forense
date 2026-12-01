package com.danielnaf.laboratorio.auth;

import com.danielnaf.laboratorio.auth.dto.LoginEntrada;
import com.danielnaf.laboratorio.auth.dto.RegistroEntrada;
import com.danielnaf.laboratorio.auth.dto.SessaoResposta;
import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.erro.Validacao;
import com.danielnaf.laboratorio.infra.ErroBanco;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.seguranca.JwtService;
import com.danielnaf.laboratorio.seguranca.SenhaService;
import com.danielnaf.laboratorio.usuario.Usuario;
import com.danielnaf.laboratorio.usuario.UsuarioDao;
import com.danielnaf.laboratorio.usuario.dto.UsuarioResposta;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Registro, login e "quem sou eu" (ADR 006). */
public final class AuthService {

    static final int EMAIL_MAX = 254;
    static final int NOME_MAX = 100;
    static final int SENHA_MIN = 8;
    /** O BCrypt só considera os primeiros 72 bytes da senha; acima disso, o resto seria ignorado em silêncio. */
    static final int SENHA_MAX_BYTES = 72;

    /** Validação simples de propósito: algo@algo.algo, sem espaços. A prova real seria um e-mail de confirmação. */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final Transacao transacao;
    private final UsuarioDao usuarios;
    private final SenhaService senhas;
    private final JwtService jwt;
    private final boolean cadastroAberto;

    public AuthService(Transacao transacao, UsuarioDao usuarios, SenhaService senhas, JwtService jwt,
                       boolean cadastroAberto) {
        this.transacao = transacao;
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.jwt = jwt;
        this.cadastroAberto = cadastroAberto;
    }

    /** Com {@code CADASTRO_ABERTO=false}, ninguém mais cria conta: só quem já tem entra. */
    public SessaoResposta registrar(RegistroEntrada entrada) {
        if (!cadastroAberto) {
            throw ApiException.proibido("CADASTRO_FECHADO", "Este laboratório não aceita novos cadastros.");
        }
        Validacao v = new Validacao();
        String email = validarEmail(v, entrada.email());
        String nome = v.texto("nome", entrada.nome(), 1, NOME_MAX);
        String senha = entrada.senha();
        if (senha == null || senha.isEmpty()) {
            v.erro("senha", "é obrigatório");
        } else if (senha.codePointCount(0, senha.length()) < SENHA_MIN
                || senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAX_BYTES) {
            v.erro("senha", "deve ter entre " + SENHA_MIN + " e " + SENHA_MAX_BYTES + " caracteres");
        }
        v.validar();

        // O hash é calculado fora da transação: é lento (de propósito) e não precisa de conexão aberta.
        String hash = senhas.gerarHash(senha);
        try {
            Usuario usuario = transacao.executar(c -> usuarios.inserir(c, email, hash, nome));
            return sessao(usuario);
        } catch (ErroBanco e) {
            if ("23505".equals(e.sqlException().getSQLState())) {
                throw ApiException.conflito("EMAIL_EM_USO", "Já existe uma conta com este e-mail.");
            }
            throw e;
        }
    }

    public SessaoResposta login(LoginEntrada entrada) {
        Validacao v = new Validacao();
        String email = v.texto("email", entrada.email(), 1, EMAIL_MAX).toLowerCase(Locale.ROOT);
        String senha = v.obrigatorio("senha", entrada.senha());
        v.validar();

        Optional<Usuario> encontrado = transacao.executar(c -> usuarios.buscarPorEmail(c, email));
        if (encontrado.isEmpty()) {
            senhas.gastarTempoEquivalente(senha);
            throw ApiException.credenciaisInvalidas();
        }
        if (!senhas.confere(senha, encontrado.get().senhaHash())) {
            throw ApiException.credenciaisInvalidas();
        }
        return sessao(encontrado.get());
    }

    /** O token é válido mas o usuário pode ter deixado de existir: nesse caso, também é "não autenticado". */
    public UsuarioResposta eu(long usuarioId) {
        return transacao.executar(c -> usuarios.buscarPorId(c, usuarioId))
                .map(Usuario::resposta)
                .orElseThrow(ApiException::naoAutenticado);
    }

    private SessaoResposta sessao(Usuario usuario) {
        JwtService.Token token = jwt.emitir(usuario.id());
        return new SessaoResposta(token.valor(), "Bearer", token.expiraEm(), usuario.resposta());
    }

    private static String validarEmail(Validacao v, String valor) {
        String email = v.texto("email", valor, 1, EMAIL_MAX).toLowerCase(Locale.ROOT);
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) {
            v.erro("email", "deve ser um e-mail válido");
        }
        return email;
    }
}
