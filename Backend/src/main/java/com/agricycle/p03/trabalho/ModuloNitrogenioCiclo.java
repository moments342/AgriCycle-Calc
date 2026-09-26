package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Coordena a família; transação, snapshots e recálculo mínimo pertencem ao Lote. */
@Component
class ModuloNitrogenioCiclo {
    private final AdaptadorNitrogenioCiclo adaptador;
    private final ExecucaoNitrogenioCiclo executor;
    private final AdaptadorNo2Ciclo adaptadorNo2;
    private final ExecucaoNo2Ciclo executorNo2;

    ModuloNitrogenioCiclo(AdaptadorNitrogenioCiclo adaptador, ExecucaoNitrogenioCiclo executor,
            AdaptadorNo2Ciclo adaptadorNo2, ExecucaoNo2Ciclo executorNo2) {
        this.adaptador = adaptador; this.executor = executor;
        this.adaptadorNo2 = adaptadorNo2; this.executorNo2 = executorNo2;
    }

    record Tentativas(ExecucaoNitrogenioCiclo.Resultado nitrogenio, ExecucaoNo2Ciclo.MotorExecucao no2) { }

    Tentativas executar(DocumentoAgricola documento, InventariosService.Revisao revisao,
            AdaptadorAmoniaCiclo.Plano planoAmonia, ExecucaoAmoniaCiclo.Tentativa amonia,
            ExecucaoNitrogenioCiclo.SnapshotIds ids, JsonNode nitrateAtual, boolean calcularN2o, boolean calcularNo2) {
        ExecucaoNitrogenioCiclo.Resultado nitrogenio;
        try {
            nitrogenio = executor.executar(adaptador.planejar(documento, revisao), amonia, ids, nitrateAtual, calcularN2o);
        } catch (ApiException erro) {
            if (erro.getStatus() != HttpStatus.UNPROCESSABLE_ENTITY) throw erro;
            nitrogenio = executor.executar(null, amonia, ids, nitrateAtual, calcularN2o);
        }
        var no2 = calcularNo2 && planoAmonia != null && amonia.resultado() != null && adaptadorNo2.aplicavel(documento)
                ? executorNo2.executar(planoAmonia, amonia, documento) : null;
        return new Tentativas(nitrogenio, no2);
    }
}
