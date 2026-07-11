package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoPesticidasPestLci(
        String item,
        BigDecimal resultadoKgHa,
        Map<String, Object> valores
) {
}
