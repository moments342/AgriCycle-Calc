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
    void calculaManureSolidoLiquidoPoultryEPercentualZero() {
        AmoniaResultado comSolido = calcular(new EntradaAmoniaRequest(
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
        assertThat(comSolido.componentes().manureKgNh3Ha()).isGreaterThan(BigDecimal.ZERO);

        AmoniaResultado comLiquido = calcular(new EntradaAmoniaRequest(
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
        assertThat(comLiquido.componentes().manureKgNh3Ha()).isGreaterThan(BigDecimal.ZERO);

        AmoniaResultado comPoultry = calcular(new EntradaAmoniaRequest(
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
        assertThat(comPoultry.componentes().manureKgNh3Ha()).isGreaterThan(BigDecimal.ZERO);

        AmoniaResultado comPercentualZero = calcular(new EntradaAmoniaRequest(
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
        assertThat(comPercentualZero.componentes().manureKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO);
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
