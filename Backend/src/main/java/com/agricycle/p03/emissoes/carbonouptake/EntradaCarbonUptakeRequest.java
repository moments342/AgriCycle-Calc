package com.agricycle.p03.emissoes.carbonouptake;

import java.math.BigDecimal;

public record EntradaCarbonUptakeRequest(
        CulturaFcrCarbonUptake culturaFcr,
        BigDecimal rendimentoFrescoKgHa,
        BigDecimal fracaoMateriaSecaManual,
        BigDecimal fracaoCarbonoMateriaSeca
) {
}
