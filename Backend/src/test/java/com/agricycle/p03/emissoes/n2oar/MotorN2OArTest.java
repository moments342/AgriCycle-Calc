package com.agricycle.p03.emissoes.n2oar;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorN2OArTest {

    private final MotorN2OAr motor = new MotorN2OAr();

    @Test
    void calculaN2ODiretoEIndiretoComFcrInformadoDiretamente() {
        N2OArResultado resultado = motor.calcular(new EntradaN2OArRequest(
                new BigDecimal("1000"),
                new BigDecimal("200"),
                new BigDecimal("50"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("1.5"),
                new BigDecimal("10"),
                new BigDecimal("2"),
                TipoSoloOrganicoN2OAr.GRASSLAND,
                new BigDecimal("100"),
                new BigDecimal("50"),
                new BigDecimal("34"),
                new BigDecimal("17"),
                new BigDecimal("200"),
                null,
                new BigDecimal("620")
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("n2o-ar-ipcc-2019-adaptado-v2");
        assertThat(resultado.origemNitrogenioResiduosCultura()).isEqualTo("INFORMADO");
        assertThat(resultado.nitrogenioMineralizadoSoloKgN()).isEqualByComparingTo(new BigDecimal("150.000000"));
        assertThat(resultado.n2oNInsumosKg()).isEqualByComparingTo(new BigDecimal("14.000000"));
        assertThat(resultado.n2oNSolosOrganicosKg()).isEqualByComparingTo(new BigDecimal("10.000000"));
        assertThat(resultado.n2oNPastejoKg()).isEqualByComparingTo(new BigDecimal("0.550000"));
        assertThat(resultado.n2oDiretoKg()).isEqualByComparingTo(new BigDecimal("38.578571"));
        assertThat(resultado.fracGasf()).isEqualByComparingTo(new BigDecimal("0.039664"));
        assertThat(resultado.fracGasm()).isEqualByComparingTo(new BigDecimal("0.081160"));
        assertThat(resultado.nitrogenioPastejoIndiretoKgN()).isEqualByComparingTo(new BigDecimal("150.000000"));
        assertThat(resultado.n2oNDeposicaoAtmosfericaKg()).isEqualByComparingTo(new BigDecimal("0.873960"));
        assertThat(resultado.n2oNLixiviacaoEscoamentoKg()).isEqualByComparingTo(new BigDecimal("1.540000"));
        assertThat(resultado.n2oIndiretoKg()).isEqualByComparingTo(new BigDecimal("3.793366"));
        assertThat(resultado.n2oTotalKg()).isEqualByComparingTo(new BigDecimal("42.371937"));
        assertThat(resultado.n2oTotalKgHa()).isEqualByComparingTo(new BigDecimal("4.237194"));
        assertThat(resultado.n2oPorToneladaKg()).isEqualByComparingTo(new BigDecimal("0.058850"));
        assertThat(resultado.detalhes()).hasSize(3);
        assertThat(resultado.alertas()).anyMatch(alerta -> alerta.contains("0,21"));
    }

    @Test
    void calculaNitrogenioDeResiduosDeCulturaPelaTabelaFcr() {
        N2OArResultado resultado = motor.calcular(new EntradaN2OArRequest(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                null,
                PerfilFcrCultura.MAIZE,
                new BigDecimal("10000"),
                null,
                new BigDecimal("0.2"),
                new BigDecimal("2"),
                new BigDecimal("10"),
                TipoResiduoCombustaoN2OAr.MAIZE_RESIDUES,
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

        assertThat(resultado.origemNitrogenioResiduosCultura()).isEqualTo("FCR_DATA");
        assertThat(resultado.nitrogenioResiduosCulturaKgN()).isEqualByComparingTo(new BigDecimal("60.204000"));
        assertThat(resultado.n2oNInsumosKg()).isEqualByComparingTo(new BigDecimal("0.602040"));
        assertThat(resultado.n2oDiretoKg()).isEqualByComparingTo(new BigDecimal("0.946063"));
        assertThat(resultado.n2oTotalKg()).isEqualByComparingTo(new BigDecimal("0.946063"));
    }

    @Test
    void zeraFsomQuandoRelacaoCnNaoFoiInformada() {
        N2OArResultado resultado = motor.calcular(new EntradaN2OArRequest(
                null,
                null,
                new BigDecimal("10"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("2"),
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

        assertThat(resultado.nitrogenioMineralizadoSoloKgN()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.n2oDiretoKg()).isEqualByComparingTo(new BigDecimal("0.157143"));
    }

    @Test
    void rejeitaEntradaNegativa() {
        assertThatThrownBy(() -> motor.calcular(new EntradaN2OArRequest(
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
                null,
                null,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72")))
                .hasMessageContaining("Nitrogênio dos fertilizantes minerais (kg N)");
    }
}
