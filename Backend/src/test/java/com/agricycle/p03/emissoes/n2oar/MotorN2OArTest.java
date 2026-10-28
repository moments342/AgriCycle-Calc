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

        assertThat(resultado.versaoMotor()).isEqualTo("n2o-ar-ipcc-2019-adaptado-v4-sem-pastejo-solos-organicos");
        assertThat(resultado.origemNitrogenioResiduosCultura()).isEqualTo("INFORMADO");
        assertThat(resultado.nitrogenioMineralizadoSoloKgN()).isEqualByComparingTo(new BigDecimal("150.000000"));
        assertThat(resultado.n2oNInsumosKg()).isEqualByComparingTo(new BigDecimal("14.000000"));
        assertThat(resultado.n2oNSolosOrganicosKg()).isZero();
        assertThat(resultado.fatorEmissaoSoloOrganico()).isZero();
        assertThat(resultado.n2oNPastejoKg()).isZero();
        assertThat(resultado.n2oDiretoKg()).isEqualByComparingTo(new BigDecimal("22.000000"));
        assertThat(resultado.fracGasf()).isEqualByComparingTo(new BigDecimal("0.039664"));
        assertThat(resultado.fracGasm()).isEqualByComparingTo(new BigDecimal("0.081160"));
        assertThat(resultado.nitrogenioPastejoIndiretoKgN()).isZero();
        assertThat(resultado.n2oNDeposicaoAtmosfericaKg()).isEqualByComparingTo(new BigDecimal("0.558960"));
        assertThat(resultado.n2oNLixiviacaoEscoamentoKg()).isEqualByComparingTo(new BigDecimal("1.540000"));
        assertThat(resultado.n2oIndiretoKg()).isEqualByComparingTo(new BigDecimal("3.298366"));
        assertThat(resultado.n2oTotalKg()).isEqualByComparingTo(new BigDecimal("25.298366"));
        assertThat(resultado.n2oTotalKgHa()).isEqualByComparingTo(new BigDecimal("2.529837"));
        assertThat(resultado.n2oPorToneladaKg()).isEqualByComparingTo(new BigDecimal("0.035137"));
        assertThat(resultado.detalhes()).hasSize(3);
        assertThat(resultado.alertas()).noneMatch(alerta -> alerta.toLowerCase().contains("pastejo"));
    }

    @Test
    void solosOrganicosAusentesPositivosOuNegativosNaoAlteramNenhumaSaida() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var dados = mapper.createObjectNode().put("nitrogenioFertilizantesMineraisKgN", "100")
                .put("nitrogenioResiduosCulturaKgN", "50").put("emissaoNh3MineralKg", "17");
        var esperado = motor.calcular(mapper.treeToValue(dados, EntradaN2OArRequest.class), BigDecimal.TEN, BigDecimal.ONE);
        for (var tipo : TipoSoloOrganicoN2OAr.values()) {
            for (String area : java.util.List.of("0", "150", "-100", "999999999999999999999")) {
                var legado = dados.deepCopy().put("areaSoloOrganicoHa", area).put("tipoSoloOrganico", tipo.name());
                assertThat(motor.calcular(mapper.treeToValue(legado, EntradaN2OArRequest.class), BigDecimal.TEN, BigDecimal.ONE))
                        .as(tipo + ": " + area).isEqualTo(esperado);
            }
        }
    }

    @Test
    void pastejoAusentePositivoOuNegativoNaoAlteraNenhumaSaida() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var dados = mapper.createObjectNode().put("nitrogenioFertilizantesMineraisKgN", "100")
                .put("nitrogenioResiduosCulturaKgN", "50").put("emissaoNh3MineralKg", "17");
        var esperado = motor.calcular(mapper.treeToValue(dados, EntradaN2OArRequest.class), BigDecimal.TEN, BigDecimal.ONE);
        for (String campo : java.util.List.of("nitrogenioUrinaEstercoCppKgN", "nitrogenioUrinaEstercoSoKgN", "nitrogenioPastejoIndiretoKgN")) {
            for (String valor : java.util.List.of("0", "150", "-100", "999999999999999999999")) {
                var legado = dados.deepCopy().put(campo, valor);
                assertThat(motor.calcular(mapper.treeToValue(legado, EntradaN2OArRequest.class), BigDecimal.TEN, BigDecimal.ONE))
                        .as(campo + "=" + valor).isEqualTo(esperado);
            }
        }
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
