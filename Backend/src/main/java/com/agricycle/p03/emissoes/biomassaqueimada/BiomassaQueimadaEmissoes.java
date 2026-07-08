package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;

public record BiomassaQueimadaEmissoes(
        BigDecimal co2BiogenicoKg,
        BigDecimal coKg,
        BigDecimal ch4Kg,
        BigDecimal n2oKg,
        BigDecimal noxKg
) {
}
