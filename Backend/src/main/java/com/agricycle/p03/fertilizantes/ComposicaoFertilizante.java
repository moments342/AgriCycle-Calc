package com.agricycle.p03.fertilizantes;

import java.math.BigDecimal;

public record ComposicaoFertilizante(
        String nome,
        BigDecimal fracaoNitrogenio,
        BigDecimal fracaoP2o5,
        BigDecimal fracaoK2o,
        String fonte
) {
}
