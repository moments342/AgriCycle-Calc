package com.agricycle.p03.emissoes.biomassaqueimada;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorBiomassaQueimadaTest {

    private final MotorBiomassaQueimada motor = new MotorBiomassaQueimada();

    @Test
    void calculaGasesDeQueimaDeResiduoAgricolaComCo2BiogenicoZerado() {
        BiomassaQueimadaResultado resultado = motor.calcular(new EntradaBiomassaQueimadaRequest(
                new BigDecimal("10"),
                new BigDecimal("1000"),
                TipoResiduoBiomassa.SUGARCANE,
                CategoriaFatorEmissaoBiomassa.AGRICULTURAL_RESIDUES
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.fatorCombustao()).isEqualByComparingTo(new BigDecimal("0.800000"));
        assertThat(resultado.massaQueimadaKg()).isEqualByComparingTo(new BigDecimal("8000.000000"));
        assertThat(resultado.emissoes().co2BiogenicoKg()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(resultado.emissoes().coKg()).isEqualByComparingTo(new BigDecimal("736.000000"));
        assertThat(resultado.emissoes().ch4Kg()).isEqualByComparingTo(new BigDecimal("21.600000"));
        assertThat(resultado.emissoes().n2oKg()).isEqualByComparingTo(new BigDecimal("0.560000"));
        assertThat(resultado.emissoes().noxKg()).isEqualByComparingTo(new BigDecimal("20.000000"));
        assertThat(resultado.detalhes()).hasSize(5);
        assertThat(resultado.alertas()).contains("CO2 biogenico zerado para residuos agricolas conforme formula ativa G212.");
    }

    @Test
    void usaFatorDeCombustaoDoResiduoSelecionado() {
        BiomassaQueimadaResultado resultado = motor.calcular(new EntradaBiomassaQueimadaRequest(
                new BigDecimal("2"),
                new BigDecimal("500"),
                TipoResiduoBiomassa.OTHER_CROPS,
                CategoriaFatorEmissaoBiomassa.AGRICULTURAL_RESIDUES
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.fatorCombustao()).isEqualByComparingTo(new BigDecimal("0.850000"));
        assertThat(resultado.massaQueimadaKg()).isEqualByComparingTo(new BigDecimal("850.000000"));
        assertThat(resultado.emissoes().coKg()).isEqualByComparingTo(new BigDecimal("78.200000"));
    }

    @Test
    void rejeitaAreaQueimadaMaiorQueTalhao() {
        assertThatThrownBy(() -> motor.calcular(new EntradaBiomassaQueimadaRequest(
                new BigDecimal("11"),
                new BigDecimal("1000"),
                TipoResiduoBiomassa.SUGARCANE,
                CategoriaFatorEmissaoBiomassa.AGRICULTURAL_RESIDUES
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("área queimada não pode superar");
    }
}
