package com.agricycle.p03.emissoes.co2fossil;

import java.math.BigDecimal;

public record Co2FossilComponentes(
        BigDecimal calcarioNaoDolomiticoKgCo2,
        BigDecimal calcarioDolomiticoKgCo2,
        BigDecimal ureiaKgCo2,
        BigDecimal uanKgCo2,
        BigDecimal uasKgCo2
) {
}
