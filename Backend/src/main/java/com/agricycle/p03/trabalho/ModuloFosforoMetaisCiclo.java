package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import org.springframework.stereotype.Component;
import java.util.Set;

/** Prepara o contexto único de erosão; não persiste nem cria dependência entre P e metais. */
@Component
class ModuloFosforoMetaisCiclo {
    private final AdaptadorErosaoCiclo erosao;
    private final AdaptadorMetaisCiclo metais;
    private final ExecucaoFosforoCiclo executorFosforo;
    private final ExecucaoMetaisCiclo executorMetais;

    ModuloFosforoMetaisCiclo(AdaptadorErosaoCiclo erosao, AdaptadorMetaisCiclo metais,
            ExecucaoFosforoCiclo executorFosforo, ExecucaoMetaisCiclo executorMetais) {
        this.erosao = erosao; this.metais = metais;
        this.executorFosforo = executorFosforo; this.executorMetais = executorMetais;
    }
    record Tentativas(ExecucaoMotorCiclo fosforo, ExecucaoMotorCiclo metais) { }

    Tentativas executar(DocumentoAgricola documento, InventariosService.Revisao revisao, Set<String> executar) {
        AdaptadorErosaoCiclo.Plano contexto = null;
        ExecucaoMotorCiclo fosforo = pendente(MotorCiclo.FOSFORO_AGUA, "Avaliação preservada.");
        try {
            contexto = erosao.planejar(documento, revisao);
            if (executar.contains("FOSFORO_AGUA")) fosforo = executorFosforo.executar(erosao.paraFosforo(contexto));
        } catch (ApiException | IllegalArgumentException erro) {
            fosforo = pendente(MotorCiclo.FOSFORO_AGUA, MensagemCalculo.de(erro));
        }
        ExecucaoMotorCiclo tentativaMetais = pendente(MotorCiclo.METAIS_PESADOS, "Avaliação preservada.");
        if (executar.contains("METAIS_PESADOS")) try {
            tentativaMetais = executorMetais.executar(metais.planejar(documento, revisao, contexto));
        } catch (ApiException | IllegalArgumentException erro) {
            tentativaMetais = pendente(MotorCiclo.METAIS_PESADOS, MensagemCalculo.de(erro));
        }
        return new Tentativas(fosforo, tentativaMetais);
    }
    private ExecucaoMotorCiclo pendente(MotorCiclo motor, String erro) {
        return ExecucaoMotorCiclo.pendente(motor.name(), motor.versaoMotor(), erro);
    }
}
