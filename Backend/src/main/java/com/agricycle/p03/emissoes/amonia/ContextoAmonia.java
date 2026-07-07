package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;

public record ContextoAmonia(
        CondicaoClimatica condicaoClimatica,
        BigDecimal phSolo
) {
}
