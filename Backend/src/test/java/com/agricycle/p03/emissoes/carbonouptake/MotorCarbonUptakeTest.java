package com.agricycle.p03.emissoes.carbonouptake;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorCarbonUptakeTest {

    private final MotorCarbonUptake motor = new MotorCarbonUptake();

    @Test
    void calculaCapturaComFracaoDryDaTabelaFcrECarbonoPadrao() {
        CarbonUptakeResultado resultado = motor.calcular(new EntradaCarbonUptakeRequest(
                PerfilFcrCultura.MAIZE,
                new BigDecimal("10000"),
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.fracaoMateriaSeca()).isEqualByComparingTo(new BigDecimal("0.870000"));
        assertThat(resultado.fracaoMateriaSecaOrigem()).isEqualTo("FCR_DATA");
        assertThat(resultado.fracaoCarbonoMateriaSeca()).isEqualByComparingTo(new BigDecimal("0.475000"));
        assertThat(resultado.fracaoCarbonoOrigem()).isEqualTo("PADRAO_WFLDB_2019");
        assertThat(resultado.rendimentoMateriaSecaKgHa()).isEqualByComparingTo(new BigDecimal("8700.000000"));
        assertThat(resultado.carbonoMateriaSecaKgHa()).isEqualByComparingTo(new BigDecimal("4132.500000"));
        assertThat(resultado.co2CapturadoKgHa()).isEqualByComparingTo(new BigDecimal("15152.500000"));
        assertThat(resultado.co2CapturadoKgTalhao()).isEqualByComparingTo(new BigDecimal("151525.000000"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("210.451389"));
    }

    @Test
    void calculaCapturaComFracoesManuaisSemCulturaFcr() {
        CarbonUptakeResultado resultado = motor.calcular(new EntradaCarbonUptakeRequest(
                null,
                new BigDecimal("1000"),
                new BigDecimal("0.2"),
                new BigDecimal("0.5")
        ), new BigDecimal("2"), new BigDecimal("50"));

        assertThat(resultado.fracaoMateriaSeca()).isEqualByComparingTo(new BigDecimal("0.200000"));
        assertThat(resultado.fracaoMateriaSecaOrigem()).isEqualTo("MANUAL");
        assertThat(resultado.fracaoCarbonoMateriaSeca()).isEqualByComparingTo(new BigDecimal("0.500000"));
        assertThat(resultado.co2CapturadoKgHa()).isEqualByComparingTo(new BigDecimal("366.666667"));
        assertThat(resultado.co2CapturadoKgTalhao()).isEqualByComparingTo(new BigDecimal("733.333333"));
        assertThat(resultado.porToneladaKgCo2()).isEqualByComparingTo(new BigDecimal("7.333333"));
    }

    @Test
    void exigeFracaoManualQuandoCulturaNaoExisteNaTabelaFcr() {
        assertThatThrownBy(() -> motor.calcular(new EntradaCarbonUptakeRequest(
                null,
                new BigDecimal("10000"),
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("fracao de materia seca manual ou uma cultura FCR");
    }
}
