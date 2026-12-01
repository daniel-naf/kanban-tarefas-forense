package com.danielnaf.laboratorio;

import com.danielnaf.laboratorio.auth.AuthRecurso;
import com.danielnaf.laboratorio.auth.AuthService;
import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.exportacao.ExportacaoRecurso;
import com.danielnaf.laboratorio.exportacao.ExportacaoService;
import com.danielnaf.laboratorio.historico.EventoDao;
import com.danielnaf.laboratorio.historico.HistoricoRecurso;
import com.danielnaf.laboratorio.historico.HistoricoService;
import com.danielnaf.laboratorio.infra.Banco;
import com.danielnaf.laboratorio.infra.Config;
import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.infra.http.Servidor;
import com.danielnaf.laboratorio.prova.ProvaDao;
import com.danielnaf.laboratorio.prova.ProvaRecurso;
import com.danielnaf.laboratorio.prova.ProvaService;
import com.danielnaf.laboratorio.quadro.ColunaDao;
import com.danielnaf.laboratorio.quadro.QuadroDao;
import com.danielnaf.laboratorio.quadro.QuadroRecurso;
import com.danielnaf.laboratorio.quadro.QuadroService;
import com.danielnaf.laboratorio.seguranca.FiltroJwt;
import com.danielnaf.laboratorio.seguranca.JwtService;
import com.danielnaf.laboratorio.seguranca.SenhaService;
import com.danielnaf.laboratorio.tarefa.PosicaoService;
import com.danielnaf.laboratorio.tarefa.TarefaDao;
import com.danielnaf.laboratorio.tarefa.TarefaRecurso;
import com.danielnaf.laboratorio.tarefa.TarefaService;
import com.danielnaf.laboratorio.usuario.UsuarioDao;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Clock;
import java.util.Map;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ponto de entrada: configuração, migrações, pool, rotas e Tomcat. Dependências montadas à mão. */
public final class Aplicacao {

    private static final Logger log = LoggerFactory.getLogger(Aplicacao.class);

    private Aplicacao() {
    }

    public static void main(String[] args) {
        Config config = Config.carregar();
        JwtService jwt = new JwtService(config.jwtSegredo(), config.jwtValidade());
        HikariDataSource dataSource = Banco.criarPool(config);
        Banco.migrar(dataSource);

        Json json = new Json();
        Roteador rotas = rotas(dataSource, json, jwt, new SenhaService(), config.cadastroAberto());
        Servidor servidor = Servidor.iniciar(config.porta(), rotas, json, config.frontendDir(), new FiltroJwt(jwt));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            dataSource.close();
        }, "desligamento"));

        log.info("API ouvindo em http://localhost:{}/api", servidor.porta());
        if (config.frontendDir() != null) {
            log.info("Front servido de {} em http://localhost:{}/", config.frontendDir(), servidor.porta());
        }
        if (!config.cadastroAberto()) {
            log.info("Cadastro fechado (CADASTRO_ABERTO=false)");
        }
        servidor.aguardar();
    }

    /** Monta todas as dependências e rotas da API. Usado também pelos testes de integração. */
    public static Roteador rotas(DataSource dataSource, Json json, JwtService jwt, SenhaService senhas,
                                 boolean cadastroAberto) {
        Transacao transacao = new Transacao(dataSource);
        EventoDao eventos = new EventoDao(json);
        QuadroDao quadroDao = new QuadroDao();
        ColunaDao colunas = new ColunaDao();
        TarefaDao tarefas = new TarefaDao();
        QuadroService quadros = new QuadroService(transacao, quadroDao, colunas, tarefas, eventos);
        TarefaService tarefaService = new TarefaService(transacao, tarefas, colunas, eventos, new PosicaoService());
        AuthService auth = new AuthService(transacao, new UsuarioDao(), senhas, jwt, cadastroAberto);

        Roteador roteador = new Roteador()
                .get("/saude", req -> {
                    boolean ok = transacao.executar(conexao -> conexao.isValid(2));
                    if (!ok) {
                        throw new ApiException(503, "BANCO_INDISPONIVEL", "Serviço indisponível",
                                "O banco de dados não respondeu.");
                    }
                    return Resposta.ok(Map.of("status", "ok"));
                });
        new AuthRecurso(auth).registrar(roteador);
        new QuadroRecurso(quadros).registrar(roteador);
        new TarefaRecurso(tarefaService).registrar(roteador);
        new ProvaRecurso(new ProvaService(transacao, quadroDao, new ProvaDao(), eventos)).registrar(roteador);
        new HistoricoRecurso(new HistoricoService(transacao, quadroDao, eventos)).registrar(roteador);
        new ExportacaoRecurso(new ExportacaoService(transacao, quadroDao, Clock.systemUTC())).registrar(roteador);
        return roteador;
    }
}
