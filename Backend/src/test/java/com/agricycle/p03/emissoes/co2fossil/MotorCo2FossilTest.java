package com.agricycle.p03.emissoes.co2fossil;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorCo2FossilTest {

    private final MotorCo2Fossil motor = new MotorCo2Fossil();

    @Test
    void calculaCo2FossilDeCalcarioUreiaUanEUas() {
        Co2FossilResultado resultado = motor.calcular(new EntradaCo2FossilRequest(
                new BigDecimal("1000"),
                new BigDecimal("100"),
                new BigDecimal("50"),
                new BigDecimal("138.08"),
                new BigDecimal("192.2")
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.componentes().calcarioNaoDolomiticoKgCo2()).isEqualByComparingTo(new BigDecimal("440.000000"));
        assertThat(resultado.componentes().calcarioDolomiticoKgCo2()).isEqualByComparingTo(new BigDecimal("47.666667"));
        assertThat(resultado.componentes().ureiaKgCo2()).isEqualByComparingTo(new BigDecimal("36.666667"));
        assertThat(resultado.componentes().uanKgCo2()).isEqualByComparingTo(new BigDecimal("44.000000"));
        assertThat(resultado.componentes().uasKgCo2()).isEqualByComparingTo(new BigDecimal("44.000000"));
        assertThat(resultado.carbonoEmitidoKgC()).isEqualByComparingTo(new BigDecimal("167.000000"));
        assertThat(resultado.co2FossilKg()).isEqualByComparingTo(new BigDecimal("612.333333"));
        assertThat(resultado.co2FossilKgHa()).isEqualByComparingTo(new BigDecimal("61.233333"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("0.850463"));
    }

    @Test
    void trataCamposAusentesComoZero() {
        Co2FossilResultado resultado = motor.calcular(new EntradaCo2FossilRequest(
                null,
                null,
                new BigDecimal("50"),
                null,
                null
        ), new BigDecimal("2"), new BigDecimal("50"));

        assertThat(resultado.componentes().ureiaKgCo2()).isEqualByComparingTo(new BigDecimal("36.666667"));
        assertThat(resultado.co2FossilKg()).isEqualByComparingTo(new BigDecimal("36.666667"));
        assertThat(resultado.co2FossilKgHa()).isEqualByComparingTo(new BigDecimal("18.333333"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("0.366667"));
    }

    @Test
    void rejeitaQuantidadesNegativas() {
        assertThatThrownBy(() -> motor.calcular(new EntradaCo2FossilRequest(
                new BigDecimal("-1"),
                null,
                null,
                null,
                null
        ), BigDecimal.ONE, BigDecimal.ONE))
                .hasMessageContaining("Calcário não dolomítico (kg)");
    }
}
