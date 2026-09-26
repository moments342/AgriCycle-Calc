package com.agricycle.p03.emissoes.fosforoagua;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorFosforoAguaTest {

    private final MotorFosforoAgua motor = new MotorFosforoAgua();

    @Test
    void calculaFosforoParaAguaComSoloErodidoMedidoEPadroesDaPlanilha() {
        FosforoAguaResultado resultado = motor.calcular(new EntradaFosforoAguaRequest(
                new BigDecimal("1000"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("fosforo-agua-wfldb-br");
        assertThat(resultado.origemSoloErodido()).isEqualTo("MEDIDO");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("1000.000000"));
        assertThat(resultado.teorFosforoTopsoilKgPKgSolo()).isEqualByComparingTo(new BigDecimal("0.000550"));
        assertThat(resultado.origemTeorFosforoTopsoil()).isEqualTo("PADRAO_WFLDB_BR");
        assertThat(resultado.fatorEnriquecimentoFosforo()).isEqualByComparingTo(new BigDecimal("1.860000"));
        assertThat(resultado.fracaoSoloErodidoChegaRio()).isEqualByComparingTo(new BigDecimal("0.200000"));
        assertThat(resultado.fosforoAguaKgPHaAno()).isEqualByComparingTo(new BigDecimal("0.204600"));
        assertThat(resultado.fosforoAguaKgPTalhaoAno()).isEqualByComparingTo(new BigDecimal("2.046000"));
        assertThat(resultado.porToneladaKgP()).isEqualByComparingTo(new BigDecimal("0.002842"));
        assertThat(resultado.detalhes()).hasSize(1);
    }

    @Test
    void calculaSoloErodidoPorFatoresDeErosaoQuandoNaoHaMedicao() {
        FosforoAguaResultado resultado = motor.calcular(new EntradaFosforoAguaRequest(
                null,
                null,
                null,
                null,
                new BigDecimal("0.02"),
                new BigDecimal("1.5"),
                new BigDecimal("0.3"),
                new BigDecimal("0.4"),
                null,
                new BigDecimal("500")
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.origemSoloErodido()).isEqualTo("FATORES_EROSAO");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("900.000000"));
        assertThat(resultado.fatorPraticaConservacionista()).isEqualByComparingTo(new BigDecimal("0.500000"));
        assertThat(resultado.fosforoAguaKgPHaAno()).isEqualByComparingTo(new BigDecimal("0.184140"));
        assertThat(resultado.fosforoAguaKgPTalhaoAno()).isEqualByComparingTo(new BigDecimal("1.841400"));
        assertThat(resultado.porToneladaKgP()).isEqualByComparingTo(new BigDecimal("0.002558"));
    }

    @Test
    void calculaSoloErodidoComFatoresRegionaisQuandoFatoresManuaisEstaoVazios() {
        FosforoAguaResultado resultado = motor.calcular(new EntradaFosforoAguaRequest(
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
                "AGRESTE ALAGOANO"
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.origemSoloErodido()).isEqualTo("FATORES_EROSAO_REGIONAL");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("246.886241"));
        assertThat(resultado.kErodibilidade()).isEqualByComparingTo(new BigDecimal("0.018070"));
        assertThat(resultado.lsDeclividade()).isEqualByComparingTo(new BigDecimal("0.906953"));
        assertThat(resultado.c1FatorCultura()).isEqualByComparingTo(new BigDecimal("0.103631"));
        assertThat(resultado.c2FatorPreparoSolo()).isEqualByComparingTo(new BigDecimal("0.103631"));
        assertThat(resultado.rErosividade()).isEqualByComparingTo(new BigDecimal("2805.432721"));
        assertThat(resultado.fosforoAguaKgPHaAno()).isEqualByComparingTo(new BigDecimal("0.050513"));
    }

    @Test
    void rejeitaValoresNegativos() {
        assertThatThrownBy(() -> motor.calcular(new EntradaFosforoAguaRequest(
                new BigDecimal("-1"),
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
                .hasMessageContaining("Solo erodido medido (kg/ha/ano)");
    }
}
