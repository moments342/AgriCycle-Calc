package com.agricycle.p03.emissoes.operacoesagricolas;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculadoraAlocacaoCulturasTest {

    private final CalculadoraAlocacaoCulturas calculadora = new CalculadoraAlocacaoCulturas();

    @Test
    void redistribuiIntercropECargaDoadaParaCulturaReceptora() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                new BigDecimal("2"),
                null,
                null,
                List.of(
                        new LinhaAlocacaoCulturaRequest("Cobertura", new BigDecimal("0.5"), new BigDecimal("365"), null, TratamentoCargaAlocacao.DONATE_LOADS),
                        new LinhaAlocacaoCulturaRequest("Soja", new BigDecimal("0.5"), new BigDecimal("365"), null, TratamentoCargaAlocacao.RECEIVE_LOADS)
                )
        ));

        assertThat(resultado.anosTotais()).isEqualByComparingTo("2.000000000000");
        assertThat(resultado.exigir("Cobertura").cargaCultura()).isEqualByComparingTo("0.250000000000");
        assertThat(resultado.exigir("Cobertura").fatorAlocacao()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").cargaCultura()).isEqualByComparingTo("0.250000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("1.000000000000");
    }

    @Test
    void usaDiasPadraoQuandoDiasInformadosNaoExistem() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ONE,
                null,
                null,
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Milho",
                        BigDecimal.ONE,
                        null,
                        new BigDecimal("365"),
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.exigir("Milho").fatorAlocacao()).isEqualByComparingTo("1.000000000000");
    }
}
