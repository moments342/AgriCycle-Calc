package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
class ExecucaoFosforoCiclo {
    private final MotorFosforoAgua motor;
    private final ObjectMapper json;
    ExecucaoFosforoCiclo(MotorFosforoAgua motor, ObjectMapper json) { this.motor = motor; this.json = json; }
    ExecucaoMotorCiclo executar(AdaptadorErosaoCiclo.Plano plano) {
        List<ObjectNode> subexecucoes = new java.util.ArrayList<>();
        try {
            BigDecimal total = BigDecimal.ZERO, soloTotal = BigDecimal.ZERO;
            FosforoAguaResultado unico = null;
            for (var recorte : plano.recortes()) {
                // O motor exige produtividade, mas fósforo só depende da área. Normalizações territoriais
                // sem produção própria são retiradas; somente a massa total usa a produção real do Ciclo.
                var bruto = motor.calcular(recorte.entrada(), recorte.areaHa(),
                        plano.producaoTon().divide(plano.areaHa(), 36, RoundingMode.HALF_UP));
                unico = bruto;
                total = total.add(bruto.fosforoAguaKgPTalhaoAno());
                soloTotal = soloTotal.add(bruto.soloErodidoKgHaAno().multiply(recorte.areaHa()));
                if (recorte.talhaoId() != null) {
                    ObjectNode sub = json.createObjectNode().put("talhaoId", recorte.talhaoId().toString()).put("situacao", "ATUAL");
                    ObjectNode resultadoRecorte = json.valueToTree(bruto); resultadoRecorte.putNull("porToneladaKgP");
                    sub.set("resultado", resultadoRecorte); sub.set("adaptacao", recorte.adaptacao()); subexecucoes.add(sub);
                }
            }
            BigDecimal porHa = total.divide(plano.areaHa(), 6, RoundingMode.HALF_UP);
            BigDecimal porTon = total.divide(plano.producaoTon(), 6, RoundingMode.HALF_UP);
            var resultado = subexecucoes.isEmpty() ? normalizar(unico, porTon)
                    : new FosforoAguaResultado(MotorFosforoAgua.VERSAO, soloTotal.divide(plano.areaHa(), 6, RoundingMode.HALF_UP),
                    "POR_TALHAO", null, null, null, null, null, null, null, null, null, null, null, null,
                    porHa, total, porTon, List.of(), List.of("Fatores e medições preservados por Talhão."));
            return new ExecucaoMotorCiclo("FOSFORO_AGUA", MotorFosforoAgua.VERSAO, plano.adaptacao(), subexecucoes, resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException erro) {
            return new ExecucaoMotorCiclo("FOSFORO_AGUA", MotorFosforoAgua.VERSAO, plano.adaptacao(), subexecucoes, null, MensagemCalculo.de(erro), true);
        }
    }
    private FosforoAguaResultado normalizar(FosforoAguaResultado r, BigDecimal porTonelada) {
        return new FosforoAguaResultado(r.versaoMotor(), r.soloErodidoKgHaAno(), r.origemSoloErodido(), r.teorFosforoTopsoilKgPKgSolo(),
                r.origemTeorFosforoTopsoil(), r.fatorEnriquecimentoFosforo(), r.origemFatorEnriquecimentoFosforo(),
                r.fracaoSoloErodidoChegaRio(), r.origemFracaoSoloErodidoChegaRio(), r.kErodibilidade(), r.lsDeclividade(),
                r.c1FatorCultura(), r.c2FatorPreparoSolo(), r.fatorPraticaConservacionista(), r.rErosividade(),
                r.fosforoAguaKgPHaAno(), r.fosforoAguaKgPTalhaoAno(), porTonelada, r.detalhes(), r.alertas());
    }
}
