package com.agricycle.p03.alocacao;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    void retornaCargasZeroQuandoODiaTotalDoSistemaEZero() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ZERO,
                null,
                null,
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Soja",
                        BigDecimal.ONE,
                        null,
                        new BigDecimal("125"),
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.anosTotais()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").cargaCultura()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("0.000000000000");
    }

    @Test
    void anosZeroUsaDatasQuandoElasForamInformadas() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ZERO,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 1, 1),
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Soja",
                        BigDecimal.ONE,
                        new BigDecimal("365"),
                        null,
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.anosTotais()).isEqualByComparingTo("1.000000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("1.000000000000");
    }

    @Test
    void aceitaDiasInformadosZeroComoCargaZero() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ONE,
                null,
                null,
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Soja",
                        BigDecimal.ONE,
                        BigDecimal.ZERO,
                        new BigDecimal("125"),
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.exigir("Soja").cargaCultura()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("0.000000000000");
    }

    @Test
    void derivaDiasPadraoDePastagemComoDuzentosEQuarentaVezesOsAnos() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                new BigDecimal("2"),
                null,
                null,
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Pastagem",
                        BigDecimal.ONE,
                        null,
                        null,
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.exigir("Pastagem").cargaCultura()).isEqualByComparingTo("0.657534246575");
    }

    @Test
    void usaDatasQuandoAnosNaoForamInformadosEPriorizaDiasDaCultura() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                null,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 1, 1),
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Milho",
                        new BigDecimal("0.5"),
                        new BigDecimal("100"),
                        new BigDecimal("125"),
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.anosTotais()).isEqualByComparingTo("1.000000000000");
        assertThat(resultado.exigir("Milho").cargaCultura()).isEqualByComparingTo("0.136986301370");
        assertThat(resultado.exigir("Milho").fatorAlocacao()).isEqualByComparingTo("0.136986301370");
    }

    @Test
    void anosInformadosTemPrioridadeSobreAsDatas() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                new BigDecimal("2"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 1, 1),
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Pastagem",
                        BigDecimal.ONE,
                        null,
                        new BigDecimal("480"),
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        ));

        assertThat(resultado.anosTotais()).isEqualByComparingTo("2.000000000000");
        assertThat(resultado.exigir("Pastagem").cargaCultura()).isEqualByComparingTo("0.657534246575");
    }

    @Test
    void redistribuiProporcionalmenteEntreDuasCulturasReceptoras() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                new BigDecimal("2"),
                null,
                null,
                List.of(
                        new LinhaAlocacaoCulturaRequest("Cobertura", new BigDecimal("0.2"), new BigDecimal("365"), null, TratamentoCargaAlocacao.DONATE_LOADS),
                        new LinhaAlocacaoCulturaRequest("Soja", new BigDecimal("0.2"), new BigDecimal("365"), null, TratamentoCargaAlocacao.RECEIVE_LOADS),
                        new LinhaAlocacaoCulturaRequest("Milho", new BigDecimal("0.4"), new BigDecimal("365"), null, TratamentoCargaAlocacao.RECEIVE_LOADS)
                )
        ));

        assertThat(resultado.exigir("Cobertura").fatorAlocacao()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("0.333333333333");
        assertThat(resultado.exigir("Milho").fatorAlocacao()).isEqualByComparingTo("0.666666666667");
    }

    @Test
    void mantemCargaDoadaComFatorZeroQuandoNaoExisteCulturaReceptora() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ONE,
                null,
                null,
                List.of(
                        new LinhaAlocacaoCulturaRequest("Cobertura", new BigDecimal("0.5"), new BigDecimal("125"), null, TratamentoCargaAlocacao.DONATE_LOADS),
                        new LinhaAlocacaoCulturaRequest("Soja", new BigDecimal("0.5"), new BigDecimal("125"), null, TratamentoCargaAlocacao.NEUTRAL)
                )
        ));

        assertThat(resultado.exigir("Cobertura").fatorAlocacao()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("0.171232876712");
    }

    @Test
    void preservaCargasSobrepostasMesmoQuandoASomaUltrapassaUm() {
        ResultadoAlocacaoCulturas resultado = calculadora.calcular(new SistemaAlocacaoCulturasRequest(
                BigDecimal.ONE,
                null,
                null,
                List.of(
                        new LinhaAlocacaoCulturaRequest("Soja", BigDecimal.ONE, new BigDecimal("274"), null, TratamentoCargaAlocacao.NEUTRAL),
                        new LinhaAlocacaoCulturaRequest("Milho", BigDecimal.ONE, new BigDecimal("274"), null, TratamentoCargaAlocacao.NEUTRAL)
                )
        ));

        assertThat(resultado.exigir("Soja").fatorAlocacao()).isEqualByComparingTo("0.750684931507");
        assertThat(resultado.exigir("Milho").fatorAlocacao()).isEqualByComparingTo("0.750684931507");
    }
}
