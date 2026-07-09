package com.agricycle.p03.emissoes.no2;

import java.math.BigDecimal;

public record EntradaNo2Request(
        BigDecimal nitrogenioMineralKgNHa,
        BigDecimal cattleLiquidManureKgNHa,
        BigDecimal cattleSlurryKgNHa,
        BigDecimal cattleStapleManureKgNHa,
        BigDecimal cattleLooseHousingManureKgNHa,
        BigDecimal layingHenLitterKgNHa,
        BigDecimal broilerLitterKgNHa,
        BigDecimal layingHenManureKgNHa,
        BigDecimal pigLiquidManureKgNHa,
        BigDecimal pigSolidManureKgNHa,
        BigDecimal pulletLitterKgNHa,
        BigDecimal filterCakeKgNHa,
        BigDecimal nitrogenioVinhacaKgNHa,
        BigDecimal volumeVinhacaM3Ha,
        BigDecimal nitrogenioTotalVinhacaKgNM3,
        BigDecimal amoniaMineralKgNh3Ha,
        BigDecimal amoniaManureKgNh3Ha,
        BigDecimal amoniaVinhacaKgNh3Ha
) {
}
