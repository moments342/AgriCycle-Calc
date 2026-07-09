package com.agricycle.p03.emissoes.no2;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoNo2(
        String item,
        BigDecimal resultado,
        Map<String, BigDecimal> valores
) {
}
