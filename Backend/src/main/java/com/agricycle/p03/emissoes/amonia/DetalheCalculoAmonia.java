package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoAmonia(
        String componente,
        String item,
        BigDecimal emissaoKgNh3Ha,
        Map<String, BigDecimal> valores
) {
}
