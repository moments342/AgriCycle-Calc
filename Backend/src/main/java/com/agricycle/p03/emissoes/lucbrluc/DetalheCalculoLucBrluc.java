package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoLucBrluc(
        String item,
        BigDecimal emissaoKgCo2HaAno,
        Map<String, BigDecimal> valores
) {
}
