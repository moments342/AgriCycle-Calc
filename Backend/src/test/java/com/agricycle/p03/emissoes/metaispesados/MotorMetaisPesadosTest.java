package com.agricycle.p03.emissoes.metaispesados;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorMetaisPesadosTest {

    private final MotorMetaisPesados motor = new MotorMetaisPesados();

    @Test
    void calculaErosaoParaAguaComSoloErodidoMedidoEConstantesDaPlanilha() {
        MetaisPesadosResultado resultado = motor.calcular(new EntradaMetaisPesadosRequest(
                new BigDecimal("1000"),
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
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("metais-pesados-salca-wfldb-br");
        assertThat(resultado.origemSoloErodido()).isEqualTo("MEDIDO");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("1000.000000"));
        assertThat(resultado.fatorAcumulacao()).isEqualByComparingTo(new BigDecimal("1.860000"));
        assertThat(resultado.fatorErosaoAteAgua()).isEqualByComparingTo(new BigDecimal("0.200000"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cd()).isEqualByComparingTo(new BigDecimal("0.000162"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cu()).isEqualByComparingTo(new BigDecimal("0.016405"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().pb()).isEqualByComparingTo(new BigDecimal("0.006929"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cr()).isEqualByComparingTo(new BigDecimal("0.023343"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().hg()).isEqualByComparingTo(new BigDecimal("0.000019"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().as()).isEqualByComparingTo(new BigDecimal("0.002390"));
        assertThat(resultado.erosaoAguaSuperficialKgTalhaoAno().cu()).isEqualByComparingTo(new BigDecimal("0.164052"));
        assertThat(resultado.erosaoAguaSuperficialPorToneladaKg().cu()).isEqualByComparingTo(new BigDecimal("0.000228"));
        assertThat(resultado.detalhes()).hasSize(2);
    }

    @Test
    void calculaSaldoNoSoloComEntradasAgregadasERetiradaPelaColheita() {
        MetaisPesadosValores entradaMineral = new MetaisPesadosValores(
                new BigDecimal("10"),
                new BigDecimal("20"),
                new BigDecimal("30"),
                new BigDecimal("40"),
                new BigDecimal("5"),
                new BigDecimal("8")
        );
        MetaisPesadosValores entradaManure = new MetaisPesadosValores(
                new BigDecimal("5"),
                new BigDecimal("7"),
                new BigDecimal("3"),
                new BigDecimal("2"),
                BigDecimal.ONE,
                BigDecimal.ZERO
        );
        MetaisPesadosValores teorCrop = new MetaisPesadosValores(
                new BigDecimal("0.10"),
                new BigDecimal("1.50"),
                new BigDecimal("0.20"),
                new BigDecimal("0.05"),
                new BigDecimal("0.01"),
                null
        );

        MetaisPesadosResultado resultado = motor.calcular(new EntradaMetaisPesadosRequest(
                BigDecimal.ZERO,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                entradaMineral,
                entradaManure,
                new BigDecimal("100"),
                teorCrop,
                "Analise de tecido vegetal"
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.soloAgricolaKgHaAno().cd()).isEqualByComparingTo(new BigDecimal("0.000005"));
        assertThat(resultado.soloAgricolaKgHaAno().cu()).isEqualByComparingTo(new BigDecimal("-0.000123"));
        assertThat(resultado.soloAgricolaKgHaAno().pb()).isEqualByComparingTo(new BigDecimal("0.000013"));
        assertThat(resultado.soloAgricolaKgHaAno().cr()).isEqualByComparingTo(new BigDecimal("0.000037"));
        assertThat(resultado.soloAgricolaKgHaAno().hg()).isEqualByComparingTo(new BigDecimal("0.000005"));
        assertThat(resultado.soloAgricolaKgHaAno().as()).isEqualByComparingTo(new BigDecimal("0.000008"));
        assertThat(resultado.soloAgricolaKgTalhaoAno().cu()).isEqualByComparingTo(new BigDecimal("-0.001230"));
        assertThat(resultado.soloAgricolaPorToneladaKg().cu()).isEqualByComparingTo(new BigDecimal("-0.000002"));
    }

    @Test
    void calculaSoloErodidoPorFatoresQuandoNaoHaMedicao() {
        MetaisPesadosResultado resultado = motor.calcular(new EntradaMetaisPesadosRequest(
                null,
                new BigDecimal("0.02"),
                new BigDecimal("1.5"),
                new BigDecimal("0.3"),
                new BigDecimal("0.4"),
                null,
                new BigDecimal("500"),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.origemSoloErodido()).isEqualTo("FATORES_EROSAO");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("900.000000"));
        assertThat(resultado.fatorPraticaConservacionista()).isEqualByComparingTo(new BigDecimal("0.500000"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cu()).isEqualByComparingTo(new BigDecimal("0.014765"));
    }

    @Test
    void calculaErosaoComFatoresRegionaisQuandoFatoresManuaisEstaoVazios() {
        MetaisPesadosResultado resultado = motor.calcular(new EntradaMetaisPesadosRequest(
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
                "AGRESTE ALAGOANO"
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.origemSoloErodido()).isEqualTo("FATORES_EROSAO_REGIONAL");
        assertThat(resultado.soloErodidoKgHaAno()).isEqualByComparingTo(new BigDecimal("246.886241"));
        assertThat(resultado.kErodibilidade()).isEqualByComparingTo(new BigDecimal("0.018070"));
        assertThat(resultado.lsDeclividade()).isEqualByComparingTo(new BigDecimal("0.906953"));
        assertThat(resultado.c1FatorCultura()).isEqualByComparingTo(new BigDecimal("0.103631"));
        assertThat(resultado.c2FatorPreparoSolo()).isEqualByComparingTo(new BigDecimal("0.103631"));
        assertThat(resultado.rErosividade()).isEqualByComparingTo(new BigDecimal("2805.432721"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cd()).isEqualByComparingTo(new BigDecimal("0.000040"));
        assertThat(resultado.erosaoAguaSuperficialKgHaAno().cu()).isEqualByComparingTo(new BigDecimal("0.004050"));
    }

    @Test
    void rejeitaEntradaNegativaMesmoQuandoResultadoNoSoloPoderiaSerNegativo() {
        assertThatThrownBy(() -> motor.calcular(new EntradaMetaisPesadosRequest(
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
                null
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("Solo erodido medido (kg/ha/ano)");
    }
}
