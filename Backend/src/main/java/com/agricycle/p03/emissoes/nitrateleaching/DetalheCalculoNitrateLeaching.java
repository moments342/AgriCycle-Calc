package com.agricycle.p03.emissoes.nitrateleaching;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoNitrateLeaching(
        String item,
        BigDecimal resultadoKgNo3HaAno,
        Map<String, BigDecimal> valores
) {
}
