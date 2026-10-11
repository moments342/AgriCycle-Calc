package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.util.List;

/** A ocorrência é preparada e executada aqui; o Lote decide reuso e persistência. */
@Component
class ModuloQueimaCiclo {
    private final AdaptadorBiomassaQueimadaCiclo adaptador;
    private final ExecucaoBiomassaQueimadaCiclo executor;
    private final ObjectMapper json;
    private final RequisitosQueimaCiclo requisitos;

    ModuloQueimaCiclo(AdaptadorBiomassaQueimadaCiclo adaptador, ExecucaoBiomassaQueimadaCiclo executor, ObjectMapper json, RequisitosQueimaCiclo requisitos) {
        this.adaptador = adaptador; this.executor = executor; this.json = json;
        this.requisitos = requisitos;
    }

    record Preparacao(AdaptadorBiomassaQueimadaCiclo.Plano plano, ExecucaoBiomassaQueimadaCiclo.MotorExecucao tentativa) { }

    Preparacao executar(DocumentoAgricola documento, InventariosService.Revisao revisao, boolean executar) {
        AdaptadorBiomassaQueimadaCiclo.Plano plano = null;
        var tentativa = executor.executar(null);
        if (executar) try {
            plano = adaptador.planejar(documento, revisao);
            if (plano.invocavel()) requisitos.avaliar(documento, revisao).exigir();
            tentativa = executor.executar(plano);
        } catch (ApiException | IllegalArgumentException erro) {
            tentativa = new ExecucaoBiomassaQueimadaCiclo.MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                    null, json.createArrayNode(), List.of(), null, MensagemCalculo.de(erro), false);
        }
        return new Preparacao(plano, tentativa);
    }
}
