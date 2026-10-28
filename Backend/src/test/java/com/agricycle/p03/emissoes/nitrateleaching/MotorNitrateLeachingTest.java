package com.agricycle.p03.emissoes.nitrateleaching;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorNitrateLeachingTest {

    private final MotorNitrateLeaching motor = new MotorNitrateLeaching();

    @Test
    void calculaLixiviacaoDiretaComplementoDeResiduosETotalTecnico() {
        NitrateLeachingResultado resultado = motor.calcular(new EntradaNitrateLeachingRequest(
                new BigDecimal("100"),
                new BigDecimal("900"),
                new BigDecimal("20"),
                new BigDecimal("1.5"),
                new BigDecimal("39"),
                new BigDecimal("80"),
                null,
                new BigDecimal("100"),
                new BigDecimal("10"),
                null,
                new BigDecimal("5"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("20"),
                new BigDecimal("30"),
                new BigDecimal("100"),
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
                new BigDecimal("10")
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.versaoMotor()).isEqualTo("nitrate-leaching-sqcb-no3-wfldb-br-v2-sem-pastejo");
        assertThat(resultado.aguaAnualMmAno()).isEqualByComparingTo(new BigDecimal("1000.000000"));
        assertThat(resultado.suprimentoNitrogenioKgNHa()).isEqualByComparingTo(new BigDecimal("157.000000"));
        assertThat(resultado.origemSuprimentoNitrogenio()).isEqualTo("INSUMOS_PONDERADOS");
        assertThat(resultado.carbonoOrganicoPercentual()).isEqualByComparingTo(new BigDecimal("1.000000"));
        assertThat(resultado.nitrogenioOrganicoSoloKgNHa()).isEqualByComparingTo(new BigDecimal("4116.666667"));
        assertThat(resultado.nitratoLixiviadoDiretoKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("174.162675"));
        assertThat(resultado.nitrogenioMineralizadoSoloKgNHa()).isEqualByComparingTo(new BigDecimal("150.000000"));
        assertThat(resultado.nitrogenioPastejoKgNHa()).isZero();
        assertThat(resultado.nitratoResiduosSoloKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("212.571429"));
        assertThat(resultado.nitratoTotalTecnicoKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("386.734103"));
        assertThat(resultado.nitratoLciKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("174.162675"));
        assertThat(resultado.nitratoTotalTecnicoKgNo3TalhaoAno()).isEqualByComparingTo(new BigDecimal("3867.341032"));
        assertThat(resultado.nitratoTotalTecnicoPorToneladaKgNo3()).isEqualByComparingTo(new BigDecimal("5.371307"));
        assertThat(resultado.detalhes()).hasSize(3);
    }

    @Test
    void pastejoAusentePositivoOuNegativoNaoAlteraNenhumaSaida() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var dados = mapper.createObjectNode().put("precipitacaoMmAno", "900").put("teorArgilaPercentual", "20")
                .put("profundidadeRaizM", "1.5").put("carbonoOrganicoSolo", "39")
                .put("nitrogenioMineralKgNHa", "100").put("nitrogenioResiduosCulturaKgNHa", "50");
        var esperado = motor.calcular(mapper.treeToValue(dados, EntradaNitrateLeachingRequest.class), BigDecimal.TEN, BigDecimal.ONE);
        for (String valor : java.util.List.of("0", "150", "-100", "999999999999999999999")) {
            var legado = dados.deepCopy().put("nitrogenioPastejoKgNHa", valor);
            assertThat(motor.calcular(mapper.treeToValue(legado, EntradaNitrateLeachingRequest.class), BigDecimal.TEN, BigDecimal.ONE))
                    .as(valor).isEqualTo(esperado);
        }
    }

    @Test
    void calculaNitrogenioDeResiduosDeCulturaPelaTabelaFcr() {
        NitrateLeachingResultado resultado = motor.calcular(new EntradaNitrateLeachingRequest(
                null,
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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
                PerfilFcrCultura.MAIZE,
                new BigDecimal("10000"),
                null,
                new BigDecimal("0.2"),
                new BigDecimal("2"),
                new BigDecimal("10"),
                TipoResiduoCombustaoNitrateLeaching.MAIZE_RESIDUES,
                null,
                null,
                null
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.origemNitrogenioResiduosCultura()).isEqualTo("FCR_DATA");
        assertThat(resultado.nitrogenioResiduosCulturaKgNHa()).isEqualByComparingTo(new BigDecimal("60.204000"));
        assertThat(resultado.nitratoLixiviadoDiretoKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(resultado.nitratoResiduosSoloKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("63.988251"));
        assertThat(resultado.nitratoTotalTecnicoKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("63.988251"));
    }

    @Test
    void usaPrecipitacaoArgilaECarbonoOrganicoRegionaisQuandoEntradasManuaisEstaoVazias() {
        NitrateLeachingResultado resultado = motor.calcular(new EntradaNitrateLeachingRequest(
                new BigDecimal("100"),
                null,
                null,
                new BigDecimal("1.5"),
                null,
                new BigDecimal("80"),
                new BigDecimal("157"),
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
                null,
                null,
                null,
                null,
                null,
                "AGRESTE ALAGOANO"
        ), new BigDecimal("10"), new BigDecimal("72"));

        assertThat(resultado.precipitacaoMmAno()).isEqualByComparingTo(new BigDecimal("877.526316"));
        assertThat(resultado.aguaAnualMmAno()).isEqualByComparingTo(new BigDecimal("977.526316"));
        assertThat(resultado.teorArgilaPercentual()).isEqualByComparingTo(new BigDecimal("34.222222"));
        assertThat(resultado.carbonoOrganicoSolo()).isEqualByComparingTo(new BigDecimal("30.240471"));
        assertThat(resultado.carbonoOrganicoPercentual()).isEqualByComparingTo(new BigDecimal("0.775397"));
        assertThat(resultado.nitrogenioOrganicoSoloKgNHa()).isEqualByComparingTo(new BigDecimal("3192.049768"));
        assertThat(resultado.nitratoLixiviadoDiretoKgNo3HaAno()).isEqualByComparingTo(new BigDecimal("135.382942"));
    }

    @Test
    void rejeitaEntradaNegativa() {
        assertThatThrownBy(() -> motor.calcular(new EntradaNitrateLeachingRequest(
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
                .hasMessageContaining("Irrigação anual (mm/ano)");
    }
}
