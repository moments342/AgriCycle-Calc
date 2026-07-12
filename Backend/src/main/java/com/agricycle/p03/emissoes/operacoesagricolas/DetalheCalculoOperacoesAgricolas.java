package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.util.Map;

public record DetalheCalculoOperacoesAgricolas(
        String item,
        BigDecimal resultadoKgHa,
        Map<String, Object> valores
) {
}
