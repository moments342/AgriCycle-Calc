package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoBiomassaQueimada(
        String gas,
        BigDecimal emissaoKg,
        Map<String, BigDecimal> valores
) {
}
