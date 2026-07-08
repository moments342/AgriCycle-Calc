package com.agricycle.p03.emissoes.fosforoagua;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoFosforoAgua(
        String item,
        BigDecimal resultadoKgPHaAno,
        Map<String, BigDecimal> valores
) {
}
