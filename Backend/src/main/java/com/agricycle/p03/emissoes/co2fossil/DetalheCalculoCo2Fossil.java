package com.agricycle.p03.emissoes.co2fossil;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoCo2Fossil(
        String componente,
        BigDecimal emissaoKgCo2,
        Map<String, BigDecimal> valores
) {
}
