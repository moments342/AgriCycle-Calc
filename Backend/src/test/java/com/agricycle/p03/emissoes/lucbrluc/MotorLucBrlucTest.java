package com.agricycle.p03.emissoes.lucbrluc;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorLucBrlucTest {

    private final MotorLucBrluc motor = new MotorLucBrluc();

    @Test
    void converteTaxaExternaBrlucParaKgCo2PorHectareTalhaoETonelada() {
        LucBrlucResultado resultado = motor.calcular(new EntradaLucBrlucRequest(
                new BigDecimal("1.23"),
                "BRLUC",
                "2020-2040",
                "Cana-de-acucar",
                "Ribeirao Preto/SP"
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("luc-brluc-v1");
        assertThat(resultado.emissaoLucTco2HaAno()).isEqualByComparingTo(new BigDecimal("1.230000"));
        assertThat(resultado.co2LucKgHaAno()).isEqualByComparingTo(new BigDecimal("1230.000000"));
        assertThat(resultado.co2LucKgTalhaoAno()).isEqualByComparingTo(new BigDecimal("12300.000000"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("17.083333"));
        assertThat(resultado.fonteLuc()).isEqualTo("BRLUC");
        assertThat(resultado.detalhes()).hasSize(1);
    }

    @Test
    void trataValorAusenteComoZeroComoNaPlanilha() {
        LucBrlucResultado resultado = motor.calcular(new EntradaLucBrlucRequest(
                null,
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.emissaoLucTco2HaAno()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(resultado.co2LucKgHaAno()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(resultado.co2LucKgTalhaoAno()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("0.000000"));
    }

    @Test
    void taxaPositivaSemCitacaoPreservaOsDemaisMetadados() {
        var resultado = motor.calcular(new EntradaLucBrlucRequest(
                new BigDecimal("1.23"),
                "",
                "2020-2040",
                "Cana-de-acucar",
                "Ribeirao Preto/SP"
        ), new BigDecimal("10"), new BigDecimal("72"));
        assertThat(resultado.co2LucKgTalhaoAno()).isEqualByComparingTo("12300");
        assertThat(resultado.fonteLuc()).isNull();
    }

    @Test
    void rejeitaTaxaNegativa() {
        assertThatThrownBy(() -> motor.calcular(new EntradaLucBrlucRequest(
                new BigDecimal("-0.1"),
                "BRLUC",
                "2020-2040",
                "Cana-de-acucar",
                "Ribeirao Preto/SP"
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("Taxa de mudança de uso da terra (t CO₂/ha/ano)");
    }
}
