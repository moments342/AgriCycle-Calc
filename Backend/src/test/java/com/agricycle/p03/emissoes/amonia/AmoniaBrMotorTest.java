package com.agricycle.p03.emissoes.amonia;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmoniaBrMotorTest {

    private final MotorAmoniaBr motor = new MotorAmoniaBr();

    @Test
    void calculaVinhacaComDefaultBr() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(),
                List.of(new VinhacaEntrada(new BigDecimal("120"), UnidadeAplicacao.M3_HA, null))
        ));

        assertThat(resultado.componentes().vinhacaKgNh3Ha()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(resultado.alertas()).anySatisfy(alerta -> assertThat(alerta).contains("0.38"));
    }

    @Test
    void calculaUreiaWarmHigh() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("7.1")),
                List.of(new FertilizanteMineralEntrada(
                        "UREA",
                        GrupoFertilizante.UREA,
                        new BigDecimal("100"),
                        UnidadeAplicacao.KG_HA,
                        null,
                        new BigDecimal("46")
                )),
                List.of(),
                List.of()
        ));

        assertThat(resultado.componentes().fertilizantesMineraisKgNh3Ha()).isEqualByComparingTo(new BigDecimal("9.660000"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("9.660000"));
    }

    @Test
    void calculaUreiaComPhSeteComoNormal() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("7.0")),
                List.of(new FertilizanteMineralEntrada(
                        "UREA",
                        GrupoFertilizante.UREA,
                        new BigDecimal("100"),
                        UnidadeAplicacao.KG_HA,
                        null,
                        new BigDecimal("46")
                )),
                List.of(),
                List.of()
        ));

        assertThat(resultado.componentes().fertilizantesMineraisKgNh3Ha()).isEqualByComparingTo(new BigDecimal("9.108000"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("9.108000"));
    }

    @Test
    void calculaFertilizanteLiquidoConvertendoLitrosParaKgPorHectare() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("7.1")),
                List.of(new FertilizanteMineralEntrada(
                        "AMMONIUM_NITRATE_AN",
                        GrupoFertilizante.AMMONIUM_NITRATE_AN,
                        new BigDecimal("150"),
                        UnidadeAplicacao.L_HA,
                        new BigDecimal("1200"),
                        new BigDecimal("32")
                )),
                List.of(),
                List.of()
        ));

        assertThat(resultado.componentes().fertilizantesMineraisKgNh3Ha()).isEqualByComparingTo(new BigDecimal("2.361600"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("2.361600"));
    }

    @Test
    void calculaManureCattleStapleComValorDoMd() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(
                        GrupoAnimal.CATTLE,
                        TipoManure.STAPLE_MANURE,
                        new BigDecimal("1"),
                        UnidadeAplicacao.TON_HA,
                        null,
                        new BigDecimal("100")
                )),
                List.of()
        ));

        assertThat(resultado.componentes().manureKgNh3Ha()).isEqualByComparingTo(new BigDecimal("0.683886"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("0.683886"));
    }

    @Test
    void calculaManureLiquidoDePigsComDensidade() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(
                        GrupoAnimal.PIGS,
                        TipoManure.LIQUID_MANURE,
                        new BigDecimal("2"),
                        UnidadeAplicacao.M3_HA,
                        new BigDecimal("1000"),
                        new BigDecimal("100")
                )),
                List.of()
        ));

        assertThat(resultado.componentes().manureKgNh3Ha()).isEqualByComparingTo(new BigDecimal("3.048935"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("3.048935"));
    }

    @Test
    void calculaManureDePoultryComValorDoMd() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(
                        GrupoAnimal.POULTRY,
                        TipoManure.BROILER_MANURE,
                        new BigDecimal("1"),
                        UnidadeAplicacao.TON_HA,
                        null,
                        new BigDecimal("100")
                )),
                List.of()
        ));

        assertThat(resultado.componentes().manureKgNh3Ha()).isEqualByComparingTo(new BigDecimal("6.472143"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("6.472143"));
    }

    @Test
    void zeraManureQuandoFatorSazonalPercentualZero() {
        AmoniaResultado resultado = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(
                        GrupoAnimal.CATTLE,
                        TipoManure.STAPLE_MANURE,
                        new BigDecimal("1"),
                        UnidadeAplicacao.TON_HA,
                        null,
                        BigDecimal.ZERO
                )),
                List.of()
        ));

        assertThat(resultado.componentes().manureKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void converteVinhacaDeLitrosEMilimetrosParaMetroCubicoPorHectare() {
        AmoniaResultado porLitros = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(),
                List.of(new VinhacaEntrada(new BigDecimal("120000"), UnidadeAplicacao.L_HA, null))
        ));
        AmoniaResultado porMilimetros = calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(),
                List.of(new VinhacaEntrada(new BigDecimal("12"), UnidadeAplicacao.MM_LAMINA, null))
        ));

        assertThat(porLitros.componentes().vinhacaKgNh3Ha()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(porMilimetros.componentes().vinhacaKgNh3Ha()).isEqualByComparingTo(new BigDecimal("16.611429"));
    }

    @Test
    void somaComponentesECalculaTotaisPorTalhaoEPorTonelada() {
        AmoniaResultado resultado = motor.calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("7.1")),
                List.of(new FertilizanteMineralEntrada(
                        "UREA",
                        GrupoFertilizante.UREA,
                        new BigDecimal("100"),
                        UnidadeAplicacao.KG_HA,
                        null,
                        new BigDecimal("46")
                )),
                List.of(new ManureEntrada(
                        GrupoAnimal.CATTLE,
                        TipoManure.STAPLE_MANURE,
                        new BigDecimal("1"),
                        UnidadeAplicacao.TON_HA,
                        null,
                        new BigDecimal("100")
                )),
                List.of(new VinhacaEntrada(new BigDecimal("120"), UnidadeAplicacao.M3_HA, null))
        ), new BigDecimal("30"), new BigDecimal("72"));

        assertThat(resultado.componentes().fertilizantesMineraisKgNh3Ha()).isEqualByComparingTo(new BigDecimal("9.660000"));
        assertThat(resultado.componentes().vinhacaKgNh3Ha()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(resultado.componentes().manureKgNh3Ha()).isEqualByComparingTo(new BigDecimal("0.683886"));
        assertThat(resultado.totalKgNh3Ha()).isEqualByComparingTo(new BigDecimal("26.955315"));
        assertThat(resultado.totalKgNh3Talhao()).isEqualByComparingTo(new BigDecimal("808.659450"));
        assertThat(resultado.porToneladaKgNh3()).isEqualByComparingTo(new BigDecimal("0.374379"));
    }

    @Test
    void validaCamposObrigatoriosEEntradasInvalidas() {
        assertThatThrownBy(() -> calcular(new EntradaAmoniaRequest(
                null,
                List.of(new FertilizanteMineralEntrada("UREA", GrupoFertilizante.UREA, BigDecimal.TEN, UnidadeAplicacao.KG_HA, null, new BigDecimal("46"))),
                List.of(),
                List.of()
        ))).hasMessageContaining("Condicao climatica");

        assertThatThrownBy(() -> calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("6.5")),
                List.of(new FertilizanteMineralEntrada("UREA", GrupoFertilizante.UREA, BigDecimal.TEN, UnidadeAplicacao.KG_HA, null, new BigDecimal("101"))),
                List.of(),
                List.of()
        ))).hasMessageContaining("percentual");

        assertThatThrownBy(() -> calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(GrupoAnimal.CATTLE, TipoManure.LIQUID_MANURE, BigDecimal.TEN, UnidadeAplicacao.KG_HA, null, new BigDecimal("100"))),
                List.of()
        ))).hasMessageContaining("densidade");

        assertThatThrownBy(() -> calcular(new EntradaAmoniaRequest(
                null,
                List.of(),
                List.of(new ManureEntrada(GrupoAnimal.CATTLE, TipoManure.CATTLE_SLURRY, BigDecimal.TEN, UnidadeAplicacao.KG_HA, new BigDecimal("1000"), new BigDecimal("100"))),
                List.of()
        ))).hasMessageContaining("Cattle slurry");

        assertThatThrownBy(() -> calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, new BigDecimal("6.5")),
                List.of(new FertilizanteMineralEntrada("POTASSIUM_NITRATE", null, BigDecimal.TEN, UnidadeAplicacao.KG_HA, null, new BigDecimal("13"))),
                List.of(),
                List.of()
        ))).hasMessageContaining("Potassium Nitrate");
    }

    private AmoniaResultado calcular(EntradaAmoniaRequest entrada) {
        return motor.calcular(entrada, BigDecimal.ONE, BigDecimal.ONE);
    }
}
