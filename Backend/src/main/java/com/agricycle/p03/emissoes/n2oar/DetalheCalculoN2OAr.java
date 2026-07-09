package com.agricycle.p03.emissoes.n2oar;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoN2OAr(
        String item,
        BigDecimal resultado,
        Map<String, BigDecimal> valores
) {
}
