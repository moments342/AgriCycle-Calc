package com.agricycle.p03.emissoes.carbonouptake;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoCarbonUptake(
        String componente,
        BigDecimal capturaKgCo2Ha,
        Map<String, BigDecimal> valores
) {
}
