package com.danielnaf.laboratorio.exportacao;

import com.danielnaf.laboratorio.infra.http.Resposta;
import com.danielnaf.laboratorio.infra.http.Roteador;

/** Rota de exportação CSV (ver docs/api.md, "Exportação"). */
public final class ExportacaoRecurso {

    private final ExportacaoService service;

    public ExportacaoRecurso(ExportacaoService service) {
        this.service = service;
    }

    public void registrar(Roteador rotas) {
        rotas.get("/quadros/{id}/exportar.csv", req -> {
            ExportacaoService.Exportacao exportacao = service.preparar(req.usuarioId(), req.id("id"),
                    req.query("separador"), req.query("fuso"));
            return Resposta.arquivo(ExportacaoService.TIPO_CONTEUDO, exportacao.nomeArquivo(), exportacao::escrever);
        });
    }
}
