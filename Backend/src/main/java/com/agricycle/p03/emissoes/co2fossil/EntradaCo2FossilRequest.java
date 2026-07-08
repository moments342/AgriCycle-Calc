package com.agricycle.p03.emissoes.co2fossil;

import java.math.BigDecimal;

public record EntradaCo2FossilRequest(
        BigDecimal calcarioNaoDolomiticoKg,
        BigDecimal calcarioDolomiticoKg,
        BigDecimal ureiaKg,
        BigDecimal uanKg,
        BigDecimal uasKg
) {
}
