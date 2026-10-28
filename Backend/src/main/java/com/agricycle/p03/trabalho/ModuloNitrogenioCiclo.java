package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import static com.agricycle.p03.trabalho.MotorCiclo.*;

/** Coordena a família com dados em memória; seleção, projeção e persistência ficam no Lote. */
@Component
class ModuloNitrogenioCiclo {
    private final ModuloAmoniaCiclo moduloAmonia;
    private final AdaptadorNitrogenioCiclo adaptador;
    private final ExecucaoNitrogenioCiclo executor;
    private final AdaptadorNo2Ciclo adaptadorNo2;
    private final ExecucaoNo2Ciclo executorNo2;
    private final ObjectMapper json;

    ModuloNitrogenioCiclo(ModuloAmoniaCiclo moduloAmonia, AdaptadorNitrogenioCiclo adaptador,
            ExecucaoNitrogenioCiclo executor, AdaptadorNo2Ciclo adaptadorNo2,
            ExecucaoNo2Ciclo executorNo2, ObjectMapper json) {
        this.moduloAmonia = moduloAmonia;
        this.adaptador = adaptador; this.executor = executor;
        this.adaptadorNo2 = adaptadorNo2; this.executorNo2 = executorNo2;
        this.json = json;
    }

    EntregaNitrogenio executar(DocumentoAgricola documento, InventariosService.Revisao revisao,
                               SelecaoNitrogenio selecao) {
        if (SelecaoNitrogenio.MOTORES.stream().noneMatch(selecao::calcular))
            return new EntregaNitrogenio(List.of(), preservada(selecao, NO2, No2Resultado.class),
                    preservada(selecao, N2O_AR, N2OArResultado.class), null);

        var amoniaPreservada = selecao.preservado(AMONIA);
        var preparacao = selecao.calcular(AMONIA) || amoniaPreservada != null
                ? moduloAmonia.executar(documento, revisao, amoniaPreservada)
                : new ModuloAmoniaCiclo.Preparacao(null, new ExecucaoAmoniaCiclo.Tentativa(null,
                    "Resultado de Amônia indisponível na seleção recebida.", List.of()));
        var planoAmonia = preparacao.plano();
        var amonia = preparacao.tentativa();
        var ids = new ExecucaoNitrogenioCiclo.SnapshotIds(referencia(selecao.snapshotId(NITRATE_LEACHING)),
                referencia(selecao.snapshotId(AMONIA)));
        ExecucaoNitrogenioCiclo.Resultado nitrogenio;
        if ((!selecao.calcular(NITRATE_LEACHING) && !selecao.calcular(N2O_AR))
                || (!selecao.calcular(NITRATE_LEACHING) && selecao.preservado(NITRATE_LEACHING) == null)) {
            nitrogenio = new ExecucaoNitrogenioCiclo.Resultado(
                    semExecucao(NITRATE_LEACHING, "Resultado de nitrato indisponível na seleção recebida."),
                    semExecucao(N2O_AR, "O cálculo de N2O depende de resultado válido de lixiviação de nitrato na seleção recebida."));
        } else {
            try {
                nitrogenio = executor.executar(adaptador.planejar(documento, revisao), amonia, ids,
                        selecao.preservado(NITRATE_LEACHING), selecao.calcular(N2O_AR));
            } catch (ApiException erro) {
                if (erro.getStatus() != HttpStatus.UNPROCESSABLE_ENTITY) throw erro;
                nitrogenio = executor.executar(null, amonia, ids, selecao.preservado(NITRATE_LEACHING), selecao.calcular(N2O_AR));
            }
        }
        var no2 = selecao.calcular(NO2) && planoAmonia != null && amonia.resultado() != null && adaptadorNo2.aplicavel(documento)
                ? executorNo2.executar(planoAmonia, amonia, documento) : null;

        var desfechos = new ArrayList<EntregaNitrogenio.Desfecho>();
        if (selecao.calcular(AMONIA)) {
            desfechos.add(planoAmonia == null
                    ? new EntregaNitrogenio.SemTentativa(AMONIA, amonia.erro(), json.createArrayNode())
                    : new EntregaNitrogenio.TentativaAmonia(selecao.snapshotId(AMONIA), planoAmonia.consolidado(),
                        amonia.resultado(), amonia.erro(), amonia.subexecucoes(), json.createArrayNode()));
        }
        var depAmonia = dependenciaAmonia(planoAmonia == null ? null : selecao.snapshotId(AMONIA), amonia);
        if (selecao.calcular(NO2)) {
            desfechos.add(no2 == null
                    ? new EntregaNitrogenio.SemTentativa(NO2,
                        "NO₂ depende de Amônia válida no mesmo escopo. " + Objects.toString(amonia.erro(), ""), depAmonia)
                    : desfecho(NO2, selecao.snapshotId(NO2), no2.versaoMotor(), no2.adaptacao(), no2.resultado(),
                        no2.erro(), no2.invocacaoReal(), completarDependencias(no2.dependencias(), depAmonia), no2.subexecucoes()));
        }
        if (selecao.calcular(NITRATE_LEACHING))
            desfechos.add(desfecho(selecao.snapshotId(NITRATE_LEACHING), nitrogenio.nitrate(), json.createArrayNode()));

        var depsN2o = depAmonia.deepCopy();
        var depNitrate = depsN2o.addObject().put("motor", "NITRATE_LEACHING").put("versaoMotor", MotorNitrateLeaching.VERSAO)
                .put("campo", "resultado.nitratoTotalTecnicoKgNo3TalhaoAno").put("unidade", "kg NO3/ano").put("baseTemporal", "ANUAL")
                .put("situacao", nitrogenio.nitrate().resultado() != null ? "ATUAL" : "BLOQUEADO");
        if (nitrogenio.nitrate().invocacaoReal()) depNitrate.put("snapshotId", selecao.snapshotId(NITRATE_LEACHING).toString());
        if (selecao.calcular(N2O_AR)) desfechos.add(desfecho(selecao.snapshotId(N2O_AR), nitrogenio.n2o(), depsN2o));

        var parcelaNo2 = selecao.calcular(NO2)
                ? new EntregaNitrogenio.Parcela<>(no2 != null && no2.invocacaoReal() ? selecao.snapshotId(NO2) : null,
                    no2 == null ? null : (No2Resultado) no2.resultado())
                : preservada(selecao, NO2, No2Resultado.class);
        var parcelaN2o = selecao.calcular(N2O_AR)
                ? new EntregaNitrogenio.Parcela<>(nitrogenio.n2o().invocacaoReal() ? selecao.snapshotId(N2O_AR) : null,
                    (N2OArResultado) nitrogenio.n2o().resultado())
                : preservada(selecao, N2O_AR, N2OArResultado.class);
        return new EntregaNitrogenio(desfechos, parcelaNo2, parcelaN2o,
                amonia.erro() == null ? nitrogenio.nitrate().erro() : amonia.erro());
    }

    private Map<String, UUID> referencia(UUID id) { return id == null ? Map.of() : Map.of("*", id); }

    private ExecucaoNitrogenioCiclo.MotorExecucao semExecucao(MotorCiclo motor, String motivo) {
        return new ExecucaoNitrogenioCiclo.MotorExecucao(motor.name(), motor.versaoMotor(), null,
                json.createArrayNode(), List.of(), null, motivo, false);
    }

    private <T> EntregaNitrogenio.Parcela<T> preservada(SelecaoNitrogenio selecao, MotorCiclo motor, Class<T> tipo) {
        var snapshot = selecao.preservado(motor);
        T resultado = snapshot != null && "ATUAL".equals(snapshot.path("situacao").asText()) && snapshot.hasNonNull("resultado")
                ? json.convertValue(snapshot.path("resultado"), tipo) : null;
        return new EntregaNitrogenio.Parcela<>(selecao.snapshotId(motor), resultado);
    }

    private EntregaNitrogenio.Desfecho desfecho(UUID id, ExecucaoNitrogenioCiclo.MotorExecucao motor, ArrayNode dependencias) {
        return desfecho(MotorCiclo.valueOf(motor.motor()), id, motor.versaoMotor(), motor.adaptacao(), motor.resultado(),
                motor.erro(), motor.invocacaoReal(), completarDependencias(motor.dependencias(), dependencias), motor.subexecucoes());
    }

    private EntregaNitrogenio.Desfecho desfecho(MotorCiclo motor, UUID id, String versao, ObjectNode adaptacao,
            Object resultado, String erro, boolean invocado, ArrayNode dependencias, List<ObjectNode> subexecucoes) {
        return invocado ? new EntregaNitrogenio.TentativaCalculada(motor, id, versao, adaptacao, resultado, erro, subexecucoes, dependencias)
                : new EntregaNitrogenio.SemTentativa(motor, erro, dependencias);
    }

    private ArrayNode dependenciaAmonia(UUID id, ExecucaoAmoniaCiclo.Tentativa amonia) {
        var dependencias = json.createArrayNode();
        var dependencia = dependencias.addObject().put("motor", "AMONIA").put("versaoMotor", MotorAmoniaBr.VERSAO)
                .put("campos", "resultado.componentes.fertilizantesMineraisKgNh3Ha,resultado.componentes.manureKgNh3Ha,resultado.componentes.vinhacaKgNh3Ha")
                .put("unidade", "kg NH3/ha").put("situacao", amonia.resultado() != null ? "ATUAL" : "BLOQUEADO");
        if (id != null) dependencia.put("snapshotId", id.toString());
        return dependencias;
    }

    private ArrayNode completarDependencias(ArrayNode especificas, ArrayNode atuais) {
        var resultado = especificas == null ? json.createArrayNode() : especificas.deepCopy();
        for (JsonNode atual : atuais) {
            ObjectNode destino = null;
            for (JsonNode item : resultado) if (item.path("motor").equals(atual.path("motor"))) { destino = (ObjectNode) item; break; }
            if (destino == null) resultado.add(atual.deepCopy());
            else { if (atual.has("snapshotId")) destino.set("snapshotId", atual.path("snapshotId")); destino.set("situacao", atual.path("situacao")); }
        }
        return resultado;
    }
}
