package com.danielnaf.laboratorio;

import com.danielnaf.laboratorio.erro.ApiException;
import com.danielnaf.laboratorio.historico.EventoDao;
import com.danielnaf.laboratorio.infra.Banco;
import com.danielnaf.laboratorio.infra.Config;
import com.danielnaf.laboratorio.infra.Json;
import com.danielnaf.laboratorio.infra.Transacao;
import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;
import com.danielnaf.laboratorio.infra.http.Servidor;
import com.danielnaf.laboratorio.quadro.ColunaDao;
import com.danielnaf.laboratorio.quadro.QuadroDao;
import com.danielnaf.laboratorio.quadro.QuadroRecurso;
import com.danielnaf.laboratorio.quadro.QuadroService;
import com.danielnaf.laboratorio.seguranca.FiltroUsuarioDev;
import com.danielnaf.laboratorio.tarefa.PosicaoService;
import com.danielnaf.laboratorio.tarefa.TarefaDao;
import com.danielnaf.laboratorio.tarefa.TarefaRecurso;
import com.danielnaf.laboratorio.tarefa.TarefaService;
import com.danielnaf.laboratorio.usuario.UsuarioDao;
import com.zaxxer.hikari.HikariDataSource;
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
        HikariDataSource dataSource = Banco.criarPool(config);
        Banco.migrar(dataSource);

        Json json = new Json();
        long usuarioDev = new Transacao(dataSource).executar(c -> new UsuarioDao().garantirUsuarioDev(c));
        log.warn("Autenticação ainda não implementada: todas as requisições usam o usuário {} (id {})",
                UsuarioDao.EMAIL_DEV, usuarioDev);

        Servidor servidor = Servidor.iniciar(config.porta(), rotas(dataSource, json), json,
                new FiltroUsuarioDev(usuarioDev));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            dataSource.close();
        }, "desligamento"));

        log.info("API ouvindo em http://localhost:{}/api", servidor.porta());
        servidor.aguardar();
    }

    /** Monta todas as dependências e rotas da API. Usado também pelos testes de integração. */
    public static Roteador rotas(DataSource dataSource, Json json) {
        Transacao transacao = new Transacao(dataSource);
        EventoDao eventos = new EventoDao(json);
        ColunaDao colunas = new ColunaDao();
        TarefaDao tarefas = new TarefaDao();
        QuadroService quadros = new QuadroService(transacao, new QuadroDao(), colunas, tarefas, eventos);
        TarefaService tarefaService = new TarefaService(transacao, tarefas, colunas, eventos, new PosicaoService());

        Roteador roteador = new Roteador()
                .get("/saude", req -> {
                    boolean ok = transacao.executar(conexao -> conexao.isValid(2));
                    if (!ok) {
                        throw new ApiException(503, "BANCO_INDISPONIVEL", "Serviço indisponível",
                                "O banco de dados não respondeu.");
                    }
                    return Resposta.ok(Map.of("status", "ok"));
                });
        new QuadroRecurso(quadros).registrar(roteador);
        new TarefaRecurso(tarefaService).registrar(roteador);
        return roteador;
    }
}
