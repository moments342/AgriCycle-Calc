package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Executa os três motores de carbono isoladamente e nunca publica subtotal parcial. */
@Component
class ExecucaoCarbonoCiclo {
    private final MotorCarbonUptake motorCarbon;
    private final MotorCo2Fossil motorCo2;
    private final MotorLucBrluc motorLuc;
    private final ObjectMapper json;

    ExecucaoCarbonoCiclo(MotorCarbonUptake motorCarbon, MotorCo2Fossil motorCo2,
                         MotorLucBrluc motorLuc, ObjectMapper json) {
        this.motorCarbon = motorCarbon;
        this.motorCo2 = motorCo2;
        this.motorLuc = motorLuc;
        this.json = json;
    }

    record MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                         List<ObjectNode> subexecucoes, Object resultado, String erro,
                         boolean invocacaoReal) {
        MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                      List<ObjectNode> subexecucoes, Object resultado, String erro) {
            this(motor, versaoMotor, adaptacao, subexecucoes, resultado, erro, resultado != null);
        }
    }

    MotorExecucao executarCarbon(AdaptadorCarbonUptakeCiclo.Plano plano) {
        List<ObjectNode> subexecucoes = new ArrayList<>();
        String erro = null;
        for (var recorte : plano.recortes()) {
            if (recorte.producaoTon() == null) {
                subexecucoes.add(json.createObjectNode().put("talhaoId", recorte.talhaoId().toString())
                        .put("situacao", "NAO_APLICAVEL").set("adaptacao", recorte.adaptacao()));
                continue;
            }
            CarbonUptakeResultado resultado = null;
            boolean invocado = false;
            try {
                invocado = true;
                resultado = normalizar(motorCarbon.calcular(recorte.entrada(), recorte.areaHa(),
                        produtividade(recorte.producaoTon(), recorte.areaHa())), recorte.producaoTon());
                if (resultado.co2CapturadoKgTalhao().signum() < 0)
                    throw new IllegalArgumentException("A remoção de carbono resultou em valor negativo. Confira a produção e as frações de matéria seca e carbono antes de recalcular.");
            } catch (IllegalArgumentException | ArithmeticException ex) {
                erro = mensagem(ex);
            }
            subexecucoes.add(subexecucao(recorte.adaptacao(), recorte.talhaoId(), resultado, erro));
            if (resultado == null && invocado && erro != null)
                return new MotorExecucao("CARBON_UPTAKE", MotorCarbonUptake.VERSAO, plano.consolidado(),
                        List.copyOf(subexecucoes), null, erro, true);
        }
        try {
            CarbonUptakeResultado resultado = normalizar(motorCarbon.calcular(plano.entrada(), plano.areaHa(),
                    produtividade(plano.producaoTon(), plano.areaHa())), plano.producaoTon());
            if (resultado.co2CapturadoKgTalhao().signum() < 0)
                throw new IllegalArgumentException("A remoção de carbono resultou em valor negativo. Confira a produção e as frações de matéria seca e carbono antes de recalcular.");
            return new MotorExecucao("CARBON_UPTAKE", MotorCarbonUptake.VERSAO, plano.consolidado(),
                    List.copyOf(subexecucoes), resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            return new MotorExecucao("CARBON_UPTAKE", MotorCarbonUptake.VERSAO, plano.consolidado(),
                    List.copyOf(subexecucoes), null, mensagem(ex), true);
        }
    }

    MotorExecucao executarCo2(AdaptadorCo2FossilCiclo.Plano plano) {
        try {
            Co2FossilResultado resultado = normalizar(motorCo2.calcular(plano.entrada(), plano.areaHa(),
                    produtividade(plano.producaoTon(), plano.areaHa())), plano.producaoTon());
            if (resultado.co2FossilKg().signum() < 0)
                throw new IllegalArgumentException("O cálculo de CO2 fóssil resultou em quantidade negativa. Confira as aplicações e as unidades antes de recalcular.");
            return new MotorExecucao("CO2_FOSSIL", MotorCo2Fossil.VERSAO, plano.consolidado(),
                    plano.subexecucoes(), resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            return new MotorExecucao("CO2_FOSSIL", MotorCo2Fossil.VERSAO, plano.consolidado(),
                    plano.subexecucoes(), null, mensagem(ex), true);
        }
    }

    MotorExecucao executarLuc(AdaptadorLucBrlucCiclo.Plano plano) {
        try {
            LucBrlucResultado resultado = normalizar(motorLuc.calcular(plano.entrada(), plano.areaHa(),
                    produtividade(plano.producaoTon(), plano.areaHa())), plano.producaoTon());
            if (resultado.co2LucKgTalhaoAno().signum() < 0)
                throw new IllegalArgumentException("O cálculo de mudança de uso da terra resultou em quantidade negativa. Confira a taxa BRLUC e a área antes de recalcular.");
            return new MotorExecucao("LUC_BRLUC", MotorLucBrluc.VERSAO, plano.adaptacao(),
                    List.of(), resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            return new MotorExecucao("LUC_BRLUC", MotorLucBrluc.VERSAO, plano.adaptacao(),
                    List.of(), null, mensagem(ex), true);
        }
    }

    MotorExecucao erro(String motor, String versaoMotor, ObjectNode adaptacao, String mensagem) {
        // A failure before invoking a motor must remain a pending evaluation.  Marking
        // it as a real invocation would make the projector persist an empty snapshot
        // and advertise a result that was never calculated.
        return new MotorExecucao(motor, versaoMotor, adaptacao, List.of(), null, mensagem, false);
    }

    private BigDecimal produtividade(BigDecimal producao, BigDecimal area) {
        return producao.divide(area, 36, RoundingMode.HALF_UP);
    }

    // O contrato do Ciclo normaliza a massa canônica pela produção real, sem arredondar o denominador.
    private BigDecimal porTonelada(BigDecimal massa, BigDecimal producao) {
        return massa.divide(producao, 6, RoundingMode.HALF_UP);
    }

    private CarbonUptakeResultado normalizar(CarbonUptakeResultado r, BigDecimal producao) {
        return new CarbonUptakeResultado(r.versaoMotor(), r.culturaFcr(), r.nomeCulturaFcr(), r.rendimentoFrescoKgHa(),
                r.fracaoMateriaSeca(), r.fracaoMateriaSecaOrigem(), r.rendimentoMateriaSecaKgHa(), r.fracaoCarbonoMateriaSeca(),
                r.fracaoCarbonoOrigem(), r.carbonoMateriaSecaKgHa(), r.co2CapturadoKgHa(), r.co2CapturadoKgTalhao(),
                porTonelada(r.co2CapturadoKgTalhao(), producao), r.detalhes(), r.alertas());
    }

    private Co2FossilResultado normalizar(Co2FossilResultado r, BigDecimal producao) {
        return new Co2FossilResultado(r.versaoMotor(), r.calcarioNaoDolomiticoKg(), r.calcarioDolomiticoKg(), r.ureiaKg(),
                r.uanKg(), r.uasKg(), r.componentes(), r.carbonoEmitidoKgC(), r.co2FossilKg(), r.co2FossilKgHa(),
                porTonelada(r.co2FossilKg(), producao), r.detalhes(), r.alertas());
    }

    private LucBrlucResultado normalizar(LucBrlucResultado r, BigDecimal producao) {
        return new LucBrlucResultado(r.versaoMotor(), r.emissaoLucTco2HaAno(), r.fonteLuc(), r.periodoBrluc(),
                r.produtoAgricola(), r.geografiaBrluc(), r.co2LucKgHaAno(), r.co2LucKgTalhaoAno(),
                porTonelada(r.co2LucKgTalhaoAno(), producao), r.detalhes(), r.alertas());
    }

    private ObjectNode subexecucao(ObjectNode adaptacao, java.util.UUID talhaoId,
                                   Object resultado, String erro) {
        ObjectNode sub = json.createObjectNode().put("talhaoId", talhaoId == null ? null : talhaoId.toString())
                .put("situacao", resultado == null ? "COM_ERRO" : "ATUAL");
        if (adaptacao != null) sub.set("adaptacao", adaptacao.deepCopy());
        if (resultado == null) sub.put("erro", erro); else sub.set("resultado", json.valueToTree(resultado));
        return sub;
    }

    private String mensagem(Exception erro) {
        return MensagemCalculo.de(erro);
    }
}
