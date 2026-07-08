package com.agricycle.p03.emissoes.metaispesados;

import java.math.BigDecimal;

public record MetaisPesadosValores(
        BigDecimal cd,
        BigDecimal cu,
        BigDecimal pb,
        BigDecimal cr,
        BigDecimal hg,
        BigDecimal as
) {
}
