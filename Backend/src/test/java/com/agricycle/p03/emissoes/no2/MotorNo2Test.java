package com.agricycle.p03.emissoes.no2;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorNo2Test {

    private final MotorNo2 motor = new MotorNo2();

    @Test
    void calculaNo2SubtraindoAmoniaConvertidaParaNitrogenio() {
        No2Resultado resultado = motor.calcular(new EntradaNo2Request(
                new BigDecimal("100"),
                new BigDecimal("10"),
                new BigDecimal("5"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("20"),
                null,
                new BigDecimal("100"),
                null,
                new BigDecimal("10"),
                new BigDecimal("5"),
                new BigDecimal("3")
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("no2-wfldb-2019-br");
        assertThat(resultado.nitrogenioMineralKgNHa()).isEqualByComparingTo(new BigDecimal("100.000000"));
        assertThat(resultado.nitrogenioVinhacaKgNHa()).isEqualByComparingTo(new BigDecimal("38.000000"));
        assertThat(resultado.origemNitrogenioVinhaca()).isEqualTo("VOLUME_TEORE_PADRAO");
        assertThat(resultado.nitrogenioOrganicoKgNHa()).isEqualByComparingTo(new BigDecimal("73.000000"));
        assertThat(resultado.nitrogenioAplicadoTotalKgNHa()).isEqualByComparingTo(new BigDecimal("173.000000"));
        assertThat(resultado.amoniaTotalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("18.000000"));
        assertThat(resultado.nitrogenioVolatilizadoComoNh3NKgNHa()).isEqualByComparingTo(new BigDecimal("14.823529"));
        assertThat(resultado.nitrogenioBaseNo2KgNHa()).isEqualByComparingTo(new BigDecimal("158.176471"));
        assertThat(resultado.emissaoNoxNKgNHa()).isEqualByComparingTo(new BigDecimal("1.898118"));
        assertThat(resultado.emissaoNo2KgHa()).isEqualByComparingTo(new BigDecimal("6.236672"));
        assertThat(resultado.emissaoNo2KgTalhao()).isEqualByComparingTo(new BigDecimal("62.366723"));
        assertThat(resultado.emissaoNo2PorToneladaKg()).isEqualByComparingTo(new BigDecimal("0.086620"));
        assertThat(resultado.detalhes()).hasSize(3);
    }

    @Test
    void usaNitrogenioDiretoDaVinhacaQuandoInformado() {
        No2Resultado resultado = motor.calcular(new EntradaNo2Request(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("12"),
                new BigDecimal("100"),
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.nitrogenioVinhacaKgNHa()).isEqualByComparingTo(new BigDecimal("12.000000"));
        assertThat(resultado.origemNitrogenioVinhaca()).isEqualTo("INFORMADO");
        assertThat(resultado.nitrogenioOrganicoKgNHa()).isEqualByComparingTo(new BigDecimal("12.000000"));
        assertThat(resultado.emissaoNo2KgHa()).isEqualByComparingTo(new BigDecimal("0.473143"));
        assertThat(resultado.alertas()).contains("A Amônia não foi informada. O cálculo de NO2 foi feito sem descontar o nitrogênio volatilizado como NH3. Confira essa ausência antes de usar o resultado.");
    }

    @Test
    void rejeitaEntradaNegativa() {
        assertThatThrownBy(() -> motor.calcular(new EntradaNo2Request(
                new BigDecimal("-1"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("Nitrogênio mineral (kg N/ha)");
    }
}
