package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;

public record BiomassaQueimadaFatoresEmissao(
        BigDecimal co2GKg,
        BigDecimal coGKg,
        BigDecimal ch4GKg,
        BigDecimal n2oGKg,
        BigDecimal noxGKg
) {
}
