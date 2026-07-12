package com.agricycle.p03.fertilizantes;

import java.math.BigDecimal;

public record NutrientesFertilizanteResultado(
        String fertilizanteInformado,
        String fertilizantePadronizado,
        BigDecimal quantidadeKgHa,
        BigDecimal fracaoNitrogenio,
        BigDecimal fracaoP2o5,
        BigDecimal fracaoK2o,
        BigDecimal nitrogenioKgHa,
        BigDecimal p2o5KgHa,
        BigDecimal k2oKgHa,
        String fonte,
        OrigemComposicaoFertilizante origem
) {
}
