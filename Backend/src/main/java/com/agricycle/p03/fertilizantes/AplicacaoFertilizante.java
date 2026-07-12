package com.agricycle.p03.fertilizantes;

import java.math.BigDecimal;

public record AplicacaoFertilizante(
        String fertilizante,
        BigDecimal quantidadeKgHa,
        BigDecimal fracaoNitrogenioCustomizada,
        BigDecimal fracaoP2o5Customizada,
        BigDecimal fracaoK2oCustomizada
) {
}
