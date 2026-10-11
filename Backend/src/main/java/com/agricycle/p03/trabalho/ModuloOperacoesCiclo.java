package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import com.agricycle.p03.emissoes.operacoesagricolas.MotorOperacoesAgricolas;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/** Coordena somente a família. Transação, seleção e persistência pertencem ao Lote. */
@Component
class ModuloOperacoesCiclo {
    private final AdaptadorOperacoesCiclo adaptador;
    private final MotorOperacoesAgricolas motor;
    ModuloOperacoesCiclo(AdaptadorOperacoesCiclo adaptador, MotorOperacoesAgricolas motor) {
        this.adaptador = adaptador; this.motor = motor;
    }
    record Tentativa(AdaptadorOperacoesCiclo.Plano plano, OperacoesAgricolasResultado resultado, String erro, boolean invocacaoReal) { }
    Tentativa executar(DocumentoAgricola documento, boolean executar) {
        AdaptadorOperacoesCiclo.Plano plano = null;
        OperacoesAgricolasResultado resultado = null;
        String erro = null;
        boolean invocada = false;
        if (executar && documento.operacoes() != null) try {
            plano = adaptador.planejar(documento);
            if (plano != null) {
                invocada = true;
                resultado = motor.calcular(plano.entrada(), plano.produtividadeTonHa());
                if (negativo(resultado.dieselKgHa()) || negativo(resultado.biodieselKgHa())
                        || resultado.consumos().stream().anyMatch(c -> negativo(c.dieselKgHa()) || negativo(c.biodieselKgHa()))
                        || resultado.emissoes().stream().anyMatch(e -> negativo(e.emissaoKgHa()))) {
                    erro = "O fator de alocação calculado gerou consumo ou emissão negativa; a contribuição canônica foi excluída.";
                    plano.adaptacao().putObject("diagnosticoResultado").put("codigo", "FATOR_ALOCACAO_NEGATIVO").put("mensagem", erro);
                } else adaptador.registrarMapeamentoDieselBx(plano, resultado);
            }
        } catch (ApiException | IllegalArgumentException | ArithmeticException e) { erro = MensagemCalculo.de(e); }
        return new Tentativa(plano, resultado, erro, invocada);
    }
    private boolean negativo(BigDecimal valor) { return valor != null && valor.signum() < 0; }
}
