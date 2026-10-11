package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import org.springframework.stereotype.Component;
import java.util.Set;

/** Tentativas independentes; toda persistência e seleção de recálculo continuam no Lote. */
@Component
class ModuloCarbonoCiclo {
    private final AdaptadorCarbonUptakeCiclo adaptadorCarbon;
    private final AdaptadorCo2FossilCiclo adaptadorCo2;
    private final AdaptadorLucBrlucCiclo adaptadorLuc;
    private final ExecucaoCarbonoCiclo executorCarbono;
    ModuloCarbonoCiclo(AdaptadorCarbonUptakeCiclo carbon, AdaptadorCo2FossilCiclo co2,
            AdaptadorLucBrlucCiclo luc, ExecucaoCarbonoCiclo executor) {
        adaptadorCarbon = carbon; adaptadorCo2 = co2; adaptadorLuc = luc; executorCarbono = executor;
    }
    record Tentativas(AdaptadorCarbonUptakeCiclo.Plano planoCarbon, ExecucaoCarbonoCiclo.MotorExecucao carbon,
            boolean carbonDeclarado, AdaptadorCo2FossilCiclo.Plano planoCo2, ExecucaoCarbonoCiclo.MotorExecucao co2,
            AdaptadorLucBrlucCiclo.Plano planoLuc, ExecucaoCarbonoCiclo.MotorExecucao luc, boolean lucDeclarado) { }
    Tentativas executar(DocumentoAgricola documento, InventariosService.Revisao revisao, Set<String> executar) {
            AdaptadorCarbonUptakeCiclo.Plano planoCarbon = null;
            ExecucaoCarbonoCiclo.MotorExecucao carbon = null;
            boolean carbonDeclarado = documento.contextoAmbiental() != null;
            if (executar.contains("CARBON_UPTAKE") && carbonDeclarado) {
                try {
                    planoCarbon = adaptadorCarbon.planejar(documento, revisao);
                    if (planoCarbon != null) carbon = executorCarbono.executarCarbon(planoCarbon);
                } catch (ApiException | IllegalArgumentException erro) {
                    carbon = executorCarbono.erro("CARBON_UPTAKE", com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake.VERSAO, null, MensagemCalculo.de(erro));
                }
            }
            AdaptadorCo2FossilCiclo.Plano planoCo2 = null;
            ExecucaoCarbonoCiclo.MotorExecucao co2 = null;
            if (executar.contains("CO2_FOSSIL")) try {
                planoCo2 = adaptadorCo2.planejar(documento, revisao);
                if (planoCo2 != null) co2 = executorCarbono.executarCo2(planoCo2);
            } catch (ApiException | IllegalArgumentException erro) {
                co2 = executorCarbono.erro("CO2_FOSSIL", com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil.VERSAO, null, MensagemCalculo.de(erro));
            }
            AdaptadorLucBrlucCiclo.Plano planoLuc = null;
            ExecucaoCarbonoCiclo.MotorExecucao luc = null;
            boolean lucDeclarado = documento.contextoCarbono() != null
                    && documento.contextoCarbono().lucBrluc() != null;
            if (executar.contains("LUC_BRLUC") && lucDeclarado) {
                try {
                    planoLuc = adaptadorLuc.planejar(documento, revisao);
                    if (planoLuc != null) luc = executorCarbono.executarLuc(planoLuc);
                } catch (ApiException | IllegalArgumentException erro) {
                    luc = executorCarbono.erro("LUC_BRLUC", com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc.VERSAO, null, MensagemCalculo.de(erro));
                }
            }
        return new Tentativas(planoCarbon, carbon, carbonDeclarado, planoCo2, co2, planoLuc, luc, lucDeclarado);
    }
    boolean ausenciaDeclarada(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        return adaptadorCo2.ausenciaDeclarada(documento, revisao);
    }
}
