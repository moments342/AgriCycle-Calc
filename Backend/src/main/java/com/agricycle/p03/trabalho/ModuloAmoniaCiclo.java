package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

/** Prepara e tenta Amônia; o Lote permanece responsável por toda persistência. */
@Component
class ModuloAmoniaCiclo {
    private final AdaptadorAmoniaCiclo adaptador;
    private final ExecucaoAmoniaCiclo executor;
    private final ObjectMapper json;

    ModuloAmoniaCiclo(AdaptadorAmoniaCiclo adaptador, ExecucaoAmoniaCiclo executor, ObjectMapper json) {
        this.adaptador = adaptador; this.executor = executor; this.json = json;
    }

    record Preparacao(AdaptadorAmoniaCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa tentativa) { }

    Preparacao executar(DocumentoAgricola documento, InventariosService.Revisao revisao, JsonNode reutilizar) {
        try {
            var plano = adaptador.planejar(documento, revisao);
            return new Preparacao(plano, reutilizar == null ? executor.executar(plano) : restaurar(reutilizar, plano));
        } catch (ApiException erro) {
            if (erro.getStatus() != HttpStatus.UNPROCESSABLE_ENTITY) throw erro;
            return new Preparacao(null, new ExecucaoAmoniaCiclo.Tentativa(null, MensagemCalculo.de(erro), List.of()));
        }
    }

    private ExecucaoAmoniaCiclo.Tentativa restaurar(JsonNode snapshot, AdaptadorAmoniaCiclo.Plano plano) {
        List<ExecucaoAmoniaCiclo.Subexecucao> subexecucoes = new ArrayList<>();
        for (int i = 0; i < plano.recortes().size(); i++) {
            var recorte = plano.recortes().get(i);
            var resultado = json.convertValue(snapshot.path("subexecucoes").get(i).path("resultado"), AmoniaResultado.class);
            subexecucoes.add(new ExecucaoAmoniaCiclo.Subexecucao(recorte.etapaId(), recorte.talhaoId(), recorte.adaptacao(), "ATUAL", resultado, null));
        }
        return new ExecucaoAmoniaCiclo.Tentativa(json.convertValue(snapshot.path("resultado"), AmoniaResultado.class), null, List.copyOf(subexecucoes));
    }
}
